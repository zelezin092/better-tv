package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;

import java.util.Random;

/**
 * Local change: the screensaver's moving scenes. Everything is a function of the time and of a few numbers drawn
 * once, so a frame allocates nothing; it draws every second frame, which is enough for slow scenes on a TV stick.
 * Sizes follow the view's width, so the small preview shows the same picture.
 */
final class SaverView extends View implements Choreographer.FrameCallback {
    private static final int MOST = 150, SPRITE = 128, BURSTS = 4, SPARKS = 40;
    private static final float TAU = (float) (2 * Math.PI);
    private static final char[] SIGNS = "0123456789ABCDEFHKLMNRTXZ+*<>=".toCharArray();
    private static final int[] NIGHT = {0xFF2BE3A0, 0xFF3A8DFF, 0xFF8A5CFF, 0xFF19C2C9};
    static final int[] PARTY = {0xFFFFC53D, 0xFFFF4D6D, 0xFF4DA3FF,
            0xFF3DDC6A, 0xFFC58BFF, 0xFFFFE9C2};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG),
            sign = new Paint(Paint.ANTI_ALIAS_FLAG), glow = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final float[] a = new float[MOST], b = new float[MOST], c = new float[MOST], d = new float[MOST];
    private final RectF box = new RectF();
    private final Bitmap sprite = sprite();
    /** Only once its scene was chosen. */
    private River river;
    private Aquarium aquarium;
    private PorterDuffColorFilter[] tints = {};
    private Saver.Scene scene = Saver.Scene.BLACK;
    private int colour;
    private float speed = 1;
    private boolean running, asked, skip;
    private double seconds;
    private long last;

    SaverView(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        ring.setStyle(Paint.Style.STROKE);
        sign.setTypeface(Typeface.MONOSPACE);
        sign.setTextAlign(Paint.Align.CENTER);
        Random random = new Random();
        for (int i = 0; i < MOST; i++) {
            a[i] = random.nextFloat();
            b[i] = random.nextFloat();
            c[i] = random.nextFloat();
            d[i] = random.nextFloat();
        }
        seconds = 20 + random.nextInt(500);
    }

    /** A soft round light, white, to be tinted and stretched. */
    static Bitmap sprite() {
        Bitmap light = Bitmap.createBitmap(SPRITE, SPRITE, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float r = SPRITE / 2f;
        p.setShader(new RadialGradient(r, r, r, new int[] {0xFFFFFFFF, 0x66FFFFFF, 0x00FFFFFF}, new float[] {0, .35f, 1}, Shader.TileMode.CLAMP));
        new Canvas(light).drawCircle(r, r, r, p);
        return light;
    }

    /** The window scenes, for its weather and its example. */
    River river() {
        if (river == null) river = new River(sprite);
        return river;
    }

    void show(Saver.Scene scene, int colour, float speed) {
        this.scene = scene;
        this.colour = colour;
        this.speed = speed;
        int[] own = scene == Saver.Scene.AURORA ? NIGHT : scene == Saver.Scene.FIREWORKS ? PARTY
                : new int[] {scene == Saver.Scene.FIREFLIES ? 0xFFFFD76A : scene == Saver.Scene.GLOW ? 0xFF2B5CFF : 0xFFFFFFFF};
        if (colour != 0) own = new int[] {colour};
        tints = new PorterDuffColorFilter[own.length];
        for (int i = 0; i < own.length; i++) tints[i] = new PorterDuffColorFilter(own[i], PorterDuff.Mode.SRC_IN);
        if (scene.window()) river().look(colour, scene.town);
        else if (river != null && !river.example) river = null;   // its houses are 3 MB, for nothing until the next window
        if (scene != Saver.Scene.AQUARIUM) aquarium = null;   // nor its pictures
        else {
            if (aquarium == null) aquarium = new Aquarium(sprite);
            aquarium.look(colour);
        }
        invalidate();
        ask();
    }

    /** Food for the fish, x from 0 to 1; only in the aquarium. */
    void feed(float x) { if (aquarium != null) aquarium.feed(x); }

    void start() {
        if (running) return;
        running = true;
        ask();
    }

    /** The next frame, only for a scene that moves: a still one would wake the TV sixty times a second for nothing. */
    private void ask() {
        if (!running || asked || !scene.moves) return;
        asked = true;
        last = SystemClock.uptimeMillis();
        Choreographer.getInstance().postFrameCallback(this);
    }

    void stop() {
        running = asked = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override
    public void doFrame(long nanos) {
        asked = running && scene.moves;
        if (!asked) return;
        Choreographer.getInstance().postFrameCallback(this);
        skip = !skip;
        if (skip) return;
        long now = SystemClock.uptimeMillis();
        seconds += Math.min(100, now - last) / 1000.0 * speed;
        last = now;
        invalidate();
    }

    /** The part after the point, so a long night does not wear the numbers down. */
    static float turn(double v) { return (float) (v - Math.floor(v)); }

    private static float sin(double turns) { return (float) Math.sin(turn(turns) * TAU); }

    /** A number from 0 to 1 that is always the same for the same two. */
    static float pick(long x, int y) {
        long h = (x * 73856093L ^ y * 19349663L) * 0x9E3779B97F4A7C15L;
        h ^= h >>> 32;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    /** How much wider and taller than the screen a still picture is made on each side, as a share of it. */
    static final float EDGE = .01f;

    /**
     * How far a still picture is moved now, in whole pixels so that it stays sharp, from -edge to edge and back once in
     * these minutes: a screensaver on for days must not leave its outlines on the panel.
     */
    static int drift(long ms, int minutes, int edge) { return Math.round(edge * sin(ms / 60_000.0 / minutes)); }

    static int driftX(int edge) { return drift(System.currentTimeMillis(), 90, edge); }

    static int driftY(int edge) { return drift(System.currentTimeMillis(), 64, edge); }

    private void light(Canvas canvas, float x, float y, float w, float h, int tint, float alpha) {
        glow.setColorFilter(tints[tint % tints.length]);
        glow.setAlpha(Math.round(255 * Math.max(0, Math.min(1, alpha))));
        box.set(x - w, y - h, x + w, y + h);
        canvas.drawBitmap(sprite, null, box, glow);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), u = w / 960f;
        if (w == 0 || tints.length == 0) return;
        switch (scene) {
            case GLOW: light(canvas, w * .6f, h * .55f, w * .55f, w * .55f, 0, .35f); break;
            case STARS: stars(canvas, w, h, u); break;
            case AURORA: aurora(canvas, w, h, u); break;
            case FIREFLIES: fireflies(canvas, w, h, u); break;
            case SNOW: snow(canvas, w, h, u); break;
            case BUBBLES: bubbles(canvas, w, h, u); break;
            case RAIN: rain(canvas, w, h, u); break;
            case FIREWORKS: fireworks(canvas, w, h, u); break;
            case AQUARIUM: case RECIFE: case SAO_PAULO: case NEW_YORK: case TORONTO: case PARIS: case LONDON: case TOKYO:
                int right = Math.round(w * EDGE), down = Math.round(h * EDGE);
                canvas.save();
                canvas.translate(driftX(right) - right, driftY(down) - down);
                if (scene == Saver.Scene.AQUARIUM) aquarium.draw(canvas, getWidth() + 2 * right, getHeight() + 2 * down, seconds);
                else river().draw(canvas, getWidth() + 2 * right, getHeight() + 2 * down, seconds, a, b, c, d);
                canvas.restore();
                break;
            default:
        }
    }

    /** Flying slowly through them. */
    private void stars(Canvas canvas, float w, float h, float u) {
        paint.setColor(colour != 0 ? colour : 0xFFEAF0FF);
        for (int i = 0; i < MOST; i++) {
            float near = turn(seconds * .035 + c[i]), depth = 1.02f - near;
            float x = w / 2 + (a[i] - .5f) * w * .5f / depth, y = h / 2 + (b[i] - .5f) * h * .5f / depth;
            if (x < 0 || x > w || y < 0 || y > h) continue;
            paint.setAlpha(Math.round(235 * Math.min(1, near * 2.2f)));
            canvas.drawCircle(x, y, u * (.5f + 2.1f * near * near), paint);
        }
    }

    private void aurora(Canvas canvas, float w, float h, float u) {
        paint.setColor(0xFFFFFFFF);
        for (int i = 0; i < 50; i++) {
            paint.setAlpha(Math.round(70 + 60 * sin(seconds * .12 + c[i])));
            canvas.drawCircle(a[i] * w, b[i] * h, u * (.5f + d[i] * .7f), paint);
        }
        // Two folded curtains, each made of narrow upright lights side by side.
        for (int k = 0; k < 2; k++) {
            for (int i = 0; i < 46; i++) {
                float along = i / 45f;
                float fold = sin(along * (1.1 + .5 * k) + seconds * .018 + k * .4) + .45f * sin(along * 2.7 - seconds * .027 + k * .3);
                float x = w * (along * 1.1f - .05f + .035f * sin(along * 3.1 + seconds * .021 + k * .5));
                float y = h * (.4f + .1f * k + .1f * fold), tall = h * (.27f + .07f * sin(along * 4.3 + seconds * .05 + k * .2));
                float shine = .2f + .11f * sin(along * 5.7 - seconds * .06 + k * .6) + .07f * sin(along * 1.3 + seconds * .035);
                light(canvas, x, y, w * .03f, tall, (int) (along * 1.99f + k * 1.5f), shine);
            }
        }
    }

    private void fireflies(Canvas canvas, float w, float h, float u) {
        for (int i = 0; i < 38; i++) {
            float x = w * (a[i] + .09f * sin(seconds * (.02 + .02 * c[i]) + d[i]) + .03f * sin(seconds * .07 + b[i]));
            float y = h * (b[i] + .1f * sin(seconds * (.025 + .02 * d[i]) + c[i]));
            float on = Math.max(0, sin(seconds * (.1 + .1 * c[i]) + a[i]));
            if (on == 0) continue;
            float r = u * (7 + 9 * d[i]);
            light(canvas, x, y, r, r, 0, on * .8f);
            light(canvas, x, y, r * .3f, r * .3f, 0, on);
        }
    }

    private void snow(Canvas canvas, float w, float h, float u) {
        paint.setColor(colour != 0 ? colour : 0xFFF4F8FF);
        for (int i = 0; i < 130; i++) {
            float size = .8f + 3.2f * d[i] * d[i];
            float y = turn(seconds * (.03 + .05 * d[i]) + b[i]) * (h + 20 * u) - 10 * u;
            float x = turn(a[i] + .02f * sin(seconds * (.05 + .05 * c[i]) + c[i]) + seconds * .004) * w;
            paint.setAlpha(Math.round(90 + 140 * d[i]));
            canvas.drawCircle(x, y, u * size, paint);
        }
    }

    private void bubbles(Canvas canvas, float w, float h, float u) {
        ring.setStrokeWidth(Math.max(1, 1.3f * u));
        for (int i = 0; i < 24; i++) {
            float r = u * (10 + 38 * d[i] * d[i]);
            float up = turn(seconds * (.018 + .022 * c[i]) + b[i]);
            float y = h + r - up * (h + 2 * r), x = w * a[i] + 22 * u * sin(seconds * .06 + c[i]);
            int tone = colour != 0 ? colour : NIGHT[i % NIGHT.length];
            ring.setColor(tone);
            ring.setAlpha(150);
            paint.setColor(tone);
            paint.setAlpha(26);
            canvas.drawCircle(x, y, r, paint);
            canvas.drawCircle(x, y, r, ring);
            paint.setColor(0xFFFFFFFF);
            paint.setAlpha(130);
            canvas.drawCircle(x - r * .36f, y - r * .4f, r * .13f, paint);
        }
    }

    private void rain(Canvas canvas, float w, float h, float u) {
        float step = 30 * u, line = 22 * u;
        int columns = (int) (w / step) + 1, lines = (int) (h / line) + 1, tail = 10, whole = lines + tail + 6;
        sign.setTextSize(19 * u);
        int tone = colour != 0 ? colour : 0xFF3BE27A;
        for (int i = 0; i < columns; i++) {
            double fallen = seconds * (3.5 + 5 * c[i % MOST]) + a[i % MOST] * whole;
            int head = (int) (fallen % whole);
            long round = (long) (fallen / whole);
            for (int k = 0; k < tail; k++) {
                int at = head - k;
                if (at < 0 || at >= lines) continue;
                // A sign now and then changes while it is on screen.
                int which = (int) (pick(round * 131 + at, i + (at % 5 == 0 ? (int) (seconds * 2) % 997 : 0)) * SIGNS.length);
                sign.setColor(k == 0 ? 0xFFF2FFF6 : tone);
                sign.setAlpha(k == 0 ? 235 : 200 * (tail - k) / tail);
                canvas.drawText(SIGNS, which, 1, i * step + step / 2, (at + 1) * line, sign);
            }
        }
    }

    private void fireworks(Canvas canvas, float w, float h, float u) {
        for (int k = 0; k < BURSTS; k++) {
            double at = seconds / 4.6 + k / (double) BURSTS;
            long n = (long) Math.floor(at);
            float p = turn(at), x = w * (.12f + .76f * pick(n, k)), y = h * (.18f + .34f * pick(n, k + 9));
            int tone = (int) (pick(n, k + 21) * PARTY.length);
            if (p < .25f) {
                float up = p / .25f, ease = 1 - (1 - up) * (1 - up);
                float r = 4 * u;
                light(canvas, x, h + (y - h) * ease, r, r * 2.4f, tone, .9f * (1 - up * .5f));
                continue;
            }
            float q = (p - .25f) / .75f, open = 1 - (float) Math.pow(1 - q, 3), fade = 1 - q;
            float reach = u * (120 + 90 * pick(n, k + 33));
            if (q < .12f) light(canvas, x, y, reach * .7f, reach * .7f, tone, .5f * (1 - q / .12f));
            for (int i = 0; i < SPARKS; i++) {
                double turn = i / (double) SPARKS + pick(n, k + 45);
                float far = reach * open * (.45f + .55f * pick(n * 41 + i, k)), r = u * (3 + 5 * fade);
                float cos = sin(turn + .25), sin = sin(turn);
                light(canvas, x + far * cos, y + far * sin + 60 * u * q * q, r, r, tone, fade * 1.6f);
                light(canvas, x + far * .86f * cos, y + far * .86f * sin + 48 * u * q * q, r * .7f, r * .7f, tone, fade * .7f);
            }
        }
    }
}
