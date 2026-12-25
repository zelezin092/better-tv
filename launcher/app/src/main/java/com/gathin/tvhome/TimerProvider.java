package com.gathin.tvhome;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/**
 * Local change: where the voice agent sets the timers. Only {@link #call}, and only for the agent signed with this
 * launcher's own key. The answer always says what really happened: "state" is ok, off (RemoteService is not running),
 * disabled (switched off in the settings) or refused, with the milliseconds left in "kitchen" and "sleep". "now" switches the TV off and
 * "can" says whether that would work. "look" changes what the TV looks like (Looks), which needs neither the timers nor
 * their service.
 */
public final class TimerProvider extends ContentProvider {
    private static final String AGENT = "br.tv.agente";

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        // Nothing private, and the weather app asks for it too.
        if (method.equals("language")) {
            Bundle b = new Bundle();
            b.putString("language", Config.load(getContext()).locale);
            return b;
        }
        if (!AGENT.equals(getCallingPackage())
                || getContext().getPackageManager().checkSignatures(getContext().getPackageName(), AGENT) != PackageManager.SIGNATURE_MATCH) {
            throw new SecurityException("only for the agent");
        }
        int minutes = extras == null ? 0 : extras.getInt("minutes");
        // The timers live on the main thread; one that could not be reached in time is withdrawn, not left to happen later.
        FutureTask<Bundle> task = new FutureTask<>(() -> method.equals(Looks.METHOD)
                ? Looks.answer(getContext(), arg, extras == null ? null : extras.getString(Looks.SCENE)) : answer(method, arg, minutes));
        new Handler(Looper.getMainLooper()).post(task);
        try {
            return task.get(2, TimeUnit.SECONDS);
        } catch (Exception late) {
            task.cancel(false);
            return state(method.equals(Looks.METHOD) ? Looks.LATE : "refused");
        }
    }

    private static Bundle answer(String method, String kind, int minutes) {
        TimerPill timers = RemoteService.running == null ? null : RemoteService.running.timers;
        if (timers == null) return state("off");
        // Switching off at once is no timer: it does not depend on their setting.
        if (method.equals("can") || method.equals("now")) {
            if (method.equals("now")) RemoteService.running.sleepSoon();
            return state("ok");
        }
        if (!timers.allowed()) return state("disabled");
        boolean sleep = "sleep".equals(kind);
        switch (method) {
            case "set":
                if (!Timers.valid(minutes) || !sleep && !"kitchen".equals(kind)) return state("refused");
                timers.set(sleep, minutes);
                break;
            case "left": break;
            case "cancel": break;
            default: return state("refused");
        }
        Bundle b = state("ok");
        // One that is ringing has nothing left, and is still there to be cancelled.
        b.putLong("kitchen", timers.ringing() ? Math.max(1, timers.left(false)) : timers.left(false));
        b.putLong("sleep", timers.left(true));
        if (method.equals("cancel")) timers.cancel();   // the answer carries what there was
        return b;
    }

    static Bundle state(String state) {
        Bundle b = new Bundle();
        b.putString("state", state);
        return b;
    }

    @Override public boolean onCreate() { return true; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
