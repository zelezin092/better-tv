package com.gathin.tvhome;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.time.Duration;
import java.time.LocalDateTime;

/** Local change: the countdown to the new year and its fireworks (Virada), for FireworksActivity and, inside itself, the system screensaver. */
final class ViradaView extends FrameLayout {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::start, over;
    private final FireworksView sky;
    private final TextView words, number;
    /** Added to the clock; only the preview has one. */
    private final Duration shift;
    private boolean counted;

    /** over: what to do when the party ends by itself. */
    ViradaView(Context context, Duration shift, Runnable over) {
        super(context);
        this.shift = shift;
        this.over = over;
        setBackgroundColor(0xFF000000);
        sky = new FireworksView(context);
        addView(sky);
        number = text(context, 170, R.font.outfit_extralight);
        addView(number, place());
        words = text(context, 44, R.font.outfit_light);
        addView(words, place());
    }

    static TextView text(Context context, int size, int font) {
        TextView t = new TextView(context);
        t.setTextSize(size);
        t.setTextColor(0xF2FFFFFF);
        t.setTypeface(context.getResources().getFont(font));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private static LayoutParams place() {
        return new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
    }

    /** Puts on screen what the time asks for, and comes back when that changes. */
    void start() {
        main.removeCallbacks(tick);
        Virada v = Virada.at(LocalDateTime.now().plus(shift));
        if (v.phase == Virada.Phase.NONE) {
            over.run();
            return;
        }
        boolean big = v.phase == Virada.Phase.NUMBERS;
        number.setText(big ? String.valueOf(v.number) : "");
        words.setText(big ? "" : getContext().getString(v.phase == Virada.Phase.PARTY ? R.string.virada_happy : R.string.virada_minute, v.year));
        if (big) {
            number.setScaleX(1.25f);
            number.setScaleY(1.25f);
            number.setAlpha(.2f);
            number.animate().scaleX(1).scaleY(1).alpha(1).setDuration(350);
        } else if (v.phase == Virada.Phase.PARTY && !counted) {
            counted = true;
            sky.auto(true);
            sky.launch(Bursts.Kind.BIG, 0);
        }
        main.postDelayed(tick, v.nextMs);
    }

    void stop() {
        main.removeCallbacks(tick);
        sky.auto(false);
        sky.stop();
    }
}
