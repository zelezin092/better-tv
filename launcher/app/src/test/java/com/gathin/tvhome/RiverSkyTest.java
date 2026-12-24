package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.time.Instant;

import org.junit.Test;

public class RiverSkyTest {
    private static final int UP = RiverSky.SUNRISE, DOWN = RiverSky.SUNSET;

    private static RiverSky at(int minute, int code) { return new RiverSky(minute, UP, DOWN, code); }

    private static float moon(String utc) { return RiverSky.moon(Instant.parse(utc).toEpochMilli()); }

    @Test public void daylightAndWindowsAreOpposites() {
        RiverSky noon = at(720, 0), night = at(20 * 60, 0);
        assertEquals(0, noon.dark, 0);
        assertEquals(0, noon.lit, 0);
        assertEquals(.5f, noon.sun, .06f);
        assertEquals(1, night.dark, 0);
        assertTrue(night.lit > .7f);
        assertTrue(night.sun > 1);
        assertTrue("late, fewer are up", at(23 * 60 + 50, 0).lit < night.lit);
    }

    /** No jump over the day, midnight included: the sky is painted once a minute. */
    @Test public void theSkyNeverJumps() {
        for (int m = 0; m < 1440; m++) {
            RiverSky a = at(m, 0), b = at((m + 1) % 1440, 0);
            for (int i = 0; i < 3; i++) {
                for (int shift = 0; shift < 24; shift += 8) {
                    int step = Math.abs((a.colours[i] >> shift & 255) - (b.colours[i] >> shift & 255));
                    assertTrue(m + ": " + step, step <= 8);
                }
            }
            assertEquals(a.dark, b.dark, .05f);
            assertEquals(a.lit, b.lit, .05f);
        }
    }

    /** The houses are only painted again when they would look different, and always when they would. */
    @Test public void theHousesAreLeftAloneWhileNothingChanges() {
        int again = 0;
        for (int m = 0; m < 1440; m++) {
            RiverSky a = at(m, 0), b = at((m + 1) % 1440, 0);
            boolean same = a.dark == b.dark && a.lit == b.lit && java.util.Arrays.equals(a.colours, b.colours);
            assertEquals(m + "", same, b.paintsLike(a));
            if (!same) again++;
        }
        assertTrue("" + again, again > 200 && again < 600);
        assertTrue(!at(720, 61).paintsLike(at(720, 0)) && !at(720, 0).paintsLike(null));
    }

    @Test public void withoutHoursItUsesRecifes() {
        assertEquals(at(UP, 0).colours[2], new RiverSky(UP, -1, -1, 0).colours[2]);
        assertEquals(at(UP, 0).colours[2], new RiverSky(UP, 900, 300, 0).colours[2]);
    }

    @Test public void onlyRainyCodesRain() {
        for (int code : new int[] {-1, 0, 1, 2, 3, 45, 48, 71, 75}) assertEquals(0, RiverSky.rain(code));
        for (int code : new int[] {51, 61, 63, 65, 80, 82, 95, 99}) assertTrue(RiverSky.rain(code) > 0 && RiverSky.rain(code) <= 60);
        assertEquals(0, RiverSky.cloud(-1), 0);
        assertEquals(1, RiverSky.cloud(95), 0);
    }

    @Test public void theMoonIsTheRealOne() {
        assertEquals(.5f, moon("2024-04-23T23:49:00Z"), .03f);   // full
        assertEquals(.5f, moon("2025-09-07T18:09:00Z"), .03f);   // full, a total eclipse
        float n = moon("2024-04-08T18:21:00Z");                  // new, a total solar eclipse
        assertTrue(n < .03f || n > .97f);
    }

    @Test public void aFullMoonRisesAsTheSunSets() {
        assertEquals(0, RiverSky.moonPath((UP + DOWN) / 2 + 361, UP, DOWN, .5f), .01f);
        assertEquals(.5f, RiverSky.moonPath((UP + DOWN) / 2 + 720, UP, DOWN, .5f), .01f);
        assertTrue(RiverSky.moonPath(720, UP, DOWN, .5f) > 1);
    }

    @Test public void theExampleGoesThroughTheDay() {
        assertEquals(720, River.exampleMinute(3000, UP, DOWN));
        assertEquals(DOWN - 5, River.exampleMinute(6000, UP, DOWN));
        assertEquals(UP - 10, River.exampleMinute(12_500, UP, DOWN));
    }
}
