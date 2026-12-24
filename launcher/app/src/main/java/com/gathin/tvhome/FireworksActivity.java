package com.gathin.tvhome;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.time.Duration;
import java.time.LocalDateTime;

/** Local change: fireworks set off with the remote, and the countdown to the new year (Virada), which sets them off itself. */
public final class FireworksActivity extends Activity {
    static final String VIRADA = "virada";
    /** The countdown now, as if midnight were near: to see it on any day, without touching the TV's clock. */
    static final String PREVIEW = "preview";
    private static final long HINT_MS = 5000, IDLE_MS = 120_000;
    private static final int PREVIEW_SECONDS = 15;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable idle = this::finish, tick = this::count;
    private FireworksView sky;
    private TextView words, number;
    private boolean virada;
    /** Added to the clock; only the preview has one. */
    private Duration shift = Duration.ZERO;
    private boolean counted, back;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);   // it always ends by itself
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(0xFF000000);
        sky = new FireworksView(this);
        screen.addView(sky);
        virada = getIntent().getBooleanExtra(VIRADA, false);
        if (virada && getIntent().getBooleanExtra(PREVIEW, false)) {
            LocalDateTime now = LocalDateTime.now();
            shift = Duration.between(now, LocalDateTime.of(now.getYear() + 1, 1, 1, 0, 0).minusSeconds(PREVIEW_SECONDS));
        }
        number = text(170, R.font.outfit_extralight);
        screen.addView(number, place(Gravity.CENTER, 0));
        words = text(virada ? 44 : 20, virada ? R.font.outfit_light : R.font.outfit_regular);
        screen.addView(words, virada ? place(Gravity.CENTER, 0) : place(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL, 44));
        if (!virada) {
            words.setTextColor(0xB3FFFFFF);
            words.setText(R.string.fireworks_hint);
            words.animate().alpha(0).setStartDelay(HINT_MS).setDuration(600);
        }
        setContentView(screen);
        screen.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE);
    }

    private TextView text(int size, int font) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(0xF2FFFFFF);
        t.setTypeface(getResources().getFont(font));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private FrameLayout.LayoutParams place(int gravity, int bottom) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, gravity);
        lp.bottomMargin = Math.round(bottom * getResources().getDisplayMetrics().density);
        return lp;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (virada) count();
        else main.postDelayed(idle, IDLE_MS);
    }

    @Override
    protected void onPause() {
        super.onPause();
        main.removeCallbacksAndMessages(null);
        sky.auto(false);
        sky.stop();
        finish();
    }

    /** Puts on screen what the time asks for, and comes back when that changes. */
    private void count() {
        main.removeCallbacks(tick);
        Virada v = Virada.at(LocalDateTime.now().plus(shift));
        if (v.phase == Virada.Phase.NONE) {
            finish();
            return;
        }
        boolean big = v.phase == Virada.Phase.NUMBERS;
        number.setText(big ? String.valueOf(v.number) : "");
        words.setText(big ? "" : getString(v.phase == Virada.Phase.PARTY ? R.string.virada_happy : R.string.virada_minute, v.year));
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

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        boolean first = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE:
                // On the release of a press that began here, so that it does not reach the screen behind.
                if (first) back = true;
                else if (e.getAction() == KeyEvent.ACTION_UP && back) finish();
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT: return set(first, Bursts.Kind.NORMAL, -1);
            case KeyEvent.KEYCODE_DPAD_UP: return set(first, Bursts.Kind.NORMAL, 0);
            case KeyEvent.KEYCODE_DPAD_RIGHT: return set(first, Bursts.Kind.NORMAL, 1);
            case KeyEvent.KEYCODE_DPAD_DOWN: return set(first, Bursts.Kind.FAN, 0);
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER: return set(first, Bursts.Kind.BIG, 0);
            default: return super.dispatchKeyEvent(e);   // volume and the rest
        }
    }

    private boolean set(boolean first, Bursts.Kind kind, int side) {
        if (!first || virada) return true;
        sky.launch(kind, side);
        main.removeCallbacks(idle);
        main.postDelayed(idle, IDLE_MS);
        return true;
    }
}
