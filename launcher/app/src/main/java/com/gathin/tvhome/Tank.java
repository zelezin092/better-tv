package com.gathin.tvhome;

/**
 * Local change: where the fish of the aquarium are and what they eat, as shares of the screen, with nothing drawn. Each has its
 * own way round, a function of the time; with food in the water it goes there first. Fixed slots, so a step allocates nothing.
 */
final class Tank {
    static final int FISH = 11, KINDS = 5, FOOD = 48, HANDFUL = 12;
    /** The longest fish is this much on each side of its middle, across and up; the middle never comes nearer the sides than MARGIN. */
    static final float HALF_X = .06f, HALF_Y = .075f, MARGIN_X = .085f, MARGIN_Y = .1f;
    private static final float TOP = .02f, FLOOR = .88f, SINKS = .05f, SWIMS = .07f, HURRIES = .24f;
    /** Seconds: until a crumb is gone by itself, and between two bites of a fish, so that the first does not leave the others nothing. */
    private static final double LASTS = 45, CHEWS = 3;

    final float[] x = new float[FISH], y = new float[FISH];
    /** From -1, to the left, to 1; in between it is turning. */
    final float[] side = new float[FISH];
    /** How steeply it goes up or down, -1 to 1, and the turns its tail has made. */
    final float[] tilt = new float[FISH];
    final double[] wag = new double[FISH];
    private final float[] haste = new float[FISH], foodX = new float[FOOD];
    private final double[] dropped = new double[FOOD], hungry = new double[FISH];
    private final boolean[] there = new boolean[FOOD];
    private double now;
    private long handfuls;
    private int left;

    Tank(double seconds) {
        now = seconds;
        for (int i = 0; i < FISH; i++) {
            x[i] = wayX(i, now);
            y[i] = wayY(i, now);
            side[i] = wayX(i, now + .1) < x[i] ? -1 : 1;
        }
    }

    private static float sin(double turns) { return (float) Math.sin(SaverView.turn(turns) * 2 * Math.PI); }

    static float wayX(int i, double s) {
        float far = .5f - MARGIN_X;
        return .5f + far * (.8f * sin(s * (.013 + .009 * SaverView.pick(i, 1)) + SaverView.pick(i, 2))
                + .2f * sin(s * (.03 + .02 * SaverView.pick(i, 3)) + SaverView.pick(i, 4)));
    }

    static float wayY(int i, double s) {
        float at = (i * 4 % FISH) / (FISH - 1f);   // each at its own depth
        return .2f + .55f * at + .06f * sin(s * (.02 + .02 * SaverView.pick(i, 5)) + SaverView.pick(i, 6));
    }

    /** How big this one is beside the longest of its kind. */
    static float size(int i) { return .72f + .28f * SaverView.pick(i, 7); }

    /** A handful of food around x; what finds no slot is not dropped. */
    void drop(float at) {
        long n = ++handfuls;
        for (int j = 0, k = 0; j < FOOD && k < HANDFUL; j++) {
            if (there[j]) continue;
            there[j] = true;
            left++;
            foodX[j] = Math.max(.1f, Math.min(.9f, at + .3f * (SaverView.pick(n * 31 + k, 8) - .5f)));
            dropped[j] = now + 3 * SaverView.pick(n * 31 + k, 9);
            k++;
        }
    }

    int food() { return left; }

    /** Whether there is a crumb in this slot to be seen. */
    boolean food(int j) { return there[j] && now >= dropped[j]; }

    float foodX(int j) { return foodX[j] + .006f * sin((now - dropped[j]) * .35 + j * .3); }

    float foodY(int j) { return (float) Math.min(FLOOR, TOP + SINKS * (now - dropped[j])); }

    /** On to this moment. */
    void step(double seconds) {
        float t = (float) Math.max(0, Math.min(.2, seconds - now));
        now = seconds;
        if (left > 0) for (int j = 0; j < FOOD; j++) if (there[j] && now - dropped[j] > LASTS) gone(j);
        if (t == 0) return;
        for (int i = 0; i < FISH; i++) {
            int meal = left > 0 && now >= hungry[i] ? nearest(i) : -1;   // the one that has bitten makes room
            float toX = meal < 0 ? wayX(i, now) : Math.max(MARGIN_X, Math.min(1 - MARGIN_X, foodX(meal)));
            float toY = meal < 0 ? wayY(i, now) : Math.max(MARGIN_Y, Math.min(1 - MARGIN_Y, foodY(meal)));
            float asideX = 0, asideY = 0;   // they keep off each other, mostly up and down
            for (int o = 0; o < FISH; o++) {
                if (o == i) continue;
                float ox = x[i] - x[o], oy = y[i] - y[o], close = 1 - Math.max(Math.abs(ox) / .1f, Math.abs(oy) / .11f);
                if (close <= 0) continue;
                asideX += (ox > 0 ? .03f : -.03f) * close;
                asideY += (oy > 0 || oy == 0 && i > o ? .11f : -.11f) * close;
            }
            toX = Math.max(MARGIN_X, Math.min(1 - MARGIN_X, toX + asideX));
            toY = Math.max(MARGIN_Y, Math.min(1 - MARGIN_Y, toY + asideY));
            haste[i] += ((meal < 0 ? 0 : 1) - haste[i]) * Math.min(1, 2 * t);
            float dx = toX - x[i], dy = toY - y[i], far = (float) Math.hypot(dx, dy * .56f);
            // Always on the line to a place inside the margins, so never out of them.
            float go = far == 0 ? 0 : Math.min(Math.min(1, 3 * t), (SWIMS + (HURRIES - SWIMS) * haste[i]) * t / far);
            x[i] += dx * go;
            y[i] += dy * go;
            float speed = far * go / t;
            if (Math.abs(dx) * go > .008f * t) side[i] += ((dx > 0 ? 1 : -1) - side[i]) * Math.min(1, 4 * t);
            tilt[i] += ((speed < .002f ? 0 : Math.max(-1, Math.min(1, dy * go / t * 6))) - tilt[i]) * Math.min(1, 3 * t);
            wag[i] += t * (.7 + 9 * speed);
            if (meal >= 0 && Math.abs(foodX(meal) - x[i]) < HALF_X && Math.abs(foodY(meal) - y[i]) < .035f) {
                gone(meal);
                hungry[i] = now + CHEWS;
            }
        }
    }

    private void gone(int j) {
        there[j] = false;
        left--;
    }

    /** The crumb it goes for: near, but not the same for all of them. */
    private int nearest(int i) {
        int best = -1;
        float least = Float.MAX_VALUE;
        for (int j = 0; j < FOOD; j++) {
            if (!food(j)) continue;
            float dx = foodX[j] - x[i], dy = (foodY(j) - y[i]) * .56f, d = dx * dx + dy * dy + .02f * SaverView.pick(i * 53L + j, 10);
            if (d >= least) continue;
            least = d;
            best = j;
        }
        return best;
    }
}
