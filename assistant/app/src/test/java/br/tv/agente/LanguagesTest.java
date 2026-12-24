package br.tv.agente;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The texts and the plain commands in every language that can be chosen. */
public class LanguagesTest {
    private static final L.Files FILES = name -> new FileInputStream("src/main/assets/lingua/" + name);
    private static final String APPS = "Netflix = nf\nYouTube = yt\n";

    private static void use(String language) { L.set(new Locale(language), FILES); }

    @After public void back() { use("pt"); }

    private static String on(String said) {
        Shortcuts.Command c = Shortcuts.of(said, APPS);
        return c == null ? "IA" : c.tool + " " + new java.util.TreeMap<>(c.input);
    }

    @Test public void everyTextInTheCodeIsInTheList() throws Exception {
        Set<String> known = new HashSet<>(L.read(FILES, "pt.txt"));
        Pattern said = Pattern.compile("\\bL\\.t\\(\"((?:[^\"\\\\]|\\\\.)*)\"\\s*[,)]");
        int found = 0;
        for (File f : new File("src/main/java/br/tv/agente").listFiles()) {
            Matcher m = said.matcher(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
            while (m.find()) {
                String key = m.group(1).replace("\\n", "\n").replace("\\\"", "\"");
                assertTrue(f.getName() + ": " + key, known.contains(key));
                found++;
            }
        }
        assertTrue("" + found, found > 100);
    }

    @Test public void everyLanguageHasEveryText() throws Exception {
        List<String> pt = L.read(FILES, "pt.txt");
        Pattern hole = Pattern.compile("%\\d\\$[\\d.]*[sdf]|%%");
        for (String[] l : L.ALL) {
            List<String> its = L.read(FILES, l[0] + ".txt");
            assertEquals(l[0], pt.size(), its.size());
            for (int i = 0; i < pt.size(); i++) {
                List<String> a = new java.util.ArrayList<>(), b = new java.util.ArrayList<>();
                for (Matcher m = hole.matcher(pt.get(i)); m.find(); ) a.add(m.group());
                for (Matcher m = hole.matcher(its.get(i)); m.find(); ) b.add(m.group());
                java.util.Collections.sort(a);
                java.util.Collections.sort(b);
                assertEquals(l[0] + ": " + its.get(i), a, b);
            }
        }
    }

    /** Each sentence, said as it is written, does its own job and not that of another line. */
    @Test public void everyPhraseDoesItsJob() throws Exception {
        for (String[] l : L.ALL) {
            if (l[0].equals("pt")) continue;
            use(l[0]);
            for (String line : L.phrases()) {
                String[] all = line.split("\\|");
                if (all[0].equals("fresh")) continue;
                for (int i = 1; i < all.length; i++) {
                    String said = all[i].replace("#", "12").replace("*", "Netflix"), at = l[0] + " " + all[0] + ": " + said;
                    if (all[0].equals("yes")) {
                        assertTrue(at, Notes.yes(said));
                        continue;
                    }
                    String did = on(said);
                    assertTrue(at + " -> " + did, did.contains(expected(all[0])));
                    if (all[i].contains("#")) assertTrue(at + " -> " + did, did.contains("12"));
                    if (all[i].contains("*") && !all[0].equals("open")) assertTrue(at + " -> " + did, did.toLowerCase(Locale.ROOT).contains("netflix"));
                }
            }
        }
    }

    private static String expected(String job) {
        switch (job) {
            case "up": return "volume {acao=aumentar";
            case "down": return "volume {acao=diminuir";
            case "mute": return "volume {acao=mudo";
            case "unmute": return "volume {acao=tirar_do_mudo";
            case "pause": return "reproducao {acao=pausar";
            case "play": return "reproducao {acao=tocar";
            case "next": return "reproducao {acao=proximo";
            case "prev": return "reproducao {acao=anterior";
            case "today": return Agenda.TOOL + " {quando=hoje";
            case "tomorrow": return Agenda.TOOL + " {quando=amanha";
            case "week": return Agenda.TOOL + " {quando=semana";
            case "nextweek": return Agenda.TOOL + " {quando=" + Agenda.NEXT;
            case "warn": return Countdown.TOOL + " {acao=" + Countdown.WARN;
            case "off": return Countdown.TOOL + " {acao=" + Countdown.OFF;
            case "left": return Countdown.TOOL + " {acao=" + Countdown.LEFT;
            case "cancel": return Countdown.TOOL + " {acao=" + Countdown.CANCEL;
            case "notes": return Notes.TOOL + " {acao=" + Notes.READ;
            case "wipe": return Notes.TOOL + " {acao=" + Notes.CLEAR;
            case "remove": return Notes.TOOL + " {acao=" + Notes.REMOVE;
            case "note": return Notes.TOOL + " {acao=" + Notes.ADD;
            case "quiz": return Quiz.TOOL;
            case "story": return Story.TOOL;
            case "luck": return Luck.TOOL;
            case "youtube": return "buscar_no_youtube";
            case "settings": return "abrir_configuracoes";
            case "open": return "nf";
            default: throw new AssertionError(job);
        }
    }

    @Test public void whatIsNotACommandGoesToGemini() {
        String[][] asked = {{"en", "what is the capital of France", "open the door", "notebook prices", "I want to know about volume"},
                {"es", "cuál es la capital de Francia"}, {"fr", "quelle est la capitale de la France"}, {"de", "was ist die Hauptstadt von Frankreich"},
                {"it", "qual è la capitale della Francia"}, {"ru", "какая столица Франции"}, {"tr", "Fransa'nın başkenti neresi"},
                {"ar", "ما هي عاصمة فرنسا"}, {"zh", "法国的首都是哪里"}, {"ja", "フランスの首都はどこ"}, {"ko", "프랑스의 수도는 어디야"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) {
                assertEquals(a[i], "IA", on(a[i]));
                assertFalse(a[i], Notes.yes(a[i]));
            }
        }
    }

    @Test public void theNewsNeedTheInternet() {
        String[][] asked = {{"en", "latest news"}, {"ja", "今日のニュースは"}, {"zh", "今天有什么新闻"}, {"ko", "오늘 뉴스 알려줘"}, {"ar", "ما آخر الأخبار"}, {"ru", "Какой счёт матча"}, {"de", "Wer hat gewonnen?"}};
        for (String[] a : asked) {
            use(a[0]);
            assertTrue(a[1], Search.fresh(a[1]));
        }
    }

    @Test public void anotherLanguageIsEnglish() {
        use("sv");
        assertEquals("en", L.code());
        assertEquals("Settings", L.t("Configurações"));
        use("pt");
        assertEquals("Configurações", L.t("Configurações"));
    }

    @Test public void theLuckyChannelSearchesInTheLanguage() {
        for (String[] l : L.ALL) {
            use(l[0]);
            for (int hour = 0; hour < 24; hour++) assertNotNull(Luck.pick(hour, new java.util.ArrayList<>(), new Random(hour)));
        }
    }

    @Test public void longStoriesWithoutSpacesAreCut() {
        for (String one : new String[] {"むかしむかし、あるところにおじいさんが住んでいました。", "从前有一座山，山上有一座庙。", "字"}) {
            String all = String.join("", java.util.Collections.nCopies(200, one));
            List<String> pieces = Story.pieces(all, 220);
            assertEquals(all, String.join("", pieces));
            for (String p : pieces) assertTrue("" + p.length(), p.length() <= 220);
        }
    }
}
