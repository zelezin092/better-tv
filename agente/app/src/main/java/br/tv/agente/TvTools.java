package br.tv.agente;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.database.Cursor;
import android.media.AudioManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.KeyEvent;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** What the agent can do on this TV. Nothing here installs, deletes, buys or changes a system setting. */
final class TvTools implements Skills.Tools {
    private static final String YOUTUBE = "com.google.android.youtube.tv";
    private final Activity activity;
    private final Runnable leaving, searching;

    /** leaving runs just before another screen opens on purpose, so the answer is still spoken; searching, before a search. */
    TvTools(Activity activity, Runnable leaving, Runnable searching) {
        this.activity = activity;
        this.leaving = leaving;
        this.searching = searching;
    }

    static Intent youtube(String search) {
        return new Intent(Intent.ACTION_VIEW, new Uri.Builder().scheme("https").authority("www.youtube.com")
                .path("results").appendQueryParameter("search_query", search).build()).setPackage(YOUTUBE);
    }

    static boolean hasYoutube(Context c) { return c.getPackageManager().getLeanbackLaunchIntentForPackage(YOUTUBE) != null; }

    private static volatile String known;

    /** The apps as last looked up, which happens while the person is still talking: asking Android for every name takes a while. */
    static String known(Context c) {
        String k = known;
        return k != null ? k : apps(c);
    }

    static String apps(Context c) {
        PackageManager pm = c.getPackageManager();
        List<ResolveInfo> found = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0);
        TreeMap<String, String> names = new TreeMap<>();
        for (ResolveInfo r : found) {
            if (!r.activityInfo.packageName.equals(c.getPackageName())) {
                names.put(r.activityInfo.packageName, String.valueOf(r.activityInfo.applicationInfo.loadLabel(pm)));
            }
        }
        StringBuilder out = new StringBuilder();
        names.forEach((pkg, label) -> out.append(label.replace('\n', ' ')).append(" = ").append(pkg).append('\n'));
        known = out.toString();
        return known;
    }

    @Override
    public String run(String name, Map<?, ?> in) throws Exception {
        AudioManager audio = activity.getSystemService(AudioManager.class);
        switch (name) {
            case "abrir_app": {
                Intent i = activity.getPackageManager().getLeanbackLaunchIntentForPackage(text(in, "pacote"));
                if (i == null) throw new IllegalArgumentException("esse app não está instalado");
                return open(i);
            }
            case "buscar_no_youtube":
                return open(youtube(text(in, "busca")));
            case "volume": {
                int how;
                switch (text(in, "acao")) {
                    case "aumentar": how = AudioManager.ADJUST_RAISE; break;
                    case "diminuir": how = AudioManager.ADJUST_LOWER; break;
                    case "mudo": how = AudioManager.ADJUST_MUTE; break;
                    case "tirar_do_mudo": how = AudioManager.ADJUST_UNMUTE; break;
                    default: throw new IllegalArgumentException("ação desconhecida");
                }
                boolean step = how == AudioManager.ADJUST_RAISE || how == AudioManager.ADJUST_LOWER;
                for (int k = 0; k < (step ? 3 : 1); k++) {
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, how, AudioManager.FLAG_SHOW_UI);
                }
                return "Comando de volume enviado";
            }
            case "reproducao": {
                int key;
                switch (text(in, "acao")) {
                    case "tocar": key = KeyEvent.KEYCODE_MEDIA_PLAY; break;
                    case "pausar": key = KeyEvent.KEYCODE_MEDIA_PAUSE; break;
                    case "proximo": key = KeyEvent.KEYCODE_MEDIA_NEXT; break;
                    case "anterior": key = KeyEvent.KEYCODE_MEDIA_PREVIOUS; break;
                    default: throw new IllegalArgumentException("ação desconhecida");
                }
                audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
                audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
                return "Comando enviado ao app que está tocando";
            }
            case Skills.SEARCH:
                searching.run();
                return Search.run(text(in, "busca"), String.valueOf(in.get("periodo")));
            case Agenda.TOOL:
                return Agenda.answer(activity, text(in, "quando"));
            case Countdown.TOOL:
                return Countdown.run(activity, text(in, "acao"), String.valueOf(in.get("minutos")));
            case Notes.TOOL: {
                // Erasing all of them is only for the panel, which asks first.
                String what = text(in, "acao"), about = in.get("texto") == null ? "" : String.valueOf(in.get("texto"));
                if (what.equals(Notes.CLEAR)) throw new IllegalArgumentException("ação desconhecida");
                return Notes.run(activity, what, about);
            }
            case Quiz.TOOL:
                return open(new Intent(activity, QuizActivity.class).putExtra(QuizActivity.THEME, text(in, "tema"))
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            case Story.TOOL:
                return open(new Intent(activity, StoryActivity.class).putExtra(StoryActivity.THEME, text(in, "tema"))
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
            case Luck.TOOL:
                return open(new Intent(activity, LuckActivity.class));
            case "previsao_do_tempo": {
                StringBuilder out = new StringBuilder();
                try (Cursor c = activity.getContentResolver().query(Uri.parse("content://br.tv.clima.painel/turns"),
                        null, null, null, null)) {
                    if (c == null) throw new IllegalStateException("o app Clima não respondeu");
                    while (c.moveToNext()) {
                        out.append(c.getString(c.getColumnIndexOrThrow("top_line"))).append(": ")
                                .append(c.getString(c.getColumnIndexOrThrow("headline"))).append(". ")
                                .append(c.getString(c.getColumnIndexOrThrow("detail"))).append('\n');
                    }
                }
                return out.toString();
            }
            case "abrir_configuracoes":
                switch (text(in, "tela")) {
                    case "agente": return open(new Intent(activity, SettingsActivity.class));
                    case "wifi": return open(new Intent(Settings.ACTION_WIFI_SETTINGS));
                    default: return open(new Intent(Settings.ACTION_SETTINGS));
                }
            default:
                throw new IllegalArgumentException("ferramenta desconhecida");
        }
    }

    private static String text(Map<?, ?> in, String key) {
        Object v = in.get(key);
        if (!(v instanceof String) || ((String) v).trim().isEmpty()) throw new IllegalArgumentException("falta " + key);
        return ((String) v).trim();
    }

    private String open(Intent i) throws Exception {
        Exception[] failed = new Exception[1];
        java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        activity.runOnUiThread(() -> {
            try {
                if (activity.isFinishing() || activity.isDestroyed()) throw new IllegalStateException("a pessoa fechou o agente");
                activity.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                leaving.run();
            } catch (Exception e) {
                failed[0] = e;
            }
            done.countDown();
        });
        done.await();
        if (failed[0] != null) throw failed[0];
        return "Aberto";
    }
}
