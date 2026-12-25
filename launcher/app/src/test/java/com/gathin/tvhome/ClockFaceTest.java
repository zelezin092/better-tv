package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Locale;

public class ClockFaceTest {
    private static int at(int hour, int minute) { return hour * 60 + minute; }

    private static String time(int m, boolean is24) { return ClockFace.hour(Locale.US, m, is24) + ":" + ClockFace.minute(Locale.US, m); }

    @Test public void theHandsPointAtTheTime() {
        int[][] times = {{0, 0}, {3, 0}, {6, 30}, {9, 15}, {12, 0}, {15, 0}, {23, 59}};
        float[] hours = {0, 90, 195, 277.5f, 0, 90, 359.5f}, minutes = {0, 0, 180, 90, 0, 0, 354};
        for (int i = 0; i < times.length; i++) {
            assertEquals(hours[i], ClockFace.hourAngle(at(times[i][0], times[i][1])), 0);
            assertEquals(minutes[i], ClockFace.minuteAngle(at(times[i][0], times[i][1])), 0);
        }
    }

    /** Never back, and never a jump: half a degree and six degrees a minute, all day. */
    @Test public void theHandsGoRoundEvenly() {
        for (int m = 0; m < 1440; m++) {
            int next = (m + 1) % 1440;
            assertEquals(.5f, (ClockFace.hourAngle(next) - ClockFace.hourAngle(m) + 360) % 360, .001f);
            assertEquals(6, (ClockFace.minuteAngle(next) - ClockFace.minuteAngle(m) + 360) % 360, .001f);
        }
    }

    @Test public void twentyFourHoursHaveTwoDigits() {
        assertEquals("00:00", time(at(0, 0), true));
        assertEquals("09:05", time(at(9, 5), true));
        assertEquals("12:00", time(at(12, 0), true));
        assertEquals("23:59", time(at(23, 59), true));
    }

    @Test public void twelveHoursSayTwelveAtMidnightAndNoon() {
        assertEquals("12:00", time(at(0, 0), false));
        assertEquals("12:59", time(at(0, 59), false));
        assertEquals("1:00", time(at(1, 0), false));
        assertEquals("11:59", time(at(11, 59), false));
        assertEquals("12:00", time(at(12, 0), false));
        assertEquals("1:07", time(at(13, 7), false));
        assertEquals("11:59", time(at(23, 59), false));
    }
}
