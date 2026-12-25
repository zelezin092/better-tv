package com.gathin.tvhome;

import android.app.Activity;
import android.graphics.drawable.ColorDrawable;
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

/** Local change: fireworks set off with the remote, the aquarium whose fish OK feeds, and the countdown to the new year (Virada), which sets them off itself. */
public final class FireworksActivity extends Activity {
    static final String VIRADA = "virada";
    /** The countdown now, as if midnight were near: to see it on any day, without touching the TV's clock. */
    static final String PREVIEW = "preview";
    static final String AQUARIUM = "aquarium";
    private static final long HINT_MS = 5000, IDLE_MS = 120_000;
    private static final int PREVIEW_SECONDS = 15;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable idle = this::finish;
    /** One of the three: the fireworks of the remote, the aquarium, or the countdown. */
    private FireworksView sky;
    private SaverView tank;
    private ViradaView virada;
    private boolean back;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);   // it always ends by itself
        FrameLayout screen;
        if (getIntent().getBooleanExtra(VIRADA, false)) {
            Duration shift = Duration.ZERO;
            if (getIntent().getBooleanExtra(PREVIEW, false)) {
                LocalDateTime now = LocalDateTime.now();
                shift = Duration.between(now, LocalDateTime.of(now.getYear() + 1, 1, 1, 0, 0).minusSeconds(PREVIEW_SECONDS));
            }
            screen = virada = new ViradaView(this, shift, this::finish);
        } else {
            screen = new FrameLayout(this);
            screen.setBackgroundColor(0xFF000000);
            if (getIntent().getBooleanExtra(AQUARIUM, false)) {
                Saver saver = new Saver(getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE), Saver.Scene.AQUARIUM);
                tank = new SaverView(this);
                tank.show(Saver.Scene.AQUARIUM, saver.colour, saver.speed);
                tank.setForeground(new ColorDrawable(Math.round(255 * saver.shade(false)) << 24));   // the owner's brightness
                screen.addView(tank);
            } else {
                sky = new FireworksView(this);
                screen.addView(sky);
            }
            TextView hint = ViradaView.text(this, 20, R.font.outfit_regular);
            hint.setTextColor(0xB3FFFFFF);
            hint.setText(tank != null ? R.string.aquarium_hint : R.string.fireworks_hint);
            hint.animate().alpha(0).setStartDelay(HINT_MS).setDuration(600);
            FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            low.bottomMargin = Math.round(44 * getResources().getDisplayMetrics().density);
            screen.addView(hint, low);
        }
        setContentView(screen);
        screen.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (virada != null) virada.start();
        else main.postDelayed(idle, IDLE_MS);
        if (tank != null) tank.start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        main.removeCallbacksAndMessages(null);
        if (virada != null) virada.stop();
        else if (tank != null) tank.stop();
        else sky.stop();
        finish();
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
        if (!first || virada != null) return true;
        if (tank == null) sky.launch(kind, side);
        else if (kind == Bursts.Kind.BIG) tank.feed(.2f + .6f * (float) Math.random());   // OK; the arrows only keep it open
        main.removeCallbacks(idle);
        main.postDelayed(idle, IDLE_MS);
        return true;
    }
}
