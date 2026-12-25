package br.tv.agente;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.AudioManager;
import android.net.Uri;
import android.provider.Settings;
import android.view.KeyEvent;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** What the agent can do on this TV. Nothing here installs, deletes, buys or changes a system setting. */
final class TvTools implements Skills.Tools {
    private static final String YOUTUBE = "com.google.android.youtube.tv", FIRE_YOUTUBE = "com.amazon.firetv.youtube";
    private final Activity activity;
    private final Runnable leaving, searching;
    private final java.util.function.BooleanSupplier wanted;

    /**
     * wanted: whether the request is still the last one, as the launcher may take its time and nothing may open over the next.
     * leaving runs just before another screen opens on purpose, so the answer is still spoken; searching, before a search.
     */
    TvTools(Activity activity, java.util.function.BooleanSupplier wanted, Runnable leaving, Runnable searching) {
        this.activity = activity;
        this.wanted = wanted;
        this.leaving = leaving;
        this.searching = searching;
    }

    /** Amazon's TVs: their microphone answers only Alexa, and their apps are listed another way. */
    static boolean fire(Context c) { return c.getPackageManager().hasSystemFeature("amazon.hardware.fire_tv"); }

    /** Fire TV, and the boxes with a phone's Android: there many apps only have the plain icon. */
    private static boolean plain(Context c) { return fire(c) || !c.getPackageManager().hasSystemFeature(PackageManager.FEATURE_LEANBACK); }

    /** What opens an app: its TV icon, else the plain one. */
    static Intent launch(Context c, String pkg) {
        Intent tv = c.getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
        return tv != null || !plain(c) ? tv : c.getPackageManager().getLaunchIntentForPackage(pkg);
    }

    private static String youtubeApp(Context c) { return launch(c, YOUTUBE) == null && launch(c, FIRE_YOUTUBE) != null ? FIRE_YOUTUBE : YOUTUBE; }

    static Intent youtube(Context c, String search) {
        return new Intent(Intent.ACTION_VIEW, new Uri.Builder().scheme("https").authority("www.youtube.com")
                .path("results").appendQueryParameter("search_query", search).build()).setPackage(youtubeApp(c));
    }

    static boolean hasYoutube(Context c) { return launch(c, youtubeApp(c)) != null; }

    private static volatile String known;

    /** The apps as last looked up, which happens while the person is still talking: asking Android for every name takes a while. */
    static String known(Context c) {
        String k = known;
        return k != null ? k : apps(c);
    }

    static String apps(Context c) {
        PackageManager pm = c.getPackageManager();
        List<ResolveInfo> found = new java.util.ArrayList<>(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        if (plain(c)) found.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        List<String[]> apps = new java.util.ArrayList<>();
        for (ResolveInfo r : found) apps.add(new String[] {r.activityInfo.packageName, String.valueOf(r.activityInfo.applicationInfo.loadLabel(pm))});
        known = lines(apps, c.getPackageName());
        return known;
    }

    /** One line for each app, without this one, however many icons it has. Each is {package, name}. */
    static String lines(List<String[]> apps, String own) {
        TreeMap<String, String> names = new TreeMap<>();
        for (String[] a : apps) if (!a[0].equals(own)) names.put(a[0], a[1]);
        StringBuilder out = new StringBuilder();
        names.forEach((pkg, label) -> out.append(label.replace('\n', ' ')).append(" = ").append(pkg).append('\n'));
        return out.toString();
    }

    @Override
    public String run(String name, Map<?, ?> in) throws Exception {
        AudioManager audio = activity.getSystemService(AudioManager.class);
        switch (name) {
            case "abrir_app": {
                Intent i = launch(activity, text(in, "pacote"));
                if (i == null) throw new IllegalArgumentException("esse app não está instalado");
                return open(i);
            }
            case "buscar_no_youtube":
                return open(youtube(activity, text(in, "busca")));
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
            case Look.TOOL:
                return Look.run(activity, text(in, "acao"), String.valueOf(in.get("cena")), screen -> onScreen(() -> activity.startIntentSender(
                        screen.getIntentSender(), null, 0, 0, 0, android.os.Build.VERSION.SDK_INT < 34 ? null : android.app.ActivityOptions.makeBasic()
                                .setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle())));
            case Quick.TOOL:
                return Quick.run(activity, text(in, "tipo"), String.valueOf(in.get("resposta")));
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
            case "previsao_do_tempo":
                return Quick.forAi(activity);
            case "abrir_configuracoes":
                switch (text(in, "tela")) {
                    case "agente": return open(new Intent(activity, SettingsActivity.class));
                    case "wifi": return settings(Settings.ACTION_WIFI_SETTINGS);
                    default: return settings(Settings.ACTION_SETTINGS);
                }
            default:
                throw new IllegalArgumentException("ferramenta desconhecida");
        }
    }

    /** Fire OS answers Android's own settings screens with one that opens nothing: there its menu is opened by name. */
    private String settings(String screen) throws Exception {
        if (fire(activity)) {
            try {
                return open(new Intent().setClassName("com.amazon.tv.launcher", "com.amazon.tv.launcher.ui.MainSettingsActivity"));
            } catch (ActivityNotFoundException | SecurityException e) {
                // Another version of it: whatever answers below.
            }
        }
        try {
            return open(new Intent(screen));
        } catch (ActivityNotFoundException e) {
            // A box without a Wi-Fi screen of its own.
            return open(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private static String text(Map<?, ?> in, String key) {
        Object v = in.get(key);
        if (!(v instanceof String) || ((String) v).trim().isEmpty()) throw new IllegalArgumentException("falta " + key);
        return ((String) v).trim();
    }

    private interface Start { void run() throws Exception; }

    private String open(Intent i) throws Exception { return onScreen(() -> activity.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))); }

    private String onScreen(Start start) throws Exception {
        Exception[] failed = new Exception[1];
        java.util.concurrent.CountDownLatch done = new java.util.concurrent.CountDownLatch(1);
        activity.runOnUiThread(() -> {
            try {
                if (activity.isFinishing() || activity.isDestroyed()) throw new IllegalStateException("a pessoa fechou o agente");
                if (!wanted.getAsBoolean()) throw new IllegalStateException("a pessoa já pediu outra coisa");
                start.run();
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
