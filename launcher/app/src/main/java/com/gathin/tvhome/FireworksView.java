package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;

import java.util.Random;

/** Local change: the fireworks the remote sets off. Asks for frames only while something is in the air, every second one. */
final class FireworksView extends View implements Choreographer.FrameCallback {
    private static final int GOLD = 0;
    private static final float TAU = (float) (2 * Math.PI);

    private final Bursts bursts = new Bursts();
    private final Bitmap sprite = SaverView.sprite();
    private final Paint glow = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final PorterDuffColorFilter[] tints = new PorterDuffColorFilter[SaverView.PARTY.length];
    private final Random random = new Random();
    private boolean asked, skip, auto;
    private double nextAuto;

    FireworksView(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        for (int i = 0; i < tints.length; i++) tints[i] = new PorterDuffColorFilter(SaverView.PARTY[i], PorterDuff.Mode.SRC_IN);
    }

    private static double now() { return SystemClock.uptimeMillis() / 1000.0; }

    /** side: -1 left, 0 the middle, 1 right. */
    void launch(Bursts.Kind kind, int side) {
        float x = .5f + .3f * side + (random.nextFloat() - .5f) * .16f;
        float y = kind == Bursts.Kind.FAN ? .98f : kind == Bursts.Kind.BIG ? .4f : .24f + .2f * random.nextFloat();
        if (bursts.launch(kind, x, y, now())) ask();
    }

    /** Fireworks by themselves, until told to stop; the ones in the air still finish. */
    void auto(boolean on) {
        if (auto == on) return;
        auto = on;
        nextAuto = 0;
        if (on) ask();
    }

    private void ask() {
        if (asked || !isAttachedToWindow()) return;
        asked = true;
        Choreographer.getInstance().postFrameCallback(this);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        ask();
    }

    void stop() {
        asked = false;
        Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override
    public void doFrame(long nanos) {
        if (!asked) return;
        asked = false;
        skip = !skip;
        double now = now();
        if (auto && now >= nextAuto) {
            float what = random.nextFloat();
            launch(what < .2f ? Bursts.Kind.BIG : what < .35f ? Bursts.Kind.FAN : Bursts.Kind.NORMAL, random.nextInt(3) - 1);
            nextAuto = now + .5 + random.nextFloat() * .7;
        }
        if (!skip) invalidate();   // the last one also clears the screen
        if (auto || skip || bursts.alive(now) > 0) ask();
    }

    private void light(Canvas canvas, float x, float y, float w, float h, int tint, float alpha) {
        if (alpha <= 0) return;
        glow.setColorFilter(tints[tint]);
        glow.setAlpha(Math.round(255 * Math.min(1, alpha)));
        box.set(x - w, y - h, x + w, y + h);
        canvas.drawBitmap(sprite, null, box, glow);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), u = w / 960f;
        double now = now();
        for (int i = 0; i < Bursts.MOST; i++) {
            if (!bursts.live(i, now)) continue;
            Bursts.Kind kind = bursts.kind[i];
            float t = (float) (now - bursts.start[i]) / kind.lasts;
            if (kind == Bursts.Kind.FAN) fan(canvas, bursts.x[i] * w, h, u, t, bursts.seed[i]);
            else burst(canvas, bursts.x[i] * w, bursts.y[i] * h, h, u, t, bursts.seed[i], kind);
        }
    }

    /** As the screensaver's: up from the ground, then open, fall and fade. */
    private void burst(Canvas canvas, float x, float y, float h, float u, float t, long n, Bursts.Kind kind) {
        boolean big = kind == Bursts.Kind.BIG;
        int tone = (int) (SaverView.pick(n, 21) * tints.length), other = big ? (tone + 2) % tints.length : tone;
        float rise = big ? .2f : .22f;
        if (t < rise) {
            float up = t / rise, ease = 1 - (1 - up) * (1 - up), r = (big ? 6 : 4) * u;
            light(canvas, x, h + (y - h) * ease, r, r * 2.4f, tone, .9f * (1 - up * .5f));
            return;
        }
        float q = (t - rise) / (1 - rise), open = 1 - (1 - q) * (1 - q) * (1 - q), fade = 1 - q;
        float reach = u * (big ? 250 : 120 + 90 * SaverView.pick(n, 33));
        if (q < .12f) light(canvas, x, y, reach * .7f, reach * .7f, tone, .5f * (1 - q / .12f));
        for (int i = 0; i < kind.sparks; i++) {
            float angle = (i / (float) kind.sparks + SaverView.pick(n, 45)) * TAU;
            float far = reach * open * (.45f + .55f * SaverView.pick(n * 41 + i, 0)), r = u * (3 + 5 * fade);
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            int tint = (i & 1) == 0 ? tone : other;
            light(canvas, x + far * cos, y + far * sin + 60 * u * q * q, r, r, tint, fade * 1.6f);
            light(canvas, x + far * .86f * cos, y + far * .86f * sin + 48 * u * q * q, r * .7f, r * .7f, tint, fade * .7f);
        }
    }

    /** Low and golden: sparks thrown up from the ground that fall back. */
    private void fan(Canvas canvas, float x, float h, float u, float t, long n) {
        int sparks = Bursts.Kind.FAN.sparks;
        light(canvas, x, h, 90 * u, 60 * u, GOLD, .45f * (1 - t));
        for (int i = 0; i < sparks; i++) {
            float own = t * 1.35f - .35f * SaverView.pick(n * 17 + i, 1);
            if (own <= 0 || own >= 1) continue;
            float lean = i / (sparks - 1f) - .5f, force = .75f + .25f * SaverView.pick(n * 17 + i, 2), r = u * (3 + 4 * (1 - own));
            float px = x + lean * 460 * u * own * force, py = h - 700 * u * force * (own - own * own);
            light(canvas, px, py, r, r, GOLD, 1.5f * (1 - own));
            light(canvas, px - lean * 14 * u, py + 9 * u, r * .6f, r * .6f, GOLD, .7f * (1 - own));
        }
    }
}
