package br.tv.agente;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Test;

import java.io.FileInputStream;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

/** Every example on screen has to work when it is said. */
public class TipsTest {
    private static final L.Files FILES = name -> new FileInputStream("src/main/assets/lingua/" + name);
    /** In the order of Tips.ALL: what the TV has to understand; null for what is for the AI. */
    private static final String[] WANTED = {Quick.TOOL + " {tipo=hora}", Quick.TOOL + " {tipo=data}", Quick.TOOL + " {resposta=96, tipo=conta}", Quick.TOOL + " {tipo=moeda}",
            Notes.TOOL + " {acao=anotar, texto=", Countdown.TOOL + " {acao=avisar, minutos=10}", Countdown.TOOL + " {acao=desligar, minutos=30}", Quick.TOOL + " {tipo=chuva_amanha}",
            Quick.TOOL + " {tipo=clima}", Agenda.TOOL + " {quando=hoje}", "buscar_no_youtube {busca=", Luck.TOOL + " {}", Story.TOOL + " {tema=", Quiz.TOOL + " {tema=", null, null, null};

    private static void use(String language) { L.set(new Locale(language), FILES); }

    @After public void back() { use("pt"); }

    private static Tips.Need needs(String tool) {
        if (tool.equals(Countdown.TOOL)) return Tips.Need.TIMER;
        if (tool.equals(Agenda.TOOL)) return Tips.Need.CALENDAR;
        if (tool.equals("buscar_no_youtube") || tool.equals(Luck.TOOL)) return Tips.Need.YOUTUBE;
        if (tool.equals(Story.TOOL) || tool.equals(Quiz.TOOL)) return Tips.Need.KEY;
        assertTrue(tool, tool.equals(Quick.TOOL) || tool.equals(Notes.TOOL));
        return Tips.Need.NOTHING;
    }

    @Test public void everyExampleIsUnderstoodInEveryLanguage() throws Exception {
        assertEquals(WANTED.length, Tips.ALL.size());
        Set<String> known = new HashSet<>(L.read(FILES, "pt.txt"));
        for (String[] l : L.ALL) {
            use(l[0]);
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < WANTED.length; i++) {
                Tips.Tip tip = Tips.ALL.get(i);
                assertTrue(tip.text, known.contains(tip.text));
                String said = L.t(tip.text), at = l[0] + ": " + said;
                assertTrue("twice " + at, seen.add(said));
                if (!l[0].equals("pt")) assertNotEquals("not translated", tip.text, said);
                for (boolean key : new boolean[] {false, true}) {
                    Shortcuts.Command c = Shortcuts.of(said, "Netflix = nf\nYouTube = yt\n", List.of(), key);
                    if (WANTED[i] == null) {
                        assertNull(at, c);
                        assertEquals(at, Tips.Need.KEY, tip.need);
                        continue;
                    }
                    assertNotNull(at, c);
                    String did = c.tool + " " + new TreeMap<>(c.input);
                    // A sum is written in the digits of the language.
                    if (l[0].equals("ar") && i == 2) assertEquals(at, 96, Integer.parseInt(c.input.get("resposta")));
                    else assertTrue(at + " -> " + did, WANTED[i].endsWith("}") ? did.equals(WANTED[i]) : did.startsWith(WANTED[i]) && did.length() > WANTED[i].length() + 1);
                    Tips.Need need = c.tool.equals(Quick.TOOL) && Quick.slow(c.input.get("tipo")) ? Tips.Need.WEATHER : needs(c.tool);
                    assertEquals(at, need, tip.need);
                }
            }
        }
    }

    /** One line has room for about 70 letters in the smaller place, and half of that in the wide scripts. */
    @Test public void everyExampleFitsInOneLine() {
        for (String[] l : L.ALL) {
            use(l[0]);
            for (Tips.Tip tip : Tips.ALL) {
                String line = L.t("Experimente: “%1$s”", L.t(tip.text));
                int wide = 0;
                for (char c : line.toCharArray()) wide += c >= 0x1100 && c < 0xD7B0 && (c < 0x1E00 || c > 0x2E7F) || c >= 0xFF00 ? 2 : 1;
                assertTrue(l[0] + " " + wide + ": " + line, wide <= 62);
            }
        }
    }

    @Test public void anotherOneEachTimeAndOnlyWhatWorks() {
        for (EnumSet<Tips.Need> has : List.of(EnumSet.of(Tips.Need.NOTHING), EnumSet.of(Tips.Need.NOTHING, Tips.Need.TIMER), EnumSet.complementOf(EnumSet.of(Tips.Need.KEY)),
                EnumSet.complementOf(EnumSet.of(Tips.Need.YOUTUBE)), EnumSet.allOf(Tips.Need.class))) {
            Set<Integer> seen = new HashSet<>();
            int last = -1;
            long work = Tips.ALL.stream().filter(t -> has.contains(t.need)).count();
            for (int i = 0; i < work; i++) {
                int next = Tips.after(last, has::contains);
                assertNotEquals(last, next);
                assertTrue(has.contains(Tips.ALL.get(next).need));
                seen.add(next);
                last = next;
            }
            assertEquals("all of them before one comes again", work, seen.size());
            assertTrue(work >= 5);
        }
        assertEquals(-1, Tips.after(3, need -> false));
        // A place kept by another version, with a longer list.
        assertTrue(Tips.after(500, need -> true) < Tips.ALL.size());
    }
}
