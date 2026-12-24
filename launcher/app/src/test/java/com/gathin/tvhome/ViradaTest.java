package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.Test;

public class ViradaTest {
    private static Virada at(String when) { return Virada.at(LocalDateTime.parse(when)); }

    @Test public void theLastMinuteIsCountedDown() {
        assertEquals(Virada.Phase.NONE, at("2026-12-31T23:58:59.999").phase);
        assertEquals(1, at("2026-12-31T23:58:59.999").nextMs);
        Virada v = at("2026-12-31T23:59:00");
        assertEquals(Virada.Phase.MINUTE, v.phase);
        assertEquals(2027, v.year);
        assertEquals(50_000, v.nextMs);
        v = at("2026-12-31T23:59:50");
        assertEquals(Virada.Phase.NUMBERS, v.phase);
        assertEquals(10, v.number);
        assertEquals(1000, v.nextMs);
        assertEquals(1, at("2026-12-31T23:59:59.500").number);
        assertEquals(500, at("2026-12-31T23:59:59.500").nextMs);
    }

    @Test public void theNewYearLastsAMinute() {
        Virada v = at("2027-01-01T00:00:00");
        assertEquals(Virada.Phase.PARTY, v.phase);
        assertEquals(2027, v.year);
        assertEquals(60_000, v.nextMs);
        assertEquals(Virada.Phase.NONE, at("2027-01-01T00:01:00").phase);
    }

    /** Every callback finds the next thing to show, from the first second to the last. */
    @Test public void followingItsOwnCallbacksShowsEveryNumber() {
        LocalDateTime t = LocalDateTime.parse("2026-12-31T23:58:12.345678");
        StringBuilder seen = new StringBuilder();
        for (int i = 0; i < 14; i++) {
            Virada v = Virada.at(t);
            seen.append(v.phase == Virada.Phase.NUMBERS ? String.valueOf(v.number) : v.phase.name().substring(0, 2)).append(' ');
            t = t.plus(Duration.ofMillis(v.nextMs));
        }
        assertEquals("NO MI 10 9 8 7 6 5 4 3 2 1 PA NO ", seen.toString());
    }

    @Test public void itStartsOnceAYearAndOnlyBeforeMidnight() {
        assertTrue(at("2026-12-31T23:59:30").starts(true, 0));
        assertTrue(at("2026-12-31T23:59:55").starts(true, 2026));
        assertFalse(at("2026-12-31T23:59:30").starts(true, 2027));
        assertFalse(at("2026-12-31T23:59:30").starts(false, 0));
        assertFalse(at("2027-01-01T00:00:05").starts(true, 0));
        assertFalse(at("2026-12-31T22:00:00").starts(true, 0));
        assertFalse(at("2026-11-30T23:59:30").starts(true, 0));
    }

    /** Where the waits, one after the other, end up when the TV's callbacks run this much slower than its clock. */
    private static LocalDateTime followed(LocalDateTime t, double slower) {
        while (Virada.at(t).phase == Virada.Phase.NONE) t = t.plus(Duration.ofMillis(Math.round(Virada.wait(t, true) * slower)));
        return t;
    }

    /** A screensaver left on for a week: the callbacks count the processor's time, the clock is put right by the network. */
    @Test public void aWeekOfWaitingDoesNotMissTheCountdown() {
        LocalDateTime end = followed(LocalDateTime.parse("2026-12-24T19:00:00"), 1.0001);
        assertTrue(end.toString(), Virada.at(end).starts(true, 0));
        assertTrue(end.toString(), end.isBefore(LocalDateTime.parse("2026-12-31T23:59:02")));
    }

    @Test public void theWaitEndsAtTheNextOne() {
        LocalDateTime now = LocalDateTime.parse("2026-12-23T20:00:00");
        assertEquals(LocalDateTime.parse("2026-12-31T23:59:00"), followed(now, 1));
        assertEquals(-1, Virada.wait(now, false));
        LocalDateTime after = LocalDateTime.parse("2027-01-01T00:00:10");
        assertEquals(Virada.Phase.NONE, Virada.at(after.plus(Duration.ofMillis(Virada.wait(after, true)))).phase);
    }
}
