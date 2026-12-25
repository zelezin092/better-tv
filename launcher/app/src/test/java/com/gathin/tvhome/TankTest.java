package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TankTest {
    private static final double FRAME = 1 / 30.0;

    private static void inside(Tank t) {
        for (int i = 0; i < Tank.FISH; i++) {
            // What is seen may be moved by twice the edge that the picture has beyond the screen (SaverView.drift).
            float x = t.x[i], y = t.y[i], edge = 2 * SaverView.EDGE;
            assertTrue(i + " " + x, x - Tank.HALF_X >= edge && x + Tank.HALF_X <= 1 - edge);
            assertTrue(i + " " + y, y - Tank.HALF_Y >= edge && y + Tank.HALF_Y <= 1 - edge);
            assertTrue(Math.abs(t.side[i]) <= 1 && Math.abs(t.tilt[i]) <= 1);
        }
    }

    @Test public void theFishStayOnScreenForHoursAndAfterDays() {
        for (double from : new double[] {20, 30 * 86_400.0}) {
            Tank t = new Tank(from);
            float least = 1, most = 0;
            for (int f = 0; f < 2 * 3600 * 30; f++) {
                t.step(from + f * FRAME);
                inside(t);
                least = Math.min(least, t.x[0]);
                most = Math.max(most, t.x[0]);
            }
            assertTrue(least + " " + most, least < .25f && most > .75f);   // and they do go somewhere
        }
    }

    /** Smooth: no jump between two frames, nor when food falls. */
    @Test public void noFishJumps() {
        Tank t = new Tank(100);
        float[] x = t.x.clone(), y = t.y.clone();
        for (int f = 1; f < 3000; f++) {
            if (f % 600 == 0) t.drop(.8f);
            t.step(100 + f * FRAME);
            for (int i = 0; i < Tank.FISH; i++) {
                assertTrue(Math.abs(t.x[i] - x[i]) < .011f && Math.abs(t.y[i] - y[i]) < .02f);
                x[i] = t.x[i];
                y[i] = t.y[i];
            }
        }
    }

    @Test public void theFishReachTheFoodWhereverItFalls() {
        for (float at : new float[] {0, .2f, .5f, .8f, 1}) {
            for (double speed : new double[] {.55, 1, 1.7}) {   // Saver.SPEEDS
                Tank t = new Tank(50);
                t.drop(at);
                assertEquals(Tank.HANDFUL, t.food());
                double s = 50;
                while (t.food() > 0 && s < 50 + 25) {
                    t.step(s += FRAME * speed);
                    inside(t);
                }
                assertEquals("at " + at, 0, t.food());   // eaten: by itself it lasts longer than this
            }
        }
    }

    @Test public void theyComeTogetherAndGoTheirWaysAgain() {
        Tank t = new Tank(50);
        double s = 50;
        float before = 0, during = 1;
        for (int i = 0; i < Tank.FISH; i++) before += Math.abs(t.x[i] - .85f) / Tank.FISH;
        boolean[] came = new boolean[Tank.FISH];
        t.drop(.85f);
        while (t.food() > 0) {
            t.step(s += FRAME);
            float far = 0;
            for (int i = 0; i < Tank.FISH; i++) {
                far += Math.abs(t.x[i] - .85f) / Tank.FISH;
                came[i] |= Math.abs(t.x[i] - .85f) < .2f;
            }
            during = Math.min(during, far);
        }
        assertTrue(before + " " + during, during < before / 2);
        for (boolean c : came) assertTrue(c);   // each of them, not only the ones that were near
        for (int f = 0; f < 60 * 30; f++) t.step(s += FRAME);
        for (int i = 0; i < Tank.FISH; i++) assertEquals(Tank.wayX(i, s), t.x[i], .05f);
    }

    @Test public void foodHasOnlySoManySlots() {
        Tank t = new Tank(50);
        for (int k = 0; k < 100; k++) t.drop(.5f);
        assertEquals(Tank.FOOD, t.food());
        for (double s = 50; s < 50 + 120; s += FRAME) t.step(s);
        assertEquals(0, t.food());
        t.drop(.5f);
        assertEquals(Tank.HANDFUL, t.food());
    }
}
