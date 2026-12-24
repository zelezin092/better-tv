package br.tv.agente;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.View;

import java.util.Random;

/** Fireflies in the dark that brighten with each word of the story. Draws every second frame and allocates nothing while it does. */
final class FirefliesView extends View implements Beats.Pulse, Choreographer.FrameCallback {
    private static final int MANY = 26, SPRITE = 96;
    private final Bitmap sprite = Bitmap.createBitmap(SPRITE, SPRITE, Bitmap.Config.ARGB_8888);
    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final RectF box = new RectF();
    private final float[] a = new float[MANY], b = new float[MANY], c = new float[MANY], d = new float[MANY];
    private boolean running, skip;
    private float level, shine;
    private double seconds;
    private long last;

    FirefliesView(Context context) {
        super(context);
        float r = SPRITE / 2f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new RadialGradient(r, r, r, new int[] {0xFFFFF0B8, 0x77FFD76A, 0x00FFC83A}, new float[] {0, .3f, 1}, Shader.TileMode.CLAMP));
        new Canvas(sprite).drawCircle(r, r, r, p);
        Random random = new Random();
        for (int i = 0; i < MANY; i++) {
            a[i] = random.nextFloat();
            b[i] = random.nextFloat();
            c[i] = random.nextFloat();
            d[i] = random.nextFloat();
        }
    }

    @Override public void beat(float v) { level = Math.max(level, Math.min(1, v)); }

    void run(boolean on) {
        if (on == running) return;
        running = on;
        last = SystemClock.uptimeMillis();
        if (on) Choreographer.getInstance().postFrameCallback(this);
        else Choreographer.getInstance().removeFrameCallback(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        run(false);
        super.onDetachedFromWindow();
    }

    @Override
    public void doFrame(long nanos) {
        if (!running) return;
        Choreographer.getInstance().postFrameCallback(this);
        skip = !skip;
        if (skip) return;
        long now = SystemClock.uptimeMillis();
        float dt = Math.min(100, now - last) / 1000f;
        last = now;
        seconds += dt;
        shine += (level - shine) * Math.min(1, dt * (level > shine ? 16 : 5));
        level *= (float) Math.exp(-dt * 4);
        invalidate();
    }

    private static float sin(double turns) { return (float) Math.sin((turns - Math.floor(turns)) * 2 * Math.PI); }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight(), u = w / 960f;
        for (int i = 0; i < MANY; i++) {
            float x = w * (a[i] + .07f * sin(seconds * (.018 + .018 * c[i]) + d[i])), y = h * (b[i] + .08f * sin(seconds * (.02 + .018 * d[i]) + c[i]));
            float own = .5f + .5f * sin(seconds * (.07 + .07 * c[i]) + a[i]), bright = own * (.1f + .75f * shine), r = u * (9 + 11 * d[i]) * (1 + .35f * shine);
            paint.setAlpha(Math.round(255 * Math.min(1, bright)));
            box.set(x - r, y - r, x + r, y + r);
            canvas.drawBitmap(sprite, null, box, paint);
        }
    }
}
