package com.gathin.tvhome;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.time.LocalDateTime;

/**
 * Local change: opens the countdown from Home, from its clock or inside the system screensaver, and from nowhere else: it
 * only runs while one of them is on screen (Android pauses Home behind a screensaver), so it can never come up over an app
 * in use. It looks again every minute until 31 December at 23:59.
 */
final class ViradaWatch {
    private final Context ctx;
    private final Runnable open;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable check = this::start;

    ViradaWatch(Activity activity) {
        this(activity, () -> activity.startActivity(new Intent(activity, FireworksActivity.class).putExtra(FireworksActivity.VIRADA, true)));
    }

    /** open: puts the countdown on screen; start() again when it is over, if this is still on screen then. */
    ViradaWatch(Context ctx, Runnable open) {
        this.ctx = ctx;
        this.open = open;
    }

    /** Also after the time was set. */
    void start() {
        stop();
        SharedPreferences p = ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE);
        LocalDateTime now = LocalDateTime.now();
        Virada v = Virada.at(now);
        if (v.starts(Virada.on(p), p.getInt(Virada.SHOWN, 0))) {
            // Written before it opens: leaving it, with Back or with Home, is for the whole year.
            p.edit().putInt(Virada.SHOWN, v.year).apply();
            open.run();
            return;
        }
        long wait = Virada.wait(now, Virada.on(p));
        if (wait >= 0) handler.postDelayed(check, wait);
    }

    void stop() { handler.removeCallbacks(check); }
}
