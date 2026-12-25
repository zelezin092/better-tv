package com.gathin.tvhome;

import java.util.Random;

/** Local change: the rules of the snake, with nothing drawn. Everything has its place from the start, so a step allocates nothing. */
final class Snake {
    enum State { READY, PLAYING, PAUSED, OVER, FULL }

    static final int UP = 0, RIGHT = 1, DOWN = 2, LEFT = 3, LENGTH = 4;
    /** Presses kept for the next steps: a quick corner is two. */
    private static final int AHEAD = 2;

    final int cols, rows;
    /** What is in each cell: 0 nothing, or a bit (1 << direction) for each side by which the snake goes on. */
    final byte[] sides;
    /** The cells that look different since the last step: at most the old and new head, the old and new tail, and the food. */
    final int[] changed = new int[5];
    int changes;
    State state = State.READY;
    private final int[] body;
    private final int[] turns = new int[AHEAD];
    private final Random random;
    private int first, length, heading, waiting, food;

    Snake(int cols, int rows, Random random) {
        this.cols = cols;
        this.rows = rows;
        this.random = random;
        sides = new byte[cols * rows];
        body = new int[cols * rows];
        lay();
    }

    int length() { return length; }
    int score() { return length - LENGTH; }
    int head() { return body[(first + length - 1) % body.length]; }
    int tail() { return body[first]; }
    int heading() { return heading; }
    /** Its cell, or -1 when the board is full. */
    int food() { return food; }

    /** Faster with each bite, down to where a remote can still follow. */
    int stepMs() { return Math.max(90, 180 - 2 * score()); }

    /** Starts, goes on after a pause, and plays again. Nothing in the middle of a game: OK is easily hit between the arrows. */
    boolean ok() {
        if (state == State.PLAYING) return false;
        if (state == State.OVER || state == State.FULL) lay();
        state = State.PLAYING;
        return true;
    }

    void pause() { if (state == State.PLAYING) state = State.PAUSED; }

    /** Measured against the turn before it, not against where the snake looks now, so that two in one step never turn it into itself. */
    void turn(int way) {
        if (state != State.PLAYING || waiting == AHEAD) return;
        int before = waiting == 0 ? heading : turns[waiting - 1];
        if ((way + before) % 2 != 0) turns[waiting++] = way;
    }

    void step() {
        if (state != State.PLAYING) return;
        changes = 0;
        if (waiting > 0) {
            heading = turns[0];
            turns[0] = turns[1];
            waiting--;
        }
        int from = head(), to = next(from, heading), last = tail();
        // The tail leaves its cell in this same step, unless the snake grows.
        if (to < 0 || sides[to] != 0 && to != last) {
            state = State.OVER;
            return;
        }
        if (to == food) length++;
        else {
            sides[last] = 0;
            first = (first + 1) % body.length;
            int end = tail();
            sides[end] &= ~(1 << way(end, last));
            changed[changes++] = last;
            changed[changes++] = end;
        }
        body[(first + length - 1) % body.length] = to;
        sides[from] |= 1 << heading;
        sides[to] = (byte) (1 << (heading + 2) % 4);
        changed[changes++] = from;
        changed[changes++] = to;
        if (to != food) return;
        place();
        if (food < 0) state = State.FULL;
        else changed[changes++] = food;
    }

    private void lay() {
        java.util.Arrays.fill(sides, (byte) 0);
        first = waiting = 0;
        length = LENGTH;
        heading = RIGHT;
        for (int i = 0; i < LENGTH; i++) {
            body[i] = rows / 2 * cols + cols / 2 - LENGTH + 1 + i;
            sides[body[i]] = (byte) ((i > 0 ? 1 << LEFT : 0) | (i < LENGTH - 1 ? 1 << RIGHT : 0));
        }
        place();
    }

    /** In any free cell, each as likely as the others. */
    private void place() {
        int free = body.length - length;
        food = -1;
        if (free == 0) return;
        int n = random.nextInt(free);
        for (int c = 0; ; c++) if (sides[c] == 0 && n-- == 0) {
            food = c;
            return;
        }
    }

    /** The cell on that side, or -1 beyond the wall. */
    int next(int cell, int way) {
        int x = cell % cols + (way == RIGHT ? 1 : way == LEFT ? -1 : 0), y = cell / cols + (way == DOWN ? 1 : way == UP ? -1 : 0);
        return x < 0 || y < 0 || x >= cols || y >= rows ? -1 : y * cols + x;
    }

    private int way(int from, int to) {
        int d = to - from;
        return d == 1 ? RIGHT : d == -1 ? LEFT : d > 0 ? DOWN : UP;
    }
}
