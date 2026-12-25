package com.gathin.tvhome;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Local change: what the voice agent may change in the look of the TV: the screensaver's scene, the next wallpaper, and the
 * fireworks, the fish and the snake on screen. It comes in through {@link TimerProvider}, which checks who asks. The answer's
 * "state" is done, unknown (no such scene), none (no other wallpaper for now) or late, words that no launcher before this
 * one says: that is how the agent tells it from an older one.
 */
final class Looks {
    static final String METHOD = "look", SCENE = "scene", FIREWORKS = "fireworks", FISH = "fish", SNAKE = "snake", WALLPAPER = "wallpaper";
    static final String DONE = "done", UNKNOWN = "unknown", NONE = "none", LATE = "late";
    /** Words of the scenes' names that say little by themselves: "everything", "digital" or "brightness" is not yet a scene. As plain leaves them. */
    private static final List<String> VAGUE = Arrays.asList("northern", "digital", "brilho", "brillo", "papel", "parede", "tudo", "viagem", "vaga", "lumes", "cada",
            "pantalla", "todo", "ecran", "tout", "numerique", "digitaler", "ganz", "mich", "tutto", "digitale",
            "полностью", "поле", "цифровои", "меня",
            "duvar", "kagıdı", "tamamen", "kuzey", "ates", "dijital", "beni", "acılan", "كامل", "رقمي",
            "数字", "北极", "给我", "デジタル", "디지털", "완전한", "선택");

    private Looks() { }

    /** On the main thread. */
    static Bundle answer(Context app, String what, String name) {
        switch (String.valueOf(what)) {
            case SCENE: {
                Context c = LauncherLocale.wrap(app);
                Saver.Scene[] scenes = Saver.Scene.values();
                String[][] names = new String[scenes.length + 1][];
                for (int i = 0; i < scenes.length; i++) {
                    Skyline.Town town = scenes[i].town;
                    names[i] = new String[] {scenes[i].name(c), scenes[i].name(), town == null ? null : town.name(c.getResources().getConfiguration().getLocales().get(0))};
                }
                names[scenes.length] = new String[] {c.getString(R.string.saver_surprise), Saver.SURPRISE, null};
                int found = find(name, names);
                if (found < 0) return TimerProvider.state(UNKNOWN);
                Saver.keep(app.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE), found == scenes.length ? null : scenes[found]);
                Bundle b = TimerProvider.state(DONE);
                b.putString("name", names[found][0]);
                return b;
            }
            // In a task of its own, so that Back returns to what was on.
            case FIREWORKS: return screen(app, 1, new Intent(app, FireworksActivity.class).addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK));
            case FISH: return screen(app, 2, new Intent(app, FireworksActivity.class).putExtra(FireworksActivity.AQUARIUM, true).addFlags(Intent.FLAG_ACTIVITY_MULTIPLE_TASK));
            case SNAKE: return screen(app, 3, new Intent(app, SnakeActivity.class));
            case WALLPAPER: return TimerProvider.state(WallpaperPlayer.next(app, Config.load(app)) ? DONE : NONE);
            default: return TimerProvider.state("refused");   // as the launchers before this one
        }
    }

    /**
     * The agent opens it, from its panel: that one is on screen, and Android refuses screens opened from behind. The screens
     * stay closed to every other app: this is leave for this one, and nothing in it can be changed.
     */
    private static Bundle screen(Context app, int which, Intent screen) {
        Bundle b = TimerProvider.state(DONE);
        b.putParcelable("screen", PendingIntent.getActivity(app, which, screen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
        return b;
    }

    /**
     * Which of the names was said, or -1: a whole one, "Aquarium", the city of a window, "Tokyo", or a piece that only one of them has,
     * "stars". Each of names is what the settings show, the name in the code, and the city or null.
     */
    static int find(String said, String[][] names) {
        String s = plain(said);
        if (s.isEmpty()) return -1;
        // However its words are parted: "vagalumes" is "Vaga-lumes".
        String together = s.replace(" ", "");
        for (int i = 0; i < names.length; i++) {
            for (String name : names[i]) if (name != null && plain(name).replace(" ", "").equals(together)) return i;
        }
        // Chinese, Japanese and Korean, where a word is short and the next one may follow without a space.
        boolean signs = s.matches("[\\p{IsHan}\\p{IsHiragana}\\p{IsKatakana}\\p{IsHangul}ー ]+");
        if (VAGUE.contains(s) || s.length() < (signs ? 2 : s.matches("[\\p{IsArabic} ]+") ? 3 : 4)) return -1;
        int found = -1;
        for (int i = 0; i < names.length; i++) {
            String name = plain(names[i][0]);
            if (!(signs ? name.contains(s) : (" " + name + " ").contains(" " + s + " "))) continue;
            if (found >= 0) return -1;
            found = i;
        }
        // Of the windows, only the city: "new" is not New York.
        return found >= 0 && names[found][2] == null ? found : -1;
    }

    /** Small letters without accents, and without the Arabic article, which may or may not be said. */
    static String plain(String s) {
        if (s == null) return "";
        String apart = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("[\u0300-\u036f\u064b-\u065f]", "");
        return Normalizer.normalize(apart, Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{Nd}]+", " ").trim()
                .replaceAll("(^| )(?:ال)+(?=\\p{L}{2})", "$1");
    }
}
