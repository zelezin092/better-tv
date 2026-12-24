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
