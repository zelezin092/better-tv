package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SaverTest {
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
