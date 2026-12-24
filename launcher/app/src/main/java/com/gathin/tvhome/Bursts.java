package com.gathin.tvhome;

/** Local change: which fireworks are in the air. A handful of slots filled once and used again, so a frame allocates nothing. */
final class Bursts {
    static final int MOST = 5;
    enum Kind {
        NORMAL(3.4f, 40), BIG(4.4f, 64), FAN(2.6f, 26);

        /** Seconds from the ground to the last spark. */
        final float lasts;
        final int sparks;

        Kind(float lasts, int sparks) {
            this.lasts = lasts;
            this.sparks = sparks;
        }
    }

    final Kind[] kind = new Kind[MOST];
    /** The start in seconds, and where it opens, as shares of the screen. */
    final double[] start = new double[MOST];
    final float[] x = new float[MOST], y = new float[MOST];
    final long[] seed = new long[MOST];
    private long count;

    /** False, and nothing changes, when the sky is full. */
    boolean launch(Kind what, float x, float y, double now) {
        for (int i = 0; i < MOST; i++) {
            if (live(i, now)) continue;
            kind[i] = what;
            start[i] = now;
            this.x[i] = x;
            this.y[i] = y;
            seed[i] = ++count;
            return true;
        }
        return false;
    }

    boolean live(int i, double now) { return kind[i] != null && now - start[i] < kind[i].lasts; }

    int alive(double now) {
        int n = 0;
        for (int i = 0; i < MOST; i++) if (live(i, now)) n++;
        return n;
    }
}
