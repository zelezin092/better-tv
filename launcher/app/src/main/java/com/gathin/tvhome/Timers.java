package com.gathin.tvhome;

/** Local change: the two spoken timers. Only the arithmetic: the time, in milliseconds that never jump, is handed in. */
final class Timers {
    static final String ON = "timers_on", KITCHEN = "timer_kitchen", SLEEP = "timer_sleep", BOOT = "timers_boot", UP = "_up";
    static final int MOST_MINUTES = 180;
    static final long MINUTE = 60_000, RINGS = 15_000;
    /** Later than this, the TV was in standby at the time: switching it off now would surprise whoever just woke it. */
    static final long LATE = 5_000;

    /** When each one ends; 0 when it is not set. */
    long kitchen, sleep;

    static boolean valid(int minutes) { return minutes >= 1 && minutes <= MOST_MINUTES; }

    /** Drops what is over. True when the TV should switch off now. */
    boolean settle(long now) {
        if (kitchen != 0 && now >= kitchen + RINGS) kitchen = 0;
        if (sleep == 0 || now < sleep) return false;
        boolean inTime = now - sleep <= LATE;
        sleep = 0;
        return inTime;
    }

    boolean ringing(long now) { return kitchen != 0 && now >= kitchen; }

    /** Whole seconds shown in the last minute, 60 to 1; 0 when there is nothing to show. */
    static int seconds(long end, long now) {
        long left = end - now;
        return end == 0 || left <= 0 || left > MINUTE ? 0 : (int) ((left + 999) / 1000);
    }

    /** Milliseconds until something changes on screen or ends; -1 when nothing will. */
    long next(long now) {
        long a = until(kitchen, now, RINGS), b = until(sleep, now, 0);
        return a < 0 ? b : b < 0 ? a : Math.min(a, b);
    }

    private static long until(long end, long now, long after) {
        if (end == 0) return -1;
        long left = end - now;
        if (left > MINUTE) return left - MINUTE;
        if (left > 0) return (left - 1) % 1000 + 1;
        return Math.max(0, left + after);
    }

    /** The same, for a timer that may be from before a restart: only then is the wall clock, which can be put right or wrong, asked. */
    static long restored(boolean sameBoot, long savedEnd, long savedWall, long wall, long now) {
        if (!sameBoot) return restored(savedWall, wall, now);
        return savedEnd <= now || savedEnd - now > MOST_MINUTES * MINUTE ? 0 : savedEnd;
    }

    /** A saved end, by the wall clock, back on the clock that never jumps; 0 when it passed or cannot be true. */
    static long restored(long savedWall, long wall, long now) {
        long left = savedWall - wall;
        return savedWall <= 0 || left <= 0 || left > MOST_MINUTES * MINUTE ? 0 : now + left;
    }
}
