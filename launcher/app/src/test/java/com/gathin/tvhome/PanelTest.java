package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class PanelTest {
    private static Object[] row(String kind, long start) {
        return new Object[] {"Top " + kind, "", start, start + 1000, 0, "", 20, "Headline", "Detail", kind};
    }

    private static String order(List<GameDay.Turn> turns, String first) {
        StringBuilder out = new StringBuilder();
        for (GameDay.Turn t : Panel.arrange(turns, first)) out.append(t.kind.isEmpty() ? "-" : t.kind).append(' ');
        return out.toString().trim();
    }

    @Test public void linesFollowTheSettingsOrder() {
        List<GameDay.Turn> t = GameDay.fromRows(Arrays.asList(row("noticias", 1), row("agenda", 2), row("agora", 3), row("noticias", 4), row("", 5)));
        assertEquals("- agora agenda noticias noticias", order(t, ""));
        assertEquals("noticias noticias - agora agenda", order(t, "noticias"));
        assertEquals("- agora agenda noticias noticias", order(t, "chuva"));
    }

    @Test public void theTideAndTheNotesHaveTheirPlace() {
        List<GameDay.Turn> t = GameDay.fromRows(Arrays.asList(row("feriado", 1), row("bilhetes", 2), row("mare", 3), row("agora", 4)));
        assertEquals("agora mare bilhetes feriado", order(t, ""));
        assertEquals("mare agora bilhetes feriado", order(t, "mare"));
        assertFalse("starts off, as the other extras of the weather", Panel.Item.TIDE.starts);
        assertFalse("Maré baixa por volta das 15h10".length() > 32);
    }

    @Test public void aWrittenLineWaitsForItsNextReading() {
        List<GameDay.Turn> t = GameDay.fromRows(java.util.Collections.singletonList(row("agora", 1000)));
        assertEquals(1, GameDay.merge(t, null, 60_000).size());
        assertEquals(0, GameDay.merge(t, null, 200_000).size());
    }

    @Test public void longLinesAreWrittenSmaller() {
        assertFalse(Panel.isLong("28°  Parcialmente nublado"));
        assertTrue(Panel.isLong("Prefeitura do Rio aciona protocolo crítico de calor extremo"));
    }
}
