package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Local change: the spoken timers at work, inside RemoteService, the only part of the launcher that may draw over an app.
 * The pill is on screen for a timer's last minute only and takes neither the focus nor a touch. There is one callback,
 * for the next moment something changes. Main thread only.
 */
final class TimerPill {
    private static final int TONES = 3, TONE_MS = 180, TONE_EVERY_MS = 650, TONE_VOLUME = 35;

    /** Another one when the language changes. */
    Context ctx;
    /** The service's own: only that one may add this kind of window. */
    private final WindowManager windows;
    private final SharedPreferences saved;
    private final Handler main;
    private final Runnable sleepNow, tick = this::tick;
    private final Timers timers = new Timers();
    private LinearLayout pill;
    private TextView first, second;
    private ToneGenerator tones;
    private boolean rang, backTaken;

    TimerPill(Context words, WindowManager windows, SharedPreferences saved, Handler main, Runnable sleepNow) {
        ctx = words;
        this.windows = windows;
        this.saved = saved;
        this.main = main;
        this.sleepNow = sleepNow;
        long wall = System.currentTimeMillis(), now = SystemClock.elapsedRealtime();
        boolean same = saved.getInt(Timers.BOOT, -1) == boot();
        timers.kitchen = Timers.restored(same, saved.getLong(Timers.KITCHEN + Timers.UP, 0), saved.getLong(Timers.KITCHEN, 0), wall, now);
        // After a power cut the clock may still be wrong: the TV must not switch itself off for a timer of another day.
        timers.sleep = same ? Timers.restored(true, saved.getLong(Timers.SLEEP + Timers.UP, 0), 0, wall, now) : 0;
        if (!allowed()) timers.kitchen = timers.sleep = 0;
        save();
        tick();
    }

    boolean allowed() { return saved.getBoolean(Timers.ON, true); }

    void set(boolean sleep, int minutes) {
        long end = SystemClock.elapsedRealtime() + minutes * Timers.MINUTE;
        if (sleep) timers.sleep = end;
        else {
            timers.kitchen = end;
            rang = false;
        }
        save();
        tick();
    }

    void cancel() {
        timers.kitchen = timers.sleep = 0;
        save();
        tick();
    }

    /** Milliseconds left; 0 when it is not set. */
    long left(boolean sleep) {
        long end = sleep ? timers.sleep : timers.kitchen;
        return end == 0 ? 0 : Math.max(0, end - SystemClock.elapsedRealtime());
    }

    /** Back in the last minute before the TV switches off: it cancels that, press and release, and nothing else sees it. */
    boolean takes(KeyEvent e) {
        if (e.getKeyCode() != KeyEvent.KEYCODE_BACK) return false;
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (backTaken) {
            if (!down) backTaken = false;
            else if (e.getRepeatCount() == 0) backTaken = false;   // the release was lost: a new press
            if (!down || e.getRepeatCount() > 0) return true;
        }
        if (!down || e.getRepeatCount() > 0 || Timers.seconds(timers.sleep, SystemClock.elapsedRealtime()) == 0) return false;
        backTaken = true;
        timers.sleep = 0;
        save();
        tick();
        return true;
    }

    void stop() {
        main.removeCallbacks(tick);
        hide();
        quiet();
    }

    /** The ends by the wall clock, which goes on through a restart. */
    private void save() {
        long shift = System.currentTimeMillis() - SystemClock.elapsedRealtime();
        saved.edit().putLong(Timers.KITCHEN, timers.kitchen == 0 ? 0 : timers.kitchen + shift)
                .putLong(Timers.SLEEP, timers.sleep == 0 ? 0 : timers.sleep + shift).putInt(Timers.BOOT, boot())
                .putLong(Timers.KITCHEN + Timers.UP, timers.kitchen).putLong(Timers.SLEEP + Timers.UP, timers.sleep).apply();
    }

    /** How many times this TV was switched on. */
    private int boot() { return android.provider.Settings.Global.getInt(ctx.getContentResolver(), android.provider.Settings.Global.BOOT_COUNT, 0); }

    boolean ringing() { return timers.ringing(SystemClock.elapsedRealtime()); }

    /** The callback stands still while the TV is suspended and the timers do not: looks again when it wakes. */
    void woke() { tick(); }

    private void tick() {
        main.removeCallbacks(tick);
        long now = SystemClock.elapsedRealtime(), before = timers.kitchen + timers.sleep;
        boolean off = timers.settle(now);
        if (before != timers.kitchen + timers.sleep) save();
        int left = Timers.seconds(timers.kitchen, now), toOff = Timers.seconds(timers.sleep, now);
        String kitchen = timers.ringing(now) ? ctx.getString(R.string.timer_over)
                : left == 0 ? "" : ctx.getString(R.string.timer_left, left / 60, left % 60);
        String sleep = toOff == 0 ? "" : toOff == 60 ? ctx.getString(R.string.timer_off_minute) : ctx.getString(R.string.timer_off_seconds, toOff);
        show(kitchen, sleep);
        if (timers.ringing(now) && !rang) {
            rang = true;
            ring();
        }
        if (off) sleepNow.run();
        long next = timers.next(now);
        if (next >= 0) main.postDelayed(tick, next);
    }

    private void show(String a, String b) {
        if (a.isEmpty() && b.isEmpty()) {
            hide();
            return;
        }
        // The TV does not widen the window for longer words ("Tempo esgotado" was cut off): they get a new one.
        if (pill != null && (a.length() > first.length() || b.length() > second.length())) hide();
        if (pill == null) build();
        if (pill == null) return;
        put(first, a);
        put(second, b);
    }

    private static void put(TextView view, String words) {
        view.setVisibility(words.isEmpty() ? View.GONE : View.VISIBLE);
        if (words.contentEquals(view.getText())) return;
        // Room for any digits from the start: the window keeps the width it opened with.
        if (view.getText().length() == 0) {
            float widest = 0;
            for (char d = '0'; d <= '9'; d++) widest = Math.max(widest, view.getPaint().measureText(words.replaceAll("[0-9]", String.valueOf(d))));
            view.setMinWidth((int) Math.ceil(widest) + 2);
        }
        view.setText(words);
    }

    private void build() {
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Math.round(18 * d), Math.round(9 * d), Math.round(18 * d), Math.round(10 * d));
        GradientDrawable back = new GradientDrawable();
        back.setColor(0xE6121722);
        back.setCornerRadius(20 * d);
        box.setBackground(back);
        first = line(box);
        second = line(box);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.RIGHT;
        lp.x = Math.round(36 * d);
        lp.y = Math.round(28 * d);
        lp.setTitle("timer");
        try {
            windows.addView(box, lp);
            pill = box;
        } catch (RuntimeException refused) {
            // The timer still ends as it should, only unseen.
        }
    }

    private TextView line(LinearLayout box) {
        TextView t = new TextView(ctx);
        t.setTextSize(16);
        t.setTextColor(0xFFF6F1EA);
        t.setTypeface(ctx.getResources().getFont(R.font.outfit_medium));
        t.setSingleLine(true);
        box.addView(t);
        return t;
    }

    private void hide() {
        if (pill == null) return;
        try {
            windows.removeViewImmediate(pill);
        } catch (RuntimeException gone) {
            // The service is going away and took it along.
        }
        pill = null;
    }

    private void ring() {
        quiet();
        ToneGenerator t;
        try {
            t = new ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME);
        } catch (RuntimeException noSound) {
            return;   // the pill says it
        }
        tones = t;
        for (int i = 0; i < TONES; i++) main.postDelayed(() -> { if (tones == t) t.startTone(ToneGenerator.TONE_PROP_BEEP, TONE_MS); }, i * TONE_EVERY_MS);
        main.postDelayed(() -> { if (tones == t) quiet(); }, TONES * TONE_EVERY_MS + 500);
    }

    private void quiet() {
        if (tones != null) tones.release();
        tones = null;
    }
}
