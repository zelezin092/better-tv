package com.gathin.tvhome;

import android.content.SharedPreferences;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Local change: what the owner made each button of the remote do (RemoteSettingsActivity), carried out by RemoteService. */
final class RemoteButtons {
    static final String MAP = "remote_map_", SEEN = "remote_seen", APP = "app:";
    /** What a button can do, in the order of the list. "" is what it always did. */
    static final String[] ACTIONS = {"", "none", "home", "back", "agent", "recents", "settings", "launcher", "playpause", "next",
            "previous", "mute", "notifications", "power_menu", "sleep", "luck", "snake"};
    static final int[] LABELS = {R.string.key_original, R.string.key_none, R.string.key_home, R.string.key_back, R.string.key_agent,
            R.string.key_recents, R.string.key_settings, R.string.key_launcher, R.string.key_playpause, R.string.key_next,
            R.string.key_previous, R.string.key_mute, R.string.key_notifications, R.string.key_power_menu, R.string.key_sleep,
            R.string.key_luck, R.string.snake_label};
    static final String HOME = id(KeyEvent.KEYCODE_HOME, 0), BACK = id(KeyEvent.KEYCODE_BACK, 0), ASSIST = id(KeyEvent.KEYCODE_ASSIST, 0),
            NETFLIX = id(KeyEvent.KEYCODE_BUTTON_3, 0), PRIME = id(KeyEvent.KEYCODE_BUTTON_7, 0);

    private RemoteButtons() { }

    /** Power, volume, the arrows and OK never change, whatever is saved. */
    static boolean fixed(int code) {
        switch (code) {
            case KeyEvent.KEYCODE_POWER: case KeyEvent.KEYCODE_SLEEP: case KeyEvent.KEYCODE_WAKEUP: case KeyEvent.KEYCODE_SOFT_SLEEP:
            case KeyEvent.KEYCODE_TV_POWER: case KeyEvent.KEYCODE_STB_POWER: case KeyEvent.KEYCODE_AVR_POWER:
            case KeyEvent.KEYCODE_VOLUME_UP: case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_DOWN: case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                return true;
            default:
                return false;
        }
    }

    /** A button by its key code, or by its scan code when Android gives it none. */
    static String id(int code, int scan) { return code != 0 ? "k" + code : "s" + scan; }

    /** Home and Back keep their own job on a held press, so nobody gets stuck inside an app. */
    static boolean keepsOnHold(String id) { return HOME.equals(id) || BACK.equals(id); }

    static Map<String, String> load(SharedPreferences p) {
        Map<String, String> out = new HashMap<>();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            if (e.getKey().startsWith(MAP) && e.getValue() instanceof String && !((String) e.getValue()).isEmpty()) {
                out.put(e.getKey().substring(MAP.length()), (String) e.getValue());
            }
        }
        return out;
    }

    /** The buttons of the stick's own remote, then the buttons that were pressed on the settings page. */
    static List<String> known(String seen) {
        List<String> out = new ArrayList<>(Arrays.asList(HOME, BACK, ASSIST, NETFLIX, PRIME));
        for (String s : seen.split(",")) if (s.matches("[ks]\\d{1,5}") && !out.contains(s) && !lockedId(s)) out.add(s);
        return out;
    }

    private static boolean lockedId(String id) { return id.charAt(0) == 'k' && fixed(Integer.parseInt(id.substring(1))); }

    static int label(String id) {
        if (id.charAt(0) != 'k') return 0;
        switch (Integer.parseInt(id.substring(1))) {
            case KeyEvent.KEYCODE_HOME: return R.string.button_home;
            case KeyEvent.KEYCODE_BACK: return R.string.button_back;
            case KeyEvent.KEYCODE_ASSIST: case KeyEvent.KEYCODE_VOICE_ASSIST: case KeyEvent.KEYCODE_SEARCH: return R.string.button_mic;
            case KeyEvent.KEYCODE_BUTTON_3: return R.string.button_netflix;
            case KeyEvent.KEYCODE_BUTTON_7: return R.string.button_prime;
            case KeyEvent.KEYCODE_MENU: return R.string.button_menu;
            case KeyEvent.KEYCODE_ALL_APPS: return R.string.button_apps;
            case KeyEvent.KEYCODE_SETTINGS: return R.string.button_settings;
            case KeyEvent.KEYCODE_VOLUME_MUTE: return R.string.button_mute;
            case KeyEvent.KEYCODE_TV_INPUT: case KeyEvent.KEYCODE_TV: return R.string.button_input;
            default: return 0;
        }
    }

    /** The number on a button without a name: "Special button 3". */
    static String number(String id) {
        int n = Integer.parseInt(id.substring(1));
        if (id.charAt(0) == 'k' && n >= KeyEvent.KEYCODE_BUTTON_1 && n <= KeyEvent.KEYCODE_BUTTON_16) n -= KeyEvent.KEYCODE_BUTTON_1 - 1;
        return String.valueOf(n);
    }
}
