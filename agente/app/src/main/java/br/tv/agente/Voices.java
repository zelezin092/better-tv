package br.tv.agente;

import android.content.SharedPreferences;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import java.util.Locale;

/** The Portuguese voices this TV already has, and how the chosen one talks. None of them needs the internet. */
final class Voices {
    static final String KEY = "voz", TONE = "tom";
    /** Name in Google's speech engine, label, hint. Measured on the TV: the low ones speak near 135 Hz, the high ones at 205 to 250. */
    static final String[][] ALL = {
            {"pt-br-x-afs-local", "Brasileira aguda", "a voz padrão"},
            {"pt-br-x-ptd-local", "Brasileira grave", "sotaque do Brasil"},
            {"pt-pt-x-sfs-local", "Portuguesa aguda 1", "sotaque de Portugal"},
            {"pt-pt-x-jfb-local", "Portuguesa aguda 2", "sotaque de Portugal"},
            {"pt-pt-x-pmj-local", "Portuguesa grave 1", "sotaque de Portugal"},
            {"pt-pt-x-jmn-local", "Portuguesa grave 2", "sotaque de Portugal"}};
    static final float LOWEST = .7f, HIGHEST = 1.3f;

    private Voices() { }

    static int chosen(SharedPreferences o) {
        String id = o.getString(KEY, ALL[0][0]);
        for (int i = 0; i < ALL.length; i++) if (ALL[i][0].equals(id)) return i;
        return 0;
    }

    static float tone(SharedPreferences o) { return clean(o.getFloat(TONE, 1)); }

    static float clean(float v) { return Math.max(LOWEST, Math.min(HIGHEST, Math.round(v * 10) / 10f)); }

    /** "normal", "+2", "−1": steps from the voice's own tone. */
    static String toneLabel(float v) {
        int steps = Math.round((v - 1) * 10);
        return steps == 0 ? L.t("normal") : steps > 0 ? "+" + steps : "−" + -steps;
    }

    /** The voices that talk without the internet in a language other than Portuguese, the best known only by their number. */
    static java.util.List<Voice> others(TextToSpeech t) {
        java.util.List<Voice> out = new java.util.ArrayList<>();
        try {
            for (Voice v : t.getVoices()) {
                if (same(v) && !v.isNetworkConnectionRequired() && !v.getName().endsWith("-language")
                        && !v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) out.add(v);
            }
        } catch (RuntimeException e) {
            // Some engines fail to list their voices.
        }
        // The region of the language in use first.
        out.sort(java.util.Comparator.comparing((Voice v) -> !v.getLocale().getCountry().equals(L.country())).thenComparing(Voice::getName));
        return out.subList(0, Math.min(8, out.size()));
    }

    /** Some voices say "zho" or "cmn" where others say "zh". */
    private static boolean same(Voice v) {
        String l = v.getLocale().getLanguage();
        return l.equals(L.code()) || l.equals(L.locale().getISO3Language()) || l.equals("cmn") && L.code().equals("zh");
    }

    static void other(TextToSpeech t, String id) {
        Voice now = t.getVoice();
        if (now != null && !id.isEmpty() && now.getName().equals(id)) return;
        if (now == null || !same(now) || id.isEmpty()) t.setLanguage(L.locale());
        if (id.isEmpty()) return;
        for (Voice v : others(t)) if (v.getName().equals(id)) t.setVoice(v);
    }

    /** Before each sentence. A voice that is gone leaves the TV's own Portuguese. */
    static void apply(TextToSpeech t, SharedPreferences o, int which) {
        t.setSpeechRate(Speed.of(o));
        t.setPitch(tone(o));
        if (!L.pt()) {
            other(t, o.getString(KEY + L.code(), ""));
            return;
        }
        Voice now = t.getVoice();
        String id = ALL[which][0];
        if (now != null && now.getName().equals(id)) return;
        try {
            for (Voice v : t.getVoices()) {
                if (v.getName().equals(id) && t.setVoice(v) == TextToSpeech.SUCCESS) return;
            }
        } catch (RuntimeException e) {
            // Some engines fail to list their voices.
        }
        t.setLanguage(new Locale("pt", "BR"));
    }
}
