package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TimersTest {
    private static final long NOW = 5_000_000, MIN = Timers.MINUTE;

    @Test public void onlyOneToAHundredAndEightyMinutes() {
        assertFalse(Timers.valid(0));
        assertTrue(Timers.valid(1));
        assertTrue(Timers.valid(180));
        assertFalse(Timers.valid(181));
    }

    @Test public void nothingRunsUntilTheLastMinute() {
        Timers t = new Timers();
        assertEquals(-1, t.next(NOW));
        t.kitchen = NOW + 12 * MIN;
        assertEquals(11 * MIN, t.next(NOW));
        assertEquals(0, Timers.seconds(t.kitchen, NOW));
        t.sleep = NOW + 5 * MIN;
        assertEquals(4 * MIN, t.next(NOW));
    }

    @Test public void theLastMinuteCountsOncePerSecond() {
        Timers t = new Timers();
        t.kitchen = NOW + MIN;
        assertEquals(60, Timers.seconds(t.kitchen, NOW));
        long now = NOW;
        for (int s = 60; s > 0; s--) {
            assertEquals(s, Timers.seconds(t.kitchen, now));
            assertFalse(t.ringing(now));
            now += t.next(now);
        }
        assertEquals(t.kitchen, now);
        assertTrue(t.ringing(now));
        assertEquals(Timers.RINGS, t.next(now));
        t.settle(now + Timers.RINGS);
        assertEquals(0, t.kitchen);
        assertEquals(-1, t.next(now + Timers.RINGS));
    }

    @Test public void theTvSwitchesOffOnceAndNeverLate() {
        Timers t = new Timers();
        t.sleep = NOW;
        assertFalse(t.settle(NOW - 1));
        assertTrue(t.settle(NOW));
        assertFalse(t.settle(NOW));
        t.sleep = NOW;   // the TV was in standby at that time
        assertFalse(t.settle(NOW + 10 * MIN));
        assertEquals(0, t.sleep);
    }

    @Test public void aSavedEndThatPassedIsDropped() {
        long wall = 1_800_000_000_000L;
        assertEquals(NOW + 3 * MIN, Timers.restored(wall + 3 * MIN, wall, NOW));
        assertEquals(0, Timers.restored(wall - 1, wall, NOW));
        assertEquals(0, Timers.restored(0, wall, NOW));
        assertEquals(0, Timers.restored(wall, 1000, NOW));   // a clock not set yet
    }

    @Test public void aClockPutRightDoesNotMoveATimer() {
        assertEquals(NOW + 20 * MIN, Timers.restored(true, NOW + 20 * MIN, 1, 999, NOW));
        assertEquals(0, Timers.restored(true, NOW - 1, 1, 999, NOW));
        assertEquals(0, Timers.restored(true, 0, 1, 999, NOW));
        assertEquals(NOW + 3 * MIN, Timers.restored(false, 5, 3 * MIN + 7, 7, NOW));
    }
}
