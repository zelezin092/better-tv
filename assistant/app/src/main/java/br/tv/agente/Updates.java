package br.tv.agente;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.function.ToLongFunction;

/** Tells when a newer better-tv is out. Asks GitHub once a day, and only for one small file with three numbers. */
final class Updates {
    static final String ON = "avisar_versao";
    private static final String FOUND = "versoes", ASKED = "versoes_quando";
    private static final String FILE = "https://github.com/zelezin092/better-tv/releases/latest/download/versions.json";
    private static final long DAY_MS = 24 * 60 * 60_000L;
    private static final String[][] APPS = {{"launcher", "com.gathin.tvhome"}, {"assistant", "br.tv.agente"}, {"weather", "br.tv.clima"}};

    private Updates() { }

    static boolean on(Context c) { return options(c).getBoolean(ON, true); }

    private static SharedPreferences options(Context c) { return c.getSharedPreferences("opcoes", Context.MODE_PRIVATE); }

    /** Whether one of the installed apps is older than the released one. An app that is not here (0) does not count. */
    static boolean newer(String released, ToLongFunction<String> installed) {
        try {
            JSONObject r = new JSONObject(released);
            for (String[] a : APPS) {
                long here = installed.applyAsLong(a[1]);
                if (here > 0 && r.optLong(a[0]) > here) return true;
            }
        } catch (JSONException e) {
            // Not the file it should be: nothing to tell.
        }
        return false;
    }

    static long installed(Context c, String app) {
        try {
            return c.getPackageManager().getPackageInfo(app, 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    /** The line for Home, or null. Asks in the background: the line comes with Home's next look. */
    static String[] line(Context c) {
        if (!on(c)) return null;
        SharedPreferences p = options(c);
        long now = System.currentTimeMillis(), asked = p.getLong(ASKED, 0);
        if (now - asked > DAY_MS || asked > now) {
            p.edit().putLong(ASKED, now).apply();
            Context app = c.getApplicationContext();
            new Thread(() -> {
                try {
                    p.edit().putString(FOUND, Search.fetch(FILE)).apply();
                    if (line(app) != null) app.getContentResolver().notifyChange(AgendaProvider.CHANGED, null);
                } catch (Exception e) {
                    // No internet, or no release yet: tomorrow.
                }
            }, "updates").start();
        }
        return newer(p.getString(FOUND, ""), a -> installed(c, a)) ? line() : null;
    }

    static String[] line() { return new String[] {L.t("Versão nova do better-tv"), L.t("Abra o INSTALL no computador para atualizar.")}; }
}
