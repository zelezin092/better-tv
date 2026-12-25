package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class SaverTest {
    /** What the owner chose, as {key, value, key, value...}; the rest is as it comes. */
    private static Saver saver(Object... choices) {
        Map<Object, Object> saved = new HashMap<>();
        for (int i = 0; i < choices.length; i += 2) saved.put(choices[i], choices[i + 1]);
        return new Saver((SharedPreferences) Proxy.newProxyInstance(SaverTest.class.getClassLoader(), new Class<?>[] {SharedPreferences.class},
                (proxy, method, args) -> saved.getOrDefault(args[0], args[1])), Saver.Scene.GLOW);
    }

    @Test public void theNextSurpriseIsNeverTheOneOnScreen() {
        int rounds = 20_000, windows = 0, others = 0;
        Set<Saver.Scene> seen = EnumSet.noneOf(Saver.Scene.class);
        Random random = new Random(11);
        Saver.Scene now = Saver.Scene.BLACK;
        for (int i = 0; i < rounds; i++) {
            Saver.Scene next = Saver.next(random, now);
            assertNotEquals(now, next);
            seen.add(next);
            if (!now.window()) {
                others++;
                if (next.window()) windows++;
            }
            now = next;
        }
        assertEquals(Saver.Scene.values().length, seen.size());
        assertEquals(1.0 / Saver.Scene.RECIFE.ordinal(), windows / (double) others, .01);   // one kind among those left
    }

    @Test public void theNightBeginsAndEndsOnItsHour() {
        int[][] nights = {{1, 22 * 60, 6 * 60}, {2, 23 * 60, 7 * 60}, {3, 0, 8 * 60}};
        for (int[] n : nights) {
            assertTrue(Saver.night(n[1], n[0]) && Saver.night(n[2] - 1, n[0]));
            assertFalse(Saver.night(Math.floorMod(n[1] - 1, 1440), n[0]) || Saver.night(n[2], n[0]));
            int minutes = 0;
            for (int m = 0; m < 1440; m++) if (Saver.night(m, n[0])) minutes++;
            assertEquals(8 * 60, minutes);
        }
        assertTrue(Saver.night(23 * 60 + 59, 1) && Saver.night(0, 1) && Saver.night(23 * 60 + 59, 2) && Saver.night(0, 2));
        assertFalse(Saver.night(23 * 60 + 59, 3));
        for (int m = 0; m < 1440; m++) assertFalse(Saver.night(m, 0));
    }

    @Test public void withoutChoicesThereIsNoNightAndASurpriseLastsTwentyMinutes() {
        Saver s = saver();
        assertEquals(0, s.night);
        assertEquals(20, s.change);
        assertEquals(0, s.shade(false), 0);
        assertNull(s.due(new Random(1), s.scene, false, false, 10_000));   // the scene that was picked stays
    }

    @Test public void valuesOutOfRangeAreBroughtBack() {
        assertEquals(0, saver(Saver.CHANGE, -5).change);
        assertEquals(0, saver(Saver.NIGHT, -1).night);
        assertEquals(Saver.NIGHTS.length - 1, saver(Saver.NIGHT, 99).night);
        assertFalse(Saver.night(12 * 60, -1));
        assertTrue(Saver.night(60, 99));
        for (int i = 0; i < Saver.CHANGES.length; i++) assertEquals(i, Saver.at(Saver.CHANGES, Saver.CHANGES[i]));
        assertEquals(0, Saver.at(Saver.CHANGES, 1));
        assertEquals(2, Saver.at(Saver.CHANGES, 19));
        assertEquals(Saver.CHANGES.length - 1, Saver.at(Saver.CHANGES, 500));
    }

    @Test public void theClassicClockStaysUntilAnotherFaceIsChosen() {
        assertEquals(Saver.Face.CLASSIC, saver().face);
        Saver.Face[] faces = {Saver.Face.CLASSIC, Saver.Face.STACKED, Saver.Face.ANALOGUE, Saver.Face.FLIP};
        for (int i = 0; i < faces.length; i++) assertEquals(faces[i], saver(Saver.FACE, i).face);
        assertEquals(Saver.Face.CLASSIC, saver(Saver.FACE, -1).face);
        assertEquals(Saver.Face.FLIP, saver(Saver.FACE, 9).face);
    }

    /** Scenes are saved by their name: these are the ones people have, and none may be renamed or lost. */
    @Test public void aSavedSceneIsStillTheSameOne() {
        String[] names = {"WALLPAPER", "GLOW", "BLACK", "STARS", "AURORA", "FIREFLIES", "SNOW", "BUBBLES", "RAIN", "FIREWORKS", "AQUARIUM", "RECIFE",
                "SAO_PAULO", "NEW_YORK", "TORONTO", "PARIS", "LONDON", "TOKYO"};
        assertEquals(names.length, Saver.Scene.values().length);
        for (String name : names) assertEquals(name, saver(Saver.SCENE, name).scene.name());
        assertEquals(R.string.saver_aquarium, saver(Saver.SCENE, "AQUARIUM").scene.label);
    }

    /** Eleven scenes and the windows, each one time in twelve. */
    @Test public void aSurpriseIsTheAquariumAsOftenAsAnyOther() {
        Random random = new Random(3);
        int rounds = 60_000, fish = 0, windows = 0;
        for (int i = 0; i < rounds; i++) {
            Saver.Scene s = Saver.surprise(random);
            if (s.name().equals("AQUARIUM")) fish++;
            if (s.window()) windows++;
        }
        assertEquals(1 / 12.0, fish / (double) rounds, .005);
        assertEquals(1 / 12.0, windows / (double) rounds, .005);
    }

    @Test public void theNightIsDimWhateverTheBrightness() {
        float[] day = {.6f, .4f, .2f, 0}, night = {.8f, .8f, .8f, .8f};
        for (int i = 0; i < Saver.LIGHTS.length; i++) {
            assertEquals(day[i], saver(Saver.LIGHT, i).shade(false), .001f);
            assertEquals(night[i], saver(Saver.LIGHT, i).shade(true), .001f);
        }
    }

    /** Three days without a key, minute by minute as ClockScene does; how many times the scene changed. */
    private static int days(Saver s, int choice) {
        Random random = new Random(5);
        Saver.Scene now = s.now(random);
        boolean night = false;
        int minutes = 0, changes = 0;
        for (int m = 12 * 60; m < 12 * 60 + 3 * 1440; m++) {
            boolean dark = Saver.night(m % 1440, choice);
            Saver.Scene next = s.due(random, now, night, dark, minutes);
            if (next != null) {
                if (!dark) assertNotEquals(now, next);
                now = next;
                night = dark;
                minutes = 0;
                changes++;
            }
            if (dark) assertEquals(Saver.Scene.BLACK, now);
            else if (!s.surprise) assertEquals(s.scene, now);
            minutes++;
        }
        return changes;
    }

    @Test public void daysOfScenesAndNights() {
        assertEquals(6, days(saver(Saver.SCENE, "SNOW", Saver.NIGHT, 1), 1));
        assertEquals(0, days(saver(Saver.SCENE, "SNOW"), 0));
        assertEquals(0, days(saver(Saver.SCENE, Saver.SURPRISE, Saver.CHANGE, 0), 0));
        assertEquals(6, days(saver(Saver.SCENE, Saver.SURPRISE, Saver.CHANGE, 0, Saver.NIGHT, 3), 3));
        assertEquals(3 * 72 - 1, days(saver(Saver.SCENE, Saver.SURPRISE), 0));
        assertEquals(3 * 288 - 1, days(saver(Saver.SCENE, Saver.SURPRISE, Saver.CHANGE, 5), 0));
    }

    @Test public void anUnknownSceneFollowsTheTheme() {
        assertEquals(Saver.Scene.SNOW, Saver.named("SNOW", Saver.Scene.GLOW));
        assertEquals(Saver.Scene.GLOW, Saver.named("", Saver.Scene.GLOW));
        assertEquals(Saver.Scene.WALLPAPER, Saver.named(Saver.SURPRISE, Saver.Scene.WALLPAPER));
    }

    @Test public void theSliderFindsTheThemesMinutes() {
        for (int i = 0; i < Saver.MINUTES.length; i++) assertEquals(i, Saver.minutesAt(Saver.MINUTES[i]));
        assertEquals(5, Saver.minutesAt(12));
        assertEquals(Saver.MINUTES.length - 1, Saver.minutesAt(1440));
    }

    @Test public void theWindowsShareOnePlaceAmongTheSurprises() {
        assertTrue(Saver.Scene.RECIFE.window() && Saver.Scene.TOKYO.window() && !Saver.Scene.SNOW.window());
        int kinds = Saver.Scene.RECIFE.ordinal() + 1, windows = 0, rounds = 20_000;
        java.util.Set<Saver.Scene> seen = new java.util.HashSet<>();
        java.util.Random random = new java.util.Random(7);
        for (int i = 0; i < rounds; i++) {
            Saver.Scene s = Saver.surprise(random);
            seen.add(s);
            if (s.window()) windows++;
        }
        assertEquals(Saver.Scene.values().length, seen.size());
        assertEquals(1.0 / kinds, windows / (double) rounds, .01);
    }

    /** Every place in reach is visited, a pixel at a time and never past the part that was painted. */
    @Test public void aStillPictureMovesSlowlyAndStaysInsideItsEdge() {
        long start = 1_798_142_400_000L;
        for (int minutes : new int[] {90, 64}) {
            java.util.Set<Integer> seen = new java.util.HashSet<>();
            for (long s = 0; s < minutes * 60L; s += 10) {
                int now = SaverView.drift(start + s * 1000, minutes, 19), next = SaverView.drift(start + s * 1000 + 10_000, minutes, 19);
                assertTrue(Math.abs(now) <= 19 && Math.abs(next - now) <= 1);
                seen.add(now);
            }
            assertEquals(39, seen.size());
        }
        assertEquals(0, SaverView.drift(start, 90, 0));
    }

    @Test public void savedPlacesStayInTheList() {
        assertEquals(0, Saver.within(-3, 4));
        assertEquals(3, Saver.within(9, 4));
    }

    @Test public void drawnNumbersStayBetweenZeroAndOne() {
        for (int i = -500; i < 5000; i++) {
            float p = SaverView.pick(i, i % 50), t = SaverView.turn(i * 1.37);
            assertTrue(p >= 0 && p < 1);
            assertTrue(t >= 0 && t <= 1);
        }
        assertEquals(SaverView.pick(7, 3), SaverView.pick(7, 3), 0);
    }
}
