package io.github.sumyabazar1.weather;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class TideTest {
    private static final LocalDateTime DAY = LocalDateTime.of(2026, 12, 23, 0, 0);
    private static final double NONE = Double.NaN;

    private static String say(List<Tide.Turn> turns) {
        StringBuilder out = new StringBuilder();
        for (Tide.Turn t : turns) out.append(t.high ? "+" : "-").append(t.when.toLocalTime()).append(' ');
        return out.toString().trim();
    }

    @Test public void theTurnLiesBetweenTheHours() {
        // Recife's own readings from 08:00 to 10:00: the lowest is a little before 09:00.
        assertEquals("-08:40", say(Tide.turns(DAY.plusHours(8), new double[] {-.77, -.81, -.59})));
        assertEquals("+01:00", say(Tide.turns(DAY, new double[] {0, 1, 0})));
        assertEquals("two equal hours are one turn, between them", "+01:30", say(Tide.turns(DAY, new double[] {0, 1, 1, 0})));
    }

    @Test public void twoDaysOfATideAreFoundWithinTenMinutes() {
        double[] level = new double[48];
        double period = 12.42, first = 3.3;   // hours
        for (int i = 0; i < 48; i++) level[i] = .9 * Math.cos(2 * Math.PI * (i - first) / period);
        List<Tide.Turn> turns = Tide.turns(DAY, level);
        assertEquals(7, turns.size());
        for (int i = 0; i < turns.size(); i++) {
            assertEquals(i % 2 == 0, turns.get(i).high);
            long real = Math.round((first + i * period / 2) * 60), found = Duration.between(DAY, turns.get(i).when).toMinutes();
            assertTrue(real + " " + found, Math.abs(real - found) <= 10);
            assertEquals(0, found % 10);
        }
    }

    @Test public void aPlaceWithoutSeaHasNoTide() {
        double[] none = new double[48];
        Arrays.fill(none, NONE);
        assertTrue(Tide.turns(DAY, none).isEmpty());
        assertTrue(Tide.turns(DAY, new double[0]).isEmpty());
        assertTrue("a lake", Tide.turns(DAY, new double[] {0, .02, 0, .02, 0}).isEmpty());
        assertTrue("beside a gap nothing is certain", Tide.turns(DAY, new double[] {0, 1, NONE, 1, 0}).isEmpty());
        assertEquals("+05:00", say(Tide.turns(DAY, new double[] {NONE, NONE, 0, .5, .8, 1, .8, .5})));
    }

    @Test public void onlyWhatIsStillToCome() {
        List<Tide.Turn> t = Tide.turns(DAY, new double[] {0, 1, 0, 1, 0});
        assertEquals("-02:00 +03:00", say(Tide.after(t, DAY.plusHours(1))));
        assertTrue(Tide.after(t, DAY.plusHours(4)).isEmpty());
    }

    @Test public void hoursAreSaidAsPeopleSayThem() {
        assertEquals("das 9h", Tide.hour(DAY.plusHours(9), true));
        assertEquals("da 1h20", Tide.hour(DAY.plusMinutes(80), true));
        assertEquals("das 0h", Tide.hour(DAY, true));
        assertEquals("15:10", Tide.hour(DAY.plusMinutes(910), false));
    }
}
