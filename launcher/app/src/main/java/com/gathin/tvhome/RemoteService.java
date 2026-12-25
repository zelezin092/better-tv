package com.gathin.tvhome;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.UserManager;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Local change: gives the remote's buttons the jobs chosen in RemoteSettingsActivity. It is an accessibility service
 * because Android offers no other way to change a button; it never reads what is on screen, and shows only the spoken timers' last minute (TimerPill). Only when the Netflix or
 * Prime Video button has another job does it also ask which app came to the front: see AppButtons.
 * A button nobody changed passes through untouched, and so do power, volume, the arrows and OK, always.
 */
public final class RemoteService extends AccessibilityService {
    interface Learner {
        /** A button was pressed on the settings page. */
        void pressed(String id);
    }

    private static final long HOLD_MS = 700;
    static RemoteService running;
    /** The settings page while it is on screen. Home and Back still work there as they always did. */
    static Learner learner;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Map<String, Runnable> holding = new HashMap<>();
    /** Buttons whose press was answered here, so that their release is too. */
    private final Set<String> taken = new HashSet<>();
    private final AppButtons apps = new AppButtons();
    private Map<String, String> jobs = Collections.emptyMap();
    private SharedPreferences choices;
    private BroadcastReceiver unlocked, woke;
    /** The spoken timers, once the choices could be read. */
    TimerPill timers;
    private final SharedPreferences.OnSharedPreferenceChangeListener changed = (p, key) -> {
        if (timers != null && (key == null || key.equals(Config.LANGUAGE_KEY))) timers.ctx = words();
        if (key == null || key.startsWith(RemoteButtons.MAP)) use(RemoteButtons.load(p));
        if (timers != null && (key == null || key.equals(Timers.ON)) && !timers.allowed()) timers.cancel();
    };

    @Override
    protected void onServiceConnected() {
        running = this;
        // The choices can only be read once the user is unlocked, which at power-on comes after this.
        unlocked = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) { load(); }
        };
        registerReceiver(unlocked, new IntentFilter(Intent.ACTION_USER_UNLOCKED));
        woke = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) { if (timers != null) timers.woke(); }
        };
        registerReceiver(woke, new IntentFilter(Intent.ACTION_SCREEN_ON));
        load();
    }

    private void load() {
        if (choices != null || !getSystemService(UserManager.class).isUserUnlocked()) return;
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        choices.registerOnSharedPreferenceChangeListener(changed);
        use(RemoteButtons.load(choices));
        timers = new TimerPill(words(), getSystemService(WindowManager.class), choices, main, () -> run("sleep"));
    }

    private Context words() {
        try {
            return LauncherLocale.wrap(this);
        } catch (RuntimeException badConfig) {
            // The TV's own language: the buttons must work whatever the theme says.
            return this;
        }
    }

    private void use(Map<String, String> now) {
        jobs = now;
        AccessibilityServiceInfo info = getServiceInfo();
        if (info == null) return;
        int events = AppButtons.needed(now) ? AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED : 0;
        if (info.eventTypes == events) return;
        if (events != 0) apps.front = null;
        info.eventTypes = events;
        // setServiceInfo() drops the XML's flag, and the keys with it.
        info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        setServiceInfo(info);
    }

    /** This launcher is about to open something. */
    static void opening(Intent i) {
        if (running == null || i == null) return;
        String pkg = i.getComponent() != null ? i.getComponent().getPackageName() : i.getPackage();
        running.apps.expect(pkg, SystemClock.uptimeMillis());
    }

    @Override
    public void onDestroy() {
        if (running == this) running = null;
        if (choices != null) choices.unregisterOnSharedPreferenceChangeListener(changed);
        if (unlocked != null) unregisterReceiver(unlocked);
        if (woke != null) unregisterReceiver(woke);
        if (timers != null) timers.stop();
        timers = null;
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        long now = SystemClock.uptimeMillis();
        if (pkg.equals(AppButtons.AGENT)) {
            apps.agentSeen(now);
            return;
        }
        if (pkg.equals(getPackageName())) {
            // Its settings, dialogs and screensaver leave the app in front as it was.
            if (!MainActivity.class.getName().contentEquals(String.valueOf(event.getClassName()))) return;
            pkg = AppButtons.HOME;
        } else if (getPackageManager().getLeanbackLaunchIntentForPackage(pkg) == null) return;
        if (!apps.opened(pkg, jobs, now)) return;
        String job = jobs.get(AppButtons.button(pkg));
        boolean first = apps.first(now);
        if (first && job.startsWith(RemoteButtons.APP)) {
            run(job);
            return;
        }
        // The other jobs belong to what was on screen before the button.
        open(AppButtons.HOME.equals(apps.before) ? new Intent(this, MainActivity.class)
                : getPackageManager().getLeanbackLaunchIntentForPackage(apps.before));
        if (first && !job.equals("home")) main.postDelayed(() -> run(job), 700);
        else if (first) run(job);
    }

    @Override public void onInterrupt() { }

    @Override
    protected boolean onKeyEvent(KeyEvent e) {
        if (timers != null && timers.takes(e)) return true;
        if (RemoteButtons.fixed(e.getKeyCode())) return false;
        String id = RemoteButtons.id(e.getKeyCode(), e.getScanCode());
        if (e.getAction() == KeyEvent.ACTION_UP) {
            Runnable hold = holding.remove(id);
            if (hold != null) {
                main.removeCallbacks(hold);
                if (!e.isCanceled()) run(jobs.get(id));
            }
            return taken.remove(id);
        }
        if (e.getRepeatCount() > 0) return taken.contains(id);
        boolean keeps = RemoteButtons.keepsOnHold(id);
        if (learner != null) {
            if (keeps) return false;
            taken.add(id);
            learner.pressed(id);
            return true;
        }
        String job = jobs.get(id);
        if (job == null) return false;
        taken.add(id);
        if (keeps) {
            Runnable hold = () -> {
                holding.remove(id);
                performGlobalAction(RemoteButtons.HOME.equals(id) ? GLOBAL_ACTION_HOME : GLOBAL_ACTION_BACK);
            };
            holding.put(id, hold);
            main.postDelayed(hold, HOLD_MS);
        } else run(job);
        return true;
    }

    private void run(String job) {
        if (job == null) return;
        if (job.startsWith(RemoteButtons.APP)) {
            String pkg = job.substring(RemoteButtons.APP.length());
            Intent app = getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
            open(app != null ? app : getPackageManager().getLaunchIntentForPackage(pkg));
            return;
        }
        switch (job) {
            case "home": performGlobalAction(GLOBAL_ACTION_HOME); break;
            case "back": performGlobalAction(GLOBAL_ACTION_BACK); break;
            case "recents": performGlobalAction(GLOBAL_ACTION_RECENTS); break;
            case "notifications": performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS); break;
            case "power_menu": performGlobalAction(GLOBAL_ACTION_POWER_DIALOG); break;
            case "sleep":
                if (android.os.Build.VERSION.SDK_INT >= 28) performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN);
                else open(null);   // Android 8 has no such action: said, instead of a button that does nothing
                break;
            case "agent": open(new Intent(Intent.ACTION_ASSIST).setPackage("br.tv.agente")); break;
            case "luck": open(new Intent("br.tv.agente.CANAL").setPackage("br.tv.agente")); break;
            case "snake": open(new Intent(this, SnakeActivity.class)); break;
            case "settings": open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)); break;
            case "launcher":
                open(new Intent(this, MainActivity.class).setAction("com.gathin.tvhome.action.LAUNCHER_SETTINGS"));
                break;
            case "playpause": media(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); break;
            case "next": media(KeyEvent.KEYCODE_MEDIA_NEXT); break;
            case "previous": media(KeyEvent.KEYCODE_MEDIA_PREVIOUS); break;
            case "mute":
                getSystemService(AudioManager.class).adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE,
                        AudioManager.FLAG_SHOW_UI);
                break;
            default: // "none"
        }
    }

    /** Asked for by the agent, once its own question was answered with a yes; the answer goes back first. */
    void sleepSoon() { main.postDelayed(() -> run("sleep"), 400); }

    private void media(int code) {
        AudioManager audio = getSystemService(AudioManager.class);
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
    }

    private void open(Intent i) {
        try {
            if (i != null) {
                opening(i);
                startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            }
        } catch (RuntimeException gone) {
            // Said below.
        }
        Toast.makeText(this, R.string.not_available, Toast.LENGTH_SHORT).show();
    }
}
