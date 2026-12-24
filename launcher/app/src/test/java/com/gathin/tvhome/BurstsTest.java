package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BurstsTest {
    @Test public void theSixthWaitsForAPlace() {
        Bursts b = new Bursts();
        for (int i = 0; i < Bursts.MOST; i++) assertTrue(b.launch(Bursts.Kind.NORMAL, .5f, .3f, 100 + i * .1));
        assertFalse(b.launch(Bursts.Kind.BIG, .5f, .3f, 101));
        assertEquals(5, b.alive(101));
        assertTrue(b.launch(Bursts.Kind.BIG, .5f, .3f, 100 + Bursts.Kind.NORMAL.lasts));
        assertEquals(0, b.alive(200));
    }
}
