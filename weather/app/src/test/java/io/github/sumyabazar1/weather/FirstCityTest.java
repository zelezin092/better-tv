package io.github.sumyabazar1.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** The city before anyone picks one: when it is looked for, and when it is looked for again. */
public class FirstCityTest {
    private static final long MINUTE = 60_000L;
    private static final Forecast.Place HERE = new Forecast.Place("Recife", "Pernambuco, Brasil", -8.05, -34.88, "BR"),
            CHOSEN = new Forecast.Place("Olinda", "Pernambuco, Brasil", -8.01, -34.86, "BR");

    private final Map<String, Object> kept = new ConcurrentHashMap<>();
    /** Runs when the app asks whether there is a city. */
    private volatile Runnable asked = () -> { };
    private volatile long now = 1_798_100_000_000L;
    private volatile int looks;
    private final HomeProvider.Look look = new HomeProvider.Look();

    /** The app's own storage, in memory. */
    private final SharedPreferences place = (SharedPreferences) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {SharedPreferences.class}, (self, method, a) -> {
        switch (method.getName()) {
            case "contains": {
                boolean there = kept.containsKey((String) a[0]);
                asked.run();
                return there;
            }
            case "edit": return Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {SharedPreferences.Editor.class}, (editor, put, b) -> {
                if (put.getName().equals("apply")) return null;
                if (!put.getName().startsWith("put")) throw new UnsupportedOperationException(put.getName());
                kept.put((String) b[0], b[1]);
                return editor;
            });
            default: throw new UnsupportedOperationException(method.getName());
        }
    });

    private boolean ask(HomeProvider.Look.Finder finder) {
        return look.placed(place, () -> { looks++; return finder.find(); }, () -> now);
    }

    private static Forecast.Place offline() throws IOException { throw new IOException("no network"); }

    @Test public void withoutANetworkItLooksAgainAfterAMinute() {
        assertFalse(ask(FirstCityTest::offline));
        now += MINUTE - 1;
        assertFalse(ask(() -> HERE));
        assertEquals("not before", 1, looks);
        now += 1;
        assertTrue("the Wi-Fi is there", ask(() -> HERE));
        assertEquals(2, looks);
        assertEquals("Recife", kept.get("name"));
        assertTrue(ask(FirstCityTest::offline));
        assertEquals("found, and never looked for again", 2, looks);
    }

    @Test public void theWaitGrowsBackToTenMinutes() {
        long[] minutes = {1, 1, 1, 1, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 10, 10};
        for (int i = 0; i < minutes.length; i++) {
            ask(FirstCityTest::offline);
            assertEquals(i + 1, looks);
            now += minutes[i] * MINUTE - 1;
            ask(FirstCityTest::offline);
            assertEquals("after failure " + (i + 1), i + 1, looks);
            now += 1;
        }
    }

    @Test public void anAnswerWithoutACityIsGoodForTenMinutes() {
        HomeProvider.Look.Finder[] answers = {() -> null, () -> { throw new java.io.FileNotFoundException("too many requests"); }, () -> { throw new IllegalStateException("not what was expected"); }};
        for (HomeProvider.Look.Finder answer : answers) {
            looks = 0;
            now += 60 * MINUTE;
            assertFalse(ask(answer));
            now += 10 * MINUTE - 1;
            assertFalse(ask(answer));
            assertEquals(1, looks);
            now += 1;
            assertFalse(ask(answer));
            assertEquals(2, looks);
        }
        // And the failures from before it no longer count.
        for (int i = 0; i < 8; i++) { now += 10 * MINUTE; ask(FirstCityTest::offline); }
        now += 10 * MINUTE;
        ask(() -> null);
        now += 10 * MINUTE;
        ask(FirstCityTest::offline);
        looks = 0;
        now += MINUTE;
        ask(FirstCityTest::offline);
        assertEquals(1, looks);
    }

    /** Before it hears the hour from the internet, a TV can think that it is 1970; then the clock jumps. */
    @Test public void aWrongClockDoesNotKeepItWaiting() {
        now = 3 * MINUTE;
        ask(FirstCityTest::offline);
        assertEquals(1, looks);
        now = 1_798_100_000_000L;
        assertTrue(ask(() -> HERE));
    }

    /** The home screen and the assistant at the same moment, and a failure that takes longer than the wait after it. */
    @Test(timeout = 20_000) public void twoAtTheSameMomentLookOnce() throws Exception {
        CountDownLatch looking = new CountDownLatch(1), go = new CountDownLatch(1);
        Thread home = new Thread(() -> ask(() -> {
            looking.countDown();
            try { go.await(); } catch (InterruptedException e) { throw new IllegalStateException(e); }
            now += 2 * MINUTE;
            return offline();
        }));
        home.start();
        assertTrue(looking.await(5, TimeUnit.SECONDS));
        boolean[] city = {true};
        Thread assistant = new Thread(() -> city[0] = ask(FirstCityTest::offline));
        assistant.start();
        assistant.join(200);
        assertTrue("it waits for the first", assistant.isAlive());
        go.countDown();
        home.join();
        assistant.join();
        assertEquals(1, looks);
        assertFalse(city[0]);
    }

    @Test(timeout = 20_000) public void theSecondGetsTheCityOfTheFirst() throws Exception {
        CountDownLatch looking = new CountDownLatch(1), go = new CountDownLatch(1);
        Thread home = new Thread(() -> ask(() -> {
            looking.countDown();
            try { go.await(); } catch (InterruptedException e) { throw new IllegalStateException(e); }
            return HERE;
        }));
        home.start();
        assertTrue(looking.await(5, TimeUnit.SECONDS));
        boolean[] city = {false};
        Thread assistant = new Thread(() -> city[0] = ask(FirstCityTest::offline));
        assistant.start();
        go.countDown();
        home.join();
        assistant.join();
        assertEquals(1, looks);
        assertTrue(city[0]);
    }

    @Test public void aCityPickedWhileLookingStays() {
        assertTrue(ask(() -> { HomeProvider.keep(place, CHOSEN); return HERE; }));
        assertEquals("Olinda", kept.get("name"));
        kept.clear();
        now += 60 * MINUTE;
        assertTrue("picked, and the lookup failed", ask(() -> { HomeProvider.keep(place, CHOSEN); return offline(); }));
        assertEquals("Olinda", kept.get("name"));
    }

    /** Picked in the very instant between "is there a city?" and keeping the one that was found. */
    @Test(timeout = 20_000) public void aCityPickedInTheSameInstantStays() throws Exception {
        Thread person = new Thread(() -> HomeProvider.keep(place, CHOSEN));
        boolean[] once = {false};
        ask(() -> {
            asked = () -> {
                if (once[0]) return;
                once[0] = true;
                person.start();
                try { person.join(300); } catch (InterruptedException e) { throw new IllegalStateException(e); }
            };
            return HERE;
        });
        person.join();
        assertEquals("Olinda", kept.get("name"));
        assertEquals(Double.doubleToRawLongBits(CHOSEN.latitude), kept.get("lat"));
    }
}
