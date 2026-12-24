package com.gathin.tvhome;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.time.LocalDateTime;

/**
 * Local change: opens the countdown from Home or from its clock, and from nowhere else: it only runs between their
 * onResume() and onPause(), so it can never come up over an app. It looks again at least once an hour until 31 December at 23:59.
 */
final class ViradaWatch {
    private final Activity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable check = this::start;

    ViradaWatch(Activity activity) { this.activity = activity; }

    /** Also after the time was set. */
    void start() {
        stop();
        SharedPreferences p = activity.getSharedPreferences(Config.SETTINGS_NAME, Activity.MODE_PRIVATE);
        LocalDateTime now = LocalDateTime.now();
        Virada v = Virada.at(now);
        if (v.starts(Virada.on(p), p.getInt(Virada.SHOWN, 0))) {
            // Written before it opens: leaving it, with Back or with Home, is for the whole year.
            p.edit().putInt(Virada.SHOWN, v.year).apply();
            activity.startActivity(new Intent(activity, FireworksActivity.class).putExtra(FireworksActivity.VIRADA, true));
            return;
        }
        long wait = Virada.wait(now, Virada.on(p));
        if (wait >= 0) handler.postDelayed(check, wait);
    }

    void stop() { handler.removeCallbacks(check); }
}
