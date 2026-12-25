package br.tv.agente;

import static org.junit.Assert.*;

import org.json.JSONException;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

/** Notes, the quiz, the stories and the lucky channel. */
public class IdeasTest {
    private static final String APPS = "Netflix = nf\nYouTube = yt\n";

    private static String on(String said, String... notes) {
        Shortcuts.Command c = Shortcuts.of(said, APPS, Arrays.asList(notes));
        if (c == null) return "IA";
        return c.tool + (c.input.containsKey("acao") ? " " + c.input.get("acao") : "") + (c.input.containsKey("texto") ? ":" + c.input.get("texto") : "")
                + (c.input.containsKey("tema") ? ":" + c.input.get("tema") : "");
    }

    // --- Notes --------------------------------------------------------------------------------------------------

    @Test public void notesAreWrittenInThePersonsWords() {
        assertEquals("bilhetes anotar:comprar café", on("anota: comprar café"));
        assertEquals("bilhetes anotar:comprar café", on("Anota comprar café"));
        assertEquals("bilhetes anotar:comprar café", on("lembrete de comprar café, por favor"));
        assertEquals("bilhetes anotar:comprar café", on("me lembra de comprar café"));
        assertEquals("bilhetes anotar:Pagar a conta de luz", on("Lembrete: Pagar a conta de luz."));
        assertEquals("bilhetes anotar:o gás acabou", on("por favor, anota aí que o gás acabou"));
        assertEquals("bilhetes anotar:para a Ana ligar para o Zé", on("deixa um bilhete para a Ana ligar para o Zé"));
        assertEquals("bilhetes ler:", on("Quais são os bilhetes?"));
        assertEquals("bilhetes ler:", on("lê os meus bilhetes"));
        assertEquals("bilhetes ler:", on("o que eu anotei"));
        assertEquals("bilhetes apagar_todos:", on("apaga os bilhetes"));
        assertEquals("bilhetes apagar_todos:", on("apague todos os meus lembretes"));
        assertEquals("bilhetes tirar:cafe", on("tira o bilhete do café"));
        assertEquals("bilhetes tirar:2", on("apaga o bilhete dois"));
        assertEquals("bilhetes tirar:", on("apaga o bilhete"));
    }

    @Test public void otherSentencesAreLeftAlone() {
        for (String s : new String[] {"anota", "anota aí", "anota isso", "anota na agenda dentista amanhã", "anota dentista no calendário", "lembrete em 10 minutos",
                "lembrete para tirar o bolo daqui a vinte minutos", "anota qual é a capital da França", "anota o número da pizzaria?", "quem anota os gols do Sport",
                "o que é um bilhete único", "quanto custa um bilhete de metrô", "me lembra do café", "me lembra de comprar café amanhã"}) assertEquals(s, "IA", on(s));
        assertEquals("agenda", on("minha agenda de hoje"));
        assertEquals("timer avisar", on("me avisa em 12 minutos"));
        assertEquals("timer cancelar", on("apaga o timer"));
    }

    @Test public void doneOnlyMeansANoteWhenThereIsOne() {
        assertEquals("IA", on("já comprei café"));
        assertEquals("IA", on("já comprei pão", "comprar café"));
        assertEquals("bilhetes tirar:cafe", on("Já comprei café", "comprar café"));
        assertEquals("bilhetes tirar:a conta de luz", on("eu já paguei a conta de luz", "pagar conta de luz"));
        assertEquals("IA", on("já vi esse filme", "comprar café"));
    }

    @Test public void twoNotesThatMatchAreBothKept() {
        List<String> n = new ArrayList<>(Arrays.asList("comprar café", "café com a Ana às 9h", "comprar ovos"));
        String said = Notes.apply(n, Notes.REMOVE, "cafe");
        assertTrue(said, said.startsWith("Mais de um bilhete") && said.contains("1, comprar café; 2, café com a Ana"));
        assertEquals(3, n.size());
        assertEquals("Tirei o bilhete: comprar ovos.", Notes.apply(n, Notes.REMOVE, "ovo"));
        assertEquals("Tirei o bilhete: café com a Ana às 9h.", Notes.apply(n, Notes.REMOVE, "2"));
        assertEquals("Não há bilhete número 9.", Notes.apply(n, Notes.REMOVE, "9"));
        assertEquals("Não achei um bilhete sobre pao.", Notes.apply(n, Notes.REMOVE, "pao"));
        assertEquals("[comprar café]", n.toString());
        assertTrue("small words alone match nothing", Notes.matches(n, "o da").isEmpty());
    }

    @Test public void notesHaveTheirLimits() {
        List<String> n = new ArrayList<>();
        assertEquals("Nenhum bilhete anotado.", Notes.apply(n, Notes.READ, ""));
        assertNull(Notes.confirm(n));
        assertEquals("Anotado: comprar café.", Notes.apply(n, Notes.ADD, " comprar \n café "));
        assertEquals("Esse bilhete já está anotado.", Notes.apply(n, Notes.ADD, "Comprar cafe"));
        assertEquals("1 bilhete: comprar café.", Notes.apply(n, Notes.READ, ""));
        String long80 = String.join("", java.util.Collections.nCopies(80, "a"));
        assertTrue(Notes.apply(n, Notes.ADD, long80 + "a").contains("longo demais"));
        assertTrue(Notes.apply(n, Notes.ADD, long80).startsWith("Anotado"));
        for (int i = 0; i < 6; i++) Notes.apply(n, Notes.ADD, "nota " + i);
        assertTrue(Notes.apply(n, Notes.ADD, "mais uma").startsWith("Já há 8"));
        assertEquals(8, n.size());
        assertTrue(Notes.confirm(n).startsWith("Apagar os 8 bilhetes?"));
        assertTrue(Notes.yes("sim") && Notes.yes("pode apagar") && !Notes.yes("nao") && !Notes.yes("sim mas so o primeiro"));
        Notes.apply(n, Notes.CLEAR, "");
        assertTrue(n.isEmpty());
    }

    // --- The quiz -----------------------------------------------------------------------------------------------

    private static JSONObject game() throws JSONException {
        JSONArray all = new JSONArray();
        for (int i = 0; i < 5; i++) all.put(new JSONObject().put("pergunta", "Pergunta " + i + "?").put("opcoes", new JSONArray(Arrays.asList("A" + i, "B", "C", "D")))
                .put("certa", i % 4).put("explicacao", "Porque sim."));
        return new JSONObject().put("perguntas", all);
    }

    private static void refused(String why, JSONObject game) {
        try {
            Quiz.parse(game.toString());
        } catch (JSONException e) {
            return;
        }
        fail(why);
    }

    private static JSONObject first(JSONObject game) throws JSONException { return game.getJSONArray("perguntas").getJSONObject(0); }

    @Test public void onlyAWholeGameIsAccepted() throws Exception {
        assertEquals(5, Quiz.parse(game().toString()).size());
        assertEquals(5, Quiz.parse("```json\n" + game() + "\n```").size());
        JSONObject g = game();
        g.getJSONArray("perguntas").remove(4);
        refused("four questions", g);
        for (Object bad : new Object[] {4, -1, "0", 1.5, JSONObject.NULL}) {
            g = game();
            first(g).put("certa", bad);
            refused("answer " + bad, g);
        }
        g = game();
        first(g).getJSONArray("opcoes").put(1, "c");
        refused("the same option twice", g);
        g = game();
        first(g).getJSONArray("opcoes").put(1, " ");
        refused("an empty option", g);
        g = game();
        first(g).getJSONArray("opcoes").put("E");
        refused("five options", g);
        g = game();
        first(g).put("explicacao", "");
        refused("no explanation", g);
        g = game();
        first(g).put("pergunta", "Pergunta 1?");
        refused("the same question twice", g);
        for (String s : new String[] {"", "Claro! Aqui vai:", "[]", "{}"}) {
            try {
                Quiz.parse(s);
                fail(s);
            } catch (JSONException expected) { }
        }
    }

    @Test public void shufflingKeepsTheRightAnswer() throws Exception {
        Random random = new Random(7);
        HashSet<Integer> places = new HashSet<>();
        Quiz.Question q = Quiz.parse(game().toString()).get(2);
        for (int i = 0; i < 200; i++) {
            Quiz.Question s = q.shuffled(random);
            assertEquals("C", s.options.get(s.right));
            assertEquals(new HashSet<>(q.options), new HashSet<>(s.options));
            places.add(s.right);
        }
        assertEquals(4, places.size());
    }

    @Test public void aBadGameIsAskedForOnlyOnceMore() throws Exception {
        int[] calls = {0};
        assertEquals(5, Quiz.fetch(() -> calls[0]++ == 0 ? "{}" : game().toString()).size());
        assertEquals(2, calls[0]);
        calls[0] = 0;
        try {
            Quiz.fetch(() -> { calls[0]++; return "{}"; });
            fail();
        } catch (JSONException expected) { }
        assertEquals(2, calls[0]);
        calls[0] = 0;
        try {
            Quiz.fetch(() -> { calls[0]++; throw new Gemini.Trouble("A cota grátis de hoje acabou."); });
            fail();
        } catch (Gemini.Trouble expected) { }
        assertEquals("no quota: not asked again", 1, calls[0]);
    }

    @Test public void teamsTakeTurns() {
        StringBuilder out = new StringBuilder();
        for (int round = 0; round < 2; round++) for (int i = 0; i < 5; i++) out.append(Quiz.team(round, i));
        assertEquals("0101010101", out.toString());
    }

    @Test public void gamesAndStoriesHaveTheirPhrases() {
        assertEquals("desafio:conhecimentos gerais", on("Vamos jogar"));
        assertEquals("desafio:futebol", on("desafio sobre futebol"));
        assertEquals("desafio:cinema", on("quiz de cinema"));
        assertEquals("desafio:História do Brasil", on("quero jogar um quiz sobre História do Brasil"));
        assertEquals("desafio:conhecimentos gerais", on("desafio da sala"));
        assertEquals("historia:uma jangada", on("conta uma história sobre uma jangada"));
        assertEquals("historia:dragões", on("me conta uma historinha de dragões!"));
        assertEquals("historia:qualquer assunto", on("conta uma história para dormir"));
        assertEquals("historia:uma jangada", on("conta uma história curta sobre uma jangada"));
        assertEquals("historia:um gato", on("me conta outra história bem engraçada para crianças sobre um gato"));
        assertEquals("historia:qualquer assunto", on("conta outra história"));
        assertFalse(on("conta a história do Brasil").startsWith("historia:"));
        assertFalse(on("me conta a história da segunda guerra").startsWith("historia:"));
        assertEquals("desafio:cinema", on("faz um quiz de cinema"));
        for (String s : new String[] {"conta a história do Brasil", "qual a história do frevo", "vamos jogar bola amanhã", "que horas é o jogo", "qual o maior desafio do Brasil",
                "vamos", "o que é um quiz"}) assertFalse(s + " " + on(s), on(s).startsWith("desafio") || on(s).startsWith("historia:"));
    }

    // --- Stories ------------------------------------------------------------------------------------------------

    @Test public void aStoryIsCutAtItsSentences() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 60; i++) text.append("A jangada número ").append(i).append(" saiu devagar, com o vento leve da noite. ");
        text.append("Fim");
        List<String> p = Story.pieces(text.toString(), Story.PIECE);
        assertEquals(text.toString(), String.join("", p));
        for (int i = 0; i < p.size(); i++) {
            assertTrue(p.get(i).length() <= Story.PIECE);
            if (i < p.size() - 1) assertTrue(p.get(i), p.get(i).endsWith(". "));
        }
    }

    @Test public void evenWithoutPunctuationNothingIsLostOrTooLong() {
        String spaces = String.join(" ", java.util.Collections.nCopies(200, "vento")), solid = String.join("", java.util.Collections.nCopies(1000, "a"));
        for (String s : new String[] {spaces, solid, "", "curto", spaces.replace("vento vento vento", "vento, vento vento"), "a.b.c " + solid}) {
            List<String> p = Story.pieces(s, 100);
            assertEquals(s, String.join("", p));
            for (String one : p) assertTrue(one.length() <= 100 && !one.isEmpty());
        }
        assertTrue(Story.pieces(spaces, 100).get(0).endsWith(" "));
    }

    @Test public void onlyAWholeStoryIsAccepted() throws Exception {
        String words = String.join(" ", java.util.Collections.nCopies(300, "mar"));
        Story s = Story.parse(new JSONObject().put("titulo", " A  jangada ").put("historia", words + "\n\nfim").toString());
        assertEquals("A jangada", s.title);
        assertTrue(s.text.endsWith("mar fim"));
        for (JSONObject bad : new JSONObject[] {new JSONObject(), new JSONObject().put("titulo", "x").put("historia", "curta demais"), new JSONObject().put("titulo", "").put("historia", words)}) {
            try {
                Story.parse(bad.toString());
                fail(bad.toString());
            } catch (JSONException expected) { }
        }
        assertArrayEquals(new int[] {3, 12}, StoryActivity.place("h3-12@0+"));
        assertNull(StoryActivity.place("r7@31"));
    }

    // --- One request to Gemini, against made-up models --------------------------------------------------------------

    @Test public void aGameTakesOneRequestWithoutTools() throws Exception {
        SelfTest t = new SelfTest();
        assertEquals("{}", t.write(m -> SelfTest.says("{}")));
        assertEquals("[gemini-3.5-flash-lite]", t.paths.toString());
        JSONObject sent = new JSONObject(t.requests.get(0));
        assertFalse(sent.has("tools"));
        assertEquals("application/json", sent.getJSONObject("generationConfig").getString("responseMimeType"));
        assertEquals("HIGH", sent.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getString("thinkingLevel"));
        t = new SelfTest();
        assertEquals("{}", t.write(m -> m.equals("gemini-3.5-flash-lite") ? "429{}" : SelfTest.says("{}")));
        assertEquals("the next model takes over", 2, t.paths.size());
        try {
            new SelfTest().write(m -> "429{\"q\":\"PerDay\"}");
            fail();
        } catch (Gemini.Trouble e) {
            assertTrue(e.getMessage().contains("cota grátis de hoje acabou"));
        }
        try {
            new SelfTest().write(m -> "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}");
            fail();
        } catch (Gemini.Trouble e) {
            assertTrue(e.getMessage().contains("outro tema"));
        }
    }

    // --- The lucky channel ----------------------------------------------------------------------------------------

    @Test public void aChannelSuitsTheHourAndDoesNotRepeat() {
        Random random = new Random(3);
        List<Integer> recent = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            Luck.Channel c = Luck.pick(20, recent, random);
            assertFalse(c.name, names.subList(Math.max(0, names.size() - 10), names.size()).contains(c.name));
            boolean evening = false;
            for (String[] t : Luck.THEMES[2]) evening |= t[0].equals(c.name) && t[1].equals(c.search);
            assertTrue(evening);
            names.add(c.name);
            assertTrue(recent.size() <= 10);
        }
        assertEquals(15, new HashSet<>(names).size());
        assertEquals("[0, 1, 1, 2, 2, 3, 3, 3]", Arrays.asList(Luck.part(5), Luck.part(12), Luck.part(17), Luck.part(18), Luck.part(22), Luck.part(23), Luck.part(0), Luck.part(4)).toString());
    }

    @Test public void thereAreEnoughThemesAndEachIsItsOwn() {
        HashSet<String> names = new HashSet<>();
        int all = 0;
        for (String[][] part : Luck.THEMES) for (String[] t : part) {
            all++;
            names.add(t[0]);
        }
        assertTrue(all >= 40);
        assertEquals(all, names.size());
        assertEquals("[3, 17]", Luck.recent("3,x,17,,").toString());
        assertEquals("canal_da_sorte", on("Canal da sorte"));
        assertEquals("canal_da_sorte", on("me surpreende"));
        assertEquals("canal_da_sorte", on("abre o canal da sorte"));
        assertEquals("abrir_app", on("abre a Netflix"));
        assertEquals("IA", on("me surpreende com uma receita"));
    }

    // --- Found by trying to break it -------------------------------------------------------------------------------

    @Test public void talkingAboutItDoesNotEraseTheNote() {
        assertEquals("IA", on("já vou comprar o café", "comprar café"));
        assertEquals("IA", on("já acabou o café", "comprar café"));
        assertEquals("IA", on("Já começou o jogo do Sport?", "ver o jogo do Sport"));
        assertEquals("IA", on("já estou no mercado", "ir ao mercado"));
        assertEquals("IA", on("já sei o jogo do Sport", "ver o jogo do Sport"));
        assertEquals("IA", on("Já comprei café?", "comprar café"));
        assertEquals("bilhetes tirar:o jogo do sport", on("já vi o jogo do Sport", "ver o jogo do Sport"));
        assertEquals("bilhetes tirar:a tarefa", on("já fiz a tarefa", "fazer a tarefa"));
    }

    @Test public void yesMayBePolite() {
        assertTrue(Notes.yes(Shortcuts.plain("Sim, por favor")));
        assertFalse(Notes.yes(Shortcuts.plain("não, por favor")));
    }

    @Test public void nextWeekStartsOnMonday() {
        for (String s : new String[] {"minha agenda da próxima semana", "o que eu tenho na próxima semana", "minha agenda da semana que vem", "tenho algo semana que vem"})
            assertEquals(s, "proxima", Agenda.asked(s));
        java.time.LocalDate thursday = java.time.LocalDate.of(2026, 12, 24);
        assertEquals(java.time.LocalDate.of(2026, 12, 28), Agenda.nextMonday(thursday));
        assertEquals(java.time.LocalDate.of(2027, 1, 4), Agenda.nextMonday(java.time.LocalDate.of(2026, 12, 28)));
        assertEquals("Na próxima semana não há nada na sua agenda.", Agenda.say("proxima", new ArrayList<>(), thursday));
    }

    @Test public void aLongAnswerFitsTheVoice() {
        StringBuilder all = new StringBuilder();
        for (int i = 0; i < 100; i++) all.append("Era uma vez um texto comprido que alguém pediu por inteiro. ");
        for (String p : Speed.pieces(all.toString())) assertTrue(p.length() <= 4000);
        assertEquals(all.toString(), String.join("", Speed.pieces(all.toString())));
    }

    @Test public void anAlarmForATimeOfDayIsNotACountdown() {
        assertEquals("IA", on("coloca um alarme para duas horas"));
        assertEquals("IA", on("alarme para 7 horas"));
        assertEquals("timer avisar", on("alarme de duas horas"));
        assertEquals("timer avisar", on("alarme para daqui a duas horas"));
        assertEquals("timer avisar", on("alarme para 20 minutos"));
        assertEquals("timer avisar", on("timer para duas horas"));
    }
}
