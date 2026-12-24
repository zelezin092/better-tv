package com.gathin.tvhome;

import android.content.SharedPreferences;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.Month;

/** Local change: the countdown to the new year. Only the timing, with the time handed in, so a test can be at midnight. */
final class Virada {
    static final String ON = "virada_on", SHOWN = "virada_shown";
    static final int PARTY_SECONDS = 60, BIG_FROM = 10;
    /** The longest wait: a callback counts the processor's time, and the network may put the clock right in the last hour. */
    private static final long LOOK_AGAIN_MS = 60_000;

    enum Phase { NONE, MINUTE, NUMBERS, PARTY }

    final Phase phase;
    /** The year that comes, or that has just come. */
    final int year;
    /** The number on screen from 10 to 1; otherwise 0. */
    final int number;
    /** Milliseconds until something on screen changes; for NONE, until the next 23:59 of 31 December. */
    final long nextMs;

    private Virada(Phase phase, int year, int number, long nextMs) {
        this.phase = phase;
        this.year = year;
        this.number = number;
        this.nextMs = nextMs;
    }

    static Virada at(LocalDateTime now) {
        if (now.getMonth() == Month.JANUARY && now.getDayOfMonth() == 1 && now.toLocalTime().toSecondOfDay() < PARTY_SECONDS) {
            return new Virada(Phase.PARTY, now.getYear(), 0, ms(now, now.toLocalDate().atStartOfDay().plusSeconds(PARTY_SECONDS)));
        }
        LocalDateTime midnight = LocalDateTime.of(now.getYear() + 1, 1, 1, 0, 0);
        long left = ms(now, midnight);
        if (left > 60_000) return new Virada(Phase.NONE, now.getYear() + 1, 0, left - 60_000);
        if (left > BIG_FROM * 1000L) return new Virada(Phase.MINUTE, now.getYear() + 1, 0, left - BIG_FROM * 1000L);
        int number = (int) ((left + 999) / 1000);
        return new Virada(Phase.NUMBERS, now.getYear() + 1, number, left - (number - 1) * 1000L);
    }

    /** Rounded up, so that a callback this long from now is never a moment early. */
    private static long ms(LocalDateTime from, LocalDateTime to) { return (Duration.between(from, to).toNanos() + 999_999) / 1_000_000; }

    /** Whether to put it on screen now: only before midnight, and once for each year. */
    boolean starts(boolean on, int shownYear) { return on && shownYear != year && (phase == Phase.MINUTE || phase == Phase.NUMBERS); }

    /** Milliseconds until it is worth asking again; -1 when it is off. */
    static long wait(LocalDateTime now, boolean on) {
        if (!on) return -1;
        Virada v = at(now);
        return v.phase == Phase.NONE ? Math.min(v.nextMs, LOOK_AGAIN_MS) : v.phase == Phase.PARTY ? v.nextMs + 1000 : 60_000;
    }

    static boolean on(SharedPreferences p) { return p.getBoolean(ON, true); }
}
