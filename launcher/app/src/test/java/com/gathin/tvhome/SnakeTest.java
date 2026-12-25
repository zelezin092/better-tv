package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

public class SnakeTest {
    private static Snake playing(int cols, int rows, long seed) {
        Snake s = new Snake(cols, rows, new Random(seed));
        assertTrue(s.ok());
        return s;
    }

    /** As many cells as it is long, one piece from the tail to the head, and the food outside it. */
    private static void whole(Snake s) {
        int used = 0;
        for (byte b : s.sides) if (b != 0) used++;
        assertEquals(s.length(), used);
        int c = s.tail(), from = -1, seen = 1;
        assertEquals(1, Integer.bitCount(s.sides[c]));
        while (c != s.head()) {
            int on = -1;
            for (int way = 0; way < 4; way++) if ((s.sides[c] >> way & 1) != 0 && way != from) on = way;
            c = s.next(c, on);
            from = (on + 2) % 4;
            assertTrue((s.sides[c] >> from & 1) != 0);
            seen++;
        }
        assertEquals(s.length(), seen);
        if (s.state != Snake.State.FULL) assertEquals(0, s.sides[s.food()]);
    }

    /** Round all the cells: down in zigzag, and up again by the first column. */
    private static int round(Snake s) {
        int x = s.head() % s.cols, y = s.head() / s.cols;
        if (x == 0) return y == 0 ? Snake.RIGHT : Snake.UP;
        if (y % 2 == 0) return x < s.cols - 1 ? Snake.RIGHT : Snake.DOWN;
        return x > 1 || y == s.rows - 1 ? Snake.LEFT : Snake.DOWN;
    }

    @Test public void twoPressesInOneStepNeverTurnItIntoItself() {
        for (int up : new int[] {Snake.UP, Snake.DOWN}) {
            Snake s = playing(32, 16, 1);
            int start = s.head();
            s.turn(up);
            s.turn(Snake.LEFT);
            s.step();
            assertEquals(s.next(start, up), s.head());
            s.step();
            assertEquals(Snake.State.PLAYING, s.state);
            assertEquals(s.next(s.next(start, up), Snake.LEFT), s.head());   // and neither press was lost
            whole(s);
        }
    }

    @Test public void backwardsAloneDoesNothing() {
        Snake s = playing(32, 16, 1);
        int start = s.head();
        s.turn(Snake.LEFT);
        s.turn(Snake.RIGHT);
        s.step();
        assertEquals(Snake.State.PLAYING, s.state);
        assertEquals(start + 1, s.head());
    }

    @Test public void theFoodIsNeverOnTheSnake() {
        Random keys = new Random(7);
        int eaten = 0;
        for (int game = 0; game < 3000; game++) {
            Snake s = playing(8, 6, game);
            whole(s);
            for (int i = 0; i < 400 && s.state == Snake.State.PLAYING; i++) {
                int before = s.score();
                // Any key, but not one that ends the game at once when another would not.
                for (int tries = 0, way = keys.nextInt(4); tries < 4; tries++, way = (way + 1) % 4) {
                    int to = s.next(s.head(), way);
                    if (to < 0 || s.sides[to] != 0) continue;
                    s.turn(way);
                    break;
                }
                s.step();
                whole(s);
                eaten += s.score() - before;
            }
        }
        assertTrue("" + eaten, eaten > 3000);
    }

    @Test public void aFullBoardEndsWell() {
        for (int seed = 0; seed < 50; seed++) {
            Snake s = playing(6, 4, seed);
            for (int i = 0; i < 2000 && s.state == Snake.State.PLAYING; i++) {
                s.turn(round(s));
                s.step();
                whole(s);
            }
            assertEquals(Snake.State.FULL, s.state);
            assertEquals(24, s.length());
            assertEquals(20, s.score());
            assertEquals(-1, s.food());
            s.step();   // nothing more happens
            assertEquals(Snake.State.FULL, s.state);
            assertTrue(s.ok());
            assertEquals(0, s.score());
            whole(s);
        }
    }

    @Test public void theWallEndsItAndOkPlaysAgain() {
        Snake s = playing(32, 16, 3);
        for (int i = 0; i < 40; i++) s.step();
        assertEquals(Snake.State.OVER, s.state);
        assertEquals(31, s.head() % 32);
        whole(s);
        s.turn(Snake.UP);   // not kept for the next game
        assertTrue(s.ok());
        int start = s.head();
        s.step();
        assertEquals(start + 1, s.head());
    }

    @Test public void itselfEndsItButTheCellItsTailLeavesDoesNot() {
        Snake s = playing(32, 16, 1);   // four long: a square of four cells is just possible
        int[] square = {Snake.UP, Snake.LEFT, Snake.DOWN, Snake.RIGHT};
        for (int i = 0; i < 40 && s.score() == 0; i++) {
            s.turn(square[i % 4]);
            s.step();
            assertEquals(Snake.State.PLAYING, s.state);
            whole(s);
        }
        s = playing(6, 4, 2);
        while (s.score() < 6) {
            s.turn(round(s));
            s.step();
        }
        for (int i = 0; i < 4 && s.state == Snake.State.PLAYING; i++) {
            s.turn((s.heading() + 1) % 4);
            s.step();
        }
        assertEquals(Snake.State.OVER, s.state);
        whole(s);
    }

    @Test public void aPauseStopsItUntilOk() {
        Snake s = playing(32, 16, 1);
        s.step();
        int at = s.head();
        s.pause();
        s.turn(Snake.UP);
        s.step();
        assertEquals(Snake.State.PAUSED, s.state);
        assertEquals(at, s.head());
        assertTrue(s.ok());
        s.step();
        assertEquals(at + 1, s.head());   // the same game, and the key pressed meanwhile did nothing
        assertFalse(s.ok());              // OK in the middle of a game changes nothing
        Snake waiting = new Snake(32, 16, new Random(1));
        waiting.pause();
        assertEquals(Snake.State.READY, waiting.state);
    }

    /** The view paints only these again: any other cell that looked different would stay wrong on the screen. */
    @Test public void everyCellThatChangesIsTold() {
        Snake s = playing(8, 8, 5);   // it starts on a row that round() follows to the right
        for (int i = 0; i < 8000 && s.state == Snake.State.PLAYING; i++) {
            byte[] before = s.sides.clone();
            int food = s.food(), head = s.head();
            s.turn(round(s));
            s.step();
            if (s.state == Snake.State.OVER) break;
            for (int c = 0; c < before.length; c++) {
                boolean differs = before[c] != s.sides[c] || (c == food) != (c == s.food()) || (c == head) != (c == s.head());
                boolean told = false;
                for (int k = 0; k < s.changes; k++) told |= s.changed[k] == c;
                assertTrue(i + " " + c, !differs || told);
            }
        }
        assertEquals(Snake.State.FULL, s.state);
    }

    @Test public void itGetsFasterButStaysPlayable() {
        Snake s = playing(6, 4, 1);
        int slowest = s.stepMs();
        while (s.state == Snake.State.PLAYING) {
            s.turn(round(s));
            int before = s.stepMs();
            s.step();
            assertTrue(s.stepMs() <= before && s.stepMs() >= 90);
        }
        assertNotEquals(slowest, s.stepMs());
    }
}
