package br.tv.agente;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Bundle;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The language the agent shows, hears and speaks: the one chosen in the launcher's settings, else the TV's. The texts in
 * the code are the Portuguese ones, and each is looked up in assets/lingua: line n of en.txt is line n of pt.txt in English.
 */
final class L {
    /** Language, the tag for hearing and speaking, its name in Portuguese for Gemini, and the edition of Google News. */
    static final String[][] ALL = {
            {"pt", "pt-BR", "português do Brasil", "hl=pt-BR&gl=BR&ceid=BR:pt-419"},
            {"en", "en-US", "inglês", "hl=en-US&gl=US&ceid=US:en"},
            {"es", "es-US", "espanhol", "hl=es-419&gl=MX&ceid=MX:es-419"},
            {"ar", "ar-EG", "árabe", "hl=ar&gl=EG&ceid=EG:ar"},
            {"zh", "zh-CN", "chinês simplificado", "hl=zh-CN&gl=CN&ceid=CN:zh-Hans"},
            {"ko", "ko-KR", "coreano", "hl=ko&gl=KR&ceid=KR:ko"},
            {"ja", "ja-JP", "japonês", "hl=ja&gl=JP&ceid=JP:ja"},
            {"fr", "fr-FR", "francês", "hl=fr&gl=FR&ceid=FR:fr"},
            {"de", "de-DE", "alemão", "hl=de&gl=DE&ceid=DE:de"},
            {"it", "it-IT", "italiano", "hl=it&gl=IT&ceid=IT:it"},
            {"ru", "ru-RU", "russo", "hl=ru&gl=RU&ceid=RU:ru"},
            {"tr", "tr-TR", "turco", "hl=tr&gl=TR&ceid=TR:tr"}};

    /** Everything about one language, changed in one piece. */
    private static final class Use {
        String[] of = ALL[0];
        Locale locale = new Locale("pt", "BR");
        Map<String, String> words = Map.of();
        List<String> phrases = List.of(), channels = List.of();
    }

    interface Files { InputStream open(String name) throws IOException; }

    private static volatile Use now = new Use();

    private L() { }

    /** Before anything is shown: a quick question to the launcher. The files are read only when the language changed. */
    static synchronized void load(Context c) {
        SharedPreferences kept = c.getSharedPreferences("opcoes", Context.MODE_PRIVATE);
        String tag = kept.getString("lingua", "");
        try {
            Bundle b = c.getContentResolver().call(Uri.parse("content://com.gathin.tvhome.timers"), "language", null, null);
            if (b != null && !tag.equals(b.getString("language", ""))) {
                tag = b.getString("language", "");
                kept.edit().putString("lingua", tag).apply();
            }
        } catch (RuntimeException noLauncher) {
            // Not installed, or one from before this choice.
        }
        Locale tv = Resources.getSystem().getConfiguration().getLocales().get(0);
        set(tag.isEmpty() ? tv : Locale.forLanguageTag(tag), name -> c.getAssets().open("lingua/" + name));
    }

    /** A language there are no texts for becomes English. */
    static synchronized void set(Locale wanted, Files files) {
        String[] of = ALL[1];
        for (String[] l : ALL) if (l[0].equals(wanted.getLanguage())) of = l;
        if (of == now.of) return;
        Use u = new Use();
        u.of = of;
        u.locale = Locale.forLanguageTag(of[1]);
        if (of != ALL[0]) {
            try {
                List<String> pt = read(files, "pt.txt"), its = read(files, of[0] + ".txt");
                Map<String, String> words = new HashMap<>();
                for (int i = 0; i < Math.min(pt.size(), its.size()); i++) words.put(pt.get(i), its.get(i));
                u.words = words;
                u.phrases = read(files, of[0] + "-frases.txt");
                u.channels = read(files, of[0] + "-canais.txt");
            } catch (IOException broken) {
                // Better in Portuguese than not at all.
                u = new Use();
                u.of = of;
            }
        }
        now = u;
    }

    static List<String> read(Files files, String name) throws IOException {
        List<String> out = new ArrayList<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(files.open(name), StandardCharsets.UTF_8))) {
            for (String s; (s = in.readLine()) != null; ) if (!s.isEmpty()) out.add(s.replace("\\n", "\n"));
        }
        return out;
    }

    /** text is the Portuguese; what it is in the language in use, with its %1$s filled in when something is given. */
    static String t(String text, Object... in) {
        Use u = now;
        String s = u.words.getOrDefault(text, text);
        return in.length == 0 ? s : String.format(u.locale, s, in);
    }

    /** Portuguese has its own grammar in the code; the others use shorter sentences, with no plurals to agree. */
    static boolean pt() { return now.of == ALL[0]; }
    static boolean rtl() { return code().equals("ar"); }
    static String code() { return now.of[0]; }
    static String speech() { return now.of[1]; }
    static String name() { return now.of[2]; }
    static String news() { return now.of[3]; }
    static String country() { return now.of[1].substring(3); }
    static Locale locale() { return now.locale; }
    static List<String> phrases() { return now.phrases; }
    static List<String> channels() { return now.channels; }

    /** "3:15 PM" or "15:15", as the language writes it. */
    static String time(LocalDateTime t) { return t.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale())); }

    static String date(LocalDate d) {
        return d.format(DateTimeFormatter.ofPattern(pt() ? "EEEE, d 'de' MMMM" : android.text.format.DateFormat.getBestDateTimePattern(locale(), "EEEEdMMMM"), locale()));
    }

    /** "1 hour, 5 minutes" with the plurals of the language. */
    static String minutes(int minutes) {
        List<android.icu.util.Measure> all = new ArrayList<>();
        if (minutes >= 60) all.add(new android.icu.util.Measure(minutes / 60, android.icu.util.MeasureUnit.HOUR));
        if (minutes % 60 > 0 || minutes < 60) all.add(new android.icu.util.Measure(minutes % 60, android.icu.util.MeasureUnit.MINUTE));
        return android.icu.text.MeasureFormat.getInstance(locale(), android.icu.text.MeasureFormat.FormatWidth.WIDE)
                .formatMeasures(all.toArray(new android.icu.util.Measure[0]));
    }
}
