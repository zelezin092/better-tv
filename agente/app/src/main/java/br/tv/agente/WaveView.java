package br.tv.agente;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/**
 * Three ribbons of light that show what the agent is doing: they follow the voice while it listens, gather in a
 * pulse that travels while it thinks and beat with each word while it speaks. At rest they settle and drawing stops.
 */
final class WaveView extends View implements Beats.Pulse {
    static final int REST = 0, LISTEN = 1, THINK = 2, SPEAK = 3;
    private static final int STEPS = 40;
    private static final int[] COLOURS = {0xFF6F61, 0xFF8A5C, 0xFFC27A};
    private static final float[] TURNS = {1.3f, 1.8f, 2.4f}, SPEEDS = {1.1f, -1.5f, 2.1f}, SIZES = {1f, .8f, .62f};

    private final Paint[] lines = new Paint[3];
    private final Path path = new Path();
    private int mode;
    private float level, height = .02f, gather, clock, travel;
    private long last;

    WaveView(Context c) {
        super(c);
        for (int i = 0; i < 3; i++) {
            lines[i] = stroke(2.4f + i * .7f);
        }
    }

    private Paint stroke(float width) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeWidth(Ui.dp(getContext(), width));
        return p;
    }

    void mode(int m) {
        if (m == mode) return;
        mode = m;
        level = 0;
        wake();
    }

    /** How loud the voice is, or one beat of the agent's own, from 0 to 1. */
    @Override
    public void beat(float v) {
        level = Math.max(level, Math.min(1, v));
        wake();
    }

    private void wake() {
        if (last == 0) postInvalidateOnAnimation();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        for (int i = 0; i < 3; i++) {
            lines[i].setShader(fade(w, COLOURS[i], 0x99 + i * 0x33));
        }
    }

    private static Shader fade(int w, int rgb, int alpha) {
        int solid = alpha << 24 | rgb;
        return new LinearGradient(0, 0, w, 0, new int[] {rgb, solid, solid, rgb}, new float[] {0, .28f, .72f, 1}, Shader.TileMode.CLAMP);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        long now = System.nanoTime();
        float dt = last == 0 ? .016f : Math.min(.05f, (now - last) / 1e9f);
        float goal = mode == LISTEN ? .14f + .86f * level : mode == THINK ? .5f : mode == SPEAK ? .2f + .6f * level : .02f;
        height += (goal - height) * (1 - (float) Math.exp(-dt * (goal > height ? 14 : 5)));
        gather += ((mode == THINK ? 1 : 0) - gather) * (1 - (float) Math.exp(-dt * 6));
        level *= (float) Math.exp(-dt * 4);
        clock += dt * (mode == THINK ? 2.6f : 1.7f);
        travel += dt * 1.7f;
        int w = getWidth();
        float middle = getHeight() / 2f, reach = getHeight() * .44f;
        float centre = .5f + .3f * (float) Math.sin(travel);
        for (int i = 0; i < 3; i++) {
            path.rewind();
            float px = 0, py = middle;
            for (int s = 0; s <= STEPS; s++) {
                float t = s / (float) STEPS;
                float wide = (float) Math.sin(Math.PI * t), d = (t - centre) / .13f;
                float shape = wide * wide * (1 - gather) + (float) Math.exp(-d * d) * gather;
                float x = t * w, y = middle + reach * height * SIZES[i] * shape
                        * (float) Math.sin(t * 2 * Math.PI * TURNS[i] * (1 + gather) + clock * SPEEDS[i] + i);
                if (s == 0) path.moveTo(x, y);
                else path.quadTo(px, py, (px + x) / 2, (py + y) / 2);
                px = x;
                py = y;
            }
            path.lineTo(px, py);
            canvas.drawPath(path, lines[i]);
        }
        boolean still = mode == REST && height < .024f && gather < .01f;
        if (still || !ValueAnimator.areAnimatorsEnabled()) last = 0;
        else {
            last = now;
            postInvalidateOnAnimation();
        }
    }
}
