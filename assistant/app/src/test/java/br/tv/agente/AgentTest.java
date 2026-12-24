package br.tv.agente;

import static org.junit.Assert.*;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class AgentTest {
    private static void slow(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); }
    }

    @Test public void fallsBackRunsAToolAndAnswers() throws Exception {
        SelfTest t = new SelfTest();
        assertEquals("Vai fazer sol.", t.run());
        assertEquals("[previsao_do_tempo:null]", t.calls.toString());
        assertEquals("[gemini-3.5-flash-lite, gemini-3.1-flash-lite, gemini-3.1-flash-lite]", t.paths.toString());
        assertEquals("Gemini 3.1 Flash-Lite", t.answeredBy);
        JSONObject last = new JSONObject(t.requests.get(2));
        JSONArray contents = last.getJSONArray("contents");
        assertEquals(3, contents.length());
        assertEquals("the signed call goes back unchanged", new JSONObject(SelfTest.CALL).toString(), contents.get(1).toString());
        JSONObject result = contents.getJSONObject(2).getJSONArray("parts").getJSONObject(0).getJSONObject("functionResponse");
        assertEquals("f1", result.getString("id"));
        assertEquals("ok", result.getJSONObject("response").getString("output"));
        assertEquals(9, last.getJSONArray("tools").getJSONObject(0).getJSONArray("functionDeclarations").length());
        assertEquals("MINIMAL", last.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getString("thinkingLevel"));
    }

    @Test public void aSlowModelIsOvertaken() throws Exception {
        SelfTest t = new SelfTest();
        long start = System.nanoTime();
        assertEquals("Camberra.", t.run(Gemini.AUTO, "capital da Austrália", m -> {
            if (m.equals("gemini-3.5-flash-lite")) slow(4000);
            return SelfTest.says("Camberra.");
        }));
        assertEquals("Gemini 3.1 Flash-Lite", t.answeredBy);
        assertTrue((System.nanoTime() - start) / 1_000_000 < 3000);
    }

    @Test public void onlyTheWinnerActs() throws Exception {
        SelfTest t = new SelfTest();
        assertEquals("Pronto.", t.run(Gemini.AUTO, "deixa mais alto", m -> {
            if (m.equals("gemini-3.5-flash-lite")) slow(700);
            else slow(1500);
            return SelfTest.reply("{\"role\":\"model\",\"parts\":[{\"functionCall\":{\"name\":\"volume\",\"args\":{\"acao\":\"aumentar\"}}}]}");
        }));
        assertEquals("[volume:aumentar]", t.calls.toString());
        assertEquals("Gemini 3.5 Flash-Lite", t.answeredBy);
    }

    @Test public void theQuestionPicksHowMuchToThink() throws Exception {
        for (String s : new String[] {"Explica como funciona um buraco negro", "Compare iPhone e Android", "quanto é 17 vezes 23",
                "me sugere um filme de suspense", "por que o céu é azul"}) assertTrue(s, Gemini.hard(s));
        for (String s : new String[] {"capital da Austrália", "vai chover amanhã", "que horas são", "abre o YouTube e toca Alceu",
                "quem foi Santos Dumont"}) assertFalse(s, Gemini.hard(s));
        SelfTest t = new SelfTest();
        t.run(Gemini.AUTO, "explica a relatividade", m -> SelfTest.says("Ok."));
        assertEquals("[gemini-3.5-flash-lite]", t.paths.toString());
        assertTrue(t.requests.get(0).contains("\"thinkingLevel\":\"HIGH\""));
        t.run(Gemini.AUTO, "que dia é hoje", m -> SelfTest.says("Ok."));
        assertTrue(t.requests.get(1).contains("\"thinkingLevel\":\"MINIMAL\""));
    }

    @Test public void aChosenModelIsTheOnlyOneAsked() throws Exception {
        SelfTest t = new SelfTest();
        assertTrue(t.run("gemini-3.8-flash", "oi", m -> "429{\"q\":\"PerDay\"}").contains("cota grátis de hoje acabou"));
        assertEquals("[gemini-3.8-flash]", t.paths.toString());
    }

    @Test public void problemsComeBackAsSentences() throws Exception {
        SelfTest t = new SelfTest();
        assertTrue(t.run(Gemini.AUTO, "oi", m -> "400{\"reason\":\"API_KEY_INVALID\"}").contains("não foi aceita"));
        assertEquals("a refused key is not tried on every model", 1, t.paths.size());
        t = new SelfTest();
        assertTrue(t.run(Gemini.AUTO, "oi", m -> "429{\"q\":\"PerDay\"}").contains("cota grátis de hoje acabou"));
        assertEquals(4, t.paths.size());
        assertTrue(new SelfTest().run(Gemini.AUTO, "oi", m -> "{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}").contains("Não consegui terminar"));
    }

    private static String direct(String said) {
        Shortcuts.Command c = Shortcuts.of(said, "YouTube = yt\nYouTube Music = ytm\nPrime Video = pv\nHBO Max = hbo\n"
                + "Google Play Store = play\nGoogle Play Filmes = films\nDisney+ = dis\nNetflix = nf\n");
        return c == null ? "IA" : c.tool + ":" + c.input.values().iterator().next();
    }

    @Test public void plainCommandsRunOnTheTv() {
        assertEquals("volume:aumentar", direct("Aumenta o volume"));
        assertEquals("volume:aumentar", direct("por favor, aumente o som da TV"));
        assertEquals("volume:diminuir", direct("abaixa o volume por favor"));
        assertEquals("volume:mudo", direct("tira o som"));
        assertEquals("volume:tirar_do_mudo", direct("tira do mudo"));
        assertEquals("reproducao:pausar", direct("Pausa"));
        assertEquals("reproducao:pausar", direct("para o vídeo"));
        assertEquals("reproducao:tocar", direct("continua o filme"));
        assertEquals("reproducao:proximo", direct("próxima música"));
        assertEquals("abrir_app:yt", direct("Abre o YouTube"));
        assertEquals("abrir_app:ytm", direct("abrir YouTube Music"));
        assertEquals("abrir_app:pv", direct("abra o aplicativo Prime Video"));
        assertEquals("abrir_app:pv", direct("abre o primevideo"));
        assertEquals("abrir_app:hbo", direct("abre a HBO"));
        assertEquals("abrir_app:dis", direct("abre o Disney"));
        assertEquals("abrir_app:nf", direct("entra na Netflix"));
        assertEquals("abrir_configuracoes:tv", direct("abre as configurações"));
        assertEquals("buscar_no_youtube:receita de pão", direct("Procura receita de pão no YouTube"));
    }

    @Test public void anythingElseGoesToTheAi() {
        for (String s : new String[] {"Abre o YouTube e procura receita de bolo", "não abre a Netflix", "abre o google play",
                "abre o Globoplay", "aumenta o volume para 20", "como aumenta o volume", "qual o próximo jogo do Sport",
                "para que serve o sal", "para", "qual a música mais ouvida", "abre a janela", "", "vai chover amanhã"}) {
            assertEquals(s, "IA", direct(s));
        }
    }

    private static String timer(String said) {
        Shortcuts.Command c = Shortcuts.of(said, "Netflix = nf\n");
        return c == null ? "IA" : c.tool.equals("timer") ? c.input.get("acao") + " " + c.input.get("minutos") : c.tool;
    }

    @Test public void timersAreUnderstoodWithoutTheAi() {
        assertEquals("avisar 12", timer("Me avisa em 12 minutos"));
        assertEquals("avisar 12", timer("me avise daqui a doze minutos, por favor"));
        assertEquals("avisar 30", timer("me avisa em meia hora"));
        assertEquals("avisar 10", timer("timer de 10 minutos"));
        assertEquals("avisar 25", timer("coloca um timer de vinte e cinco minutos"));
        assertEquals("avisar 5", timer("daqui a 5 minutos me avisa"));
        assertEquals("desligar 30", timer("Desliga a TV em 30 minutos"));
        assertEquals("desligar 60", timer("desligue a televisão daqui a uma hora"));
        assertEquals("desligar 90", timer("desliga em 1 hora e meia"));
        assertEquals("desligar 45", timer("coloca a TV para desligar em 45 minutos"));
        assertEquals("desligar 200", timer("desliga a TV em 200 minutos"));
        assertEquals("consultar 0", timer("Quanto falta?"));
        assertEquals("consultar 0", timer("quanto tempo falta para a TV desligar"));
        assertEquals("cancelar 0", timer("cancela o timer"));
        assertEquals("cancelar 0", timer("não desliga mais a TV"));
        for (String s : new String[] {"quanto falta para o Natal", "me avisa quando começar o jogo", "me lembra em 10 minutos de tirar o bolo",
                "desliga a TV", "timer", "me avisa em dez", "o que é um timer", "me avisa em cinco e vinte minutos"}) assertEquals(s, "IA", timer(s));
        assertEquals("volume", timer("desliga o som"));
    }

    @Test public void timesAreReadInDigitsAndWords() {
        String[] units = {"", "um", "dois", "três", "quatro", "cinco", "seis", "sete", "oito", "nove", "dez", "onze", "doze", "treze", "quatorze",
                "quinze", "dezesseis", "dezessete", "dezoito", "dezenove"}, tens = {"", "", "vinte", "trinta", "quarenta", "cinquenta", "sessenta",
                "setenta", "oitenta", "noventa"};
        for (int n = 1; n <= 180; n++) {
            int r = n % 100;
            String low = r < 20 ? units[r] : tens[r / 10] + (r % 10 == 0 ? "" : " e " + units[r % 10]);
            String words = n == 100 ? "cem" : n > 100 ? "cento e " + low : low;
            assertEquals(words, n, Countdown.minutes(Shortcuts.plain(words) + " minutos"));
            assertEquals(n, Countdown.minutes(n + " minutos"));
        }
        assertEquals(60, Countdown.minutes("uma hora"));
        assertEquals(90, Countdown.minutes("1h30"));
        assertEquals(130, Countdown.minutes("duas horas e dez minutos"));
        assertEquals(150, Countdown.minutes("2 horas e meia"));
        assertEquals(15, Countdown.minutes("15min"));
        for (String s : new String[] {"", "cinco", "vinte e trinta minutos", "cem e dois minutos", "hoje", "uns minutos"}) assertEquals(s, -1, Countdown.minutes(s));
    }

    @Test public void theTimersAnswerSaysWhatHappened() {
        assertEquals("Certo, aviso em 12 minutos.", Countdown.say("avisar", 12, "ok", 720_000, 0));
        assertEquals("Certo, a TV desliga em 30 minutos.", Countdown.say("desligar", 30, "ok", 0, 1_800_000));
        assertEquals("Certo, aviso em 1 minuto.", Countdown.say("avisar", 1, "ok", 60_000, 0));
        assertEquals("Certo, aviso em 1 hora e 30 minutos.", Countdown.say("avisar", 90, "ok", 1, 0));
        assertEquals("Nenhum timer ligado.", Countdown.say("consultar", 0, "ok", 0, 0));
        assertEquals("Nenhum timer ligado.", Countdown.say("cancelar", 0, "ok", 0, 0));
        assertEquals("Timer cancelado.", Countdown.say("cancelar", 0, "ok", 5000, 0));
        assertEquals("Faltam 11 minutos para o aviso. Falta 1 hora para a TV desligar.", Countdown.say("consultar", 0, "ok", 601_000, 3_600_000));
        assertEquals("Falta menos de 1 minuto para o aviso.", Countdown.say("consultar", 0, "ok", 9000, 0));
        assertEquals("Posso marcar de 1 a 180 minutos.", Countdown.say("avisar", 200, "ok", 0, 0));
        for (String state : new String[] {"off", "disabled", "refused", "null"}) {
            assertFalse(state, Countdown.say("avisar", 12, state, 0, 0).startsWith("Certo"));
        }
        assertEquals("Para usar o timer, ligue os botões do controle nas configurações.", Countdown.say("desligar", 30, "off", 0, 0));
    }

    @Test public void feedsBecomePlainLines() {
        String feed = "<rss><title>Busca</title><item><title>Sport 4 x 0 Piripiri &amp;amp; mais - ge</title><pubDate>Wed, 23 Dec 2026 20:00:00 GMT"
                + "</pubDate><description>&lt;a href=&quot;http://x&quot;&gt;Gol &amp;#233; bom&lt;/a&gt; US$ 5 $1</description></item>"
                + "<item><title><![CDATA[Outro]]></title></item><item><title>cortado";
        assertEquals("- Sport 4 x 0 Piripiri & mais - ge (Wed, 23 Dec 2026): Gol é bom US$ 5 $1\n- Outro (): \n", Search.items(feed, true, true));
        assertEquals("- Sport 4 x 0 Piripiri & mais - ge\n- Outro\n", Search.items(feed, false, false));
    }

    @Test public void aSearchFeedsTheAnswer() throws Exception {
        SelfTest t = new SelfTest();
        assertEquals("É o Lula.", t.run(Gemini.AUTO, "quem é o presidente", m -> t.requests.size() < 2
                ? SelfTest.reply("{\"role\":\"model\",\"parts\":[{\"text\":\"Vou ver.\"},{\"functionCall\":{\"name\":\"pesquisar_na_internet\","
                + "\"args\":{\"busca\":\"presidente\",\"periodo\":\"hoje\"}}}]}") : SelfTest.says("É o Lula.")));
        assertEquals("Gemini 3.5 Flash-Lite, com pesquisa na internet", t.answeredBy);
        assertEquals(1, t.calls.size());
    }

    @Test public void aFreshQuestionIsSearchedBeforeTheModelIsAsked() throws Exception {
        SelfTest t = new SelfTest();
        assertEquals("Venceu.", t.run(Gemini.AUTO, "qual foi o melhor filme do Oscar esse ano", m -> SelfTest.says("Venceu.")));
        assertEquals("[pesquisar_na_internet:null]", t.calls.toString());
        assertEquals("one request is enough", 1, t.paths.size());
        assertTrue(t.requests.get(0).contains("Resultados de uma pesquisa"));
        assertTrue("reading results needs no deep thinking", t.requests.get(0).contains("\"thinkingLevel\":\"MINIMAL\""));
        for (String s : new String[] {"quais as principais notícias do Recife hoje", "quanto está o dólar", "quanto foi o último jogo do Sport",
                "pesquisa sobre carros elétricos"}) assertTrue(s, Search.fresh(s));
        for (String s : new String[] {"vai chover hoje", "que dia é hoje", "capital da Austrália", "por que o céu é azul",
                "deixa mais alto"}) assertFalse(s, Search.fresh(s));
        assertEquals("quem ganhou o Oscar 2026", Search.words("quem ganhou o Oscar desse ano", 2026));
        assertEquals("campeão brasileiro 2025", Search.words("campeão brasileiro do ano passado", 2026));
        assertEquals("hoje", Search.period("notícias de hoje"));
        assertEquals("qualquer", Search.period("quanto está o dólar hoje"));
    }

    @Test public void theFirstPieceOfAnAnswerIsShort() {
        assertEquals("[Hoje no Recife, , o ministro veio. Fim.]", Speed.pieces("Hoje no Recife, o ministro veio. Fim.").toString());
        assertEquals("[O dólar fechou a R$ 5,64.]", Speed.pieces("O dólar fechou a R$ 5,64.").toString());
        assertEquals(1, Speed.pieces("Pronto.").size());
        assertEquals(31, Beats.offset("r7@31"));
        assertEquals(0, Beats.offset("r7@0+"));
        assertEquals(0, Beats.offset("exemplo"));
    }

    @Test public void theAgendaIsAskedForInPlainWords() {
        for (String s : new String[] {"minha agenda", "qual é a minha agenda de hoje", "o que eu tenho hoje", "o que tenho marcado pra hoje", "agenda de hoje",
                "quais são meus compromissos", "tenho algum compromisso hoje"}) assertEquals(s, "hoje", Agenda.asked(s));
        for (String s : new String[] {"o que eu tenho amanhã", "minha agenda de amanhã", "tenho reunião amanhã"}) assertEquals(s, "amanha", Agenda.asked(s));
        for (String s : new String[] {"minha agenda da semana", "meus próximos compromissos", "o que eu tenho essa semana"}) assertEquals(s, "semana", Agenda.asked(s));
        for (String s : new String[] {"marca dentista na minha agenda amanhã", "agenda do presidente", "o que é uma agenda", "vai chover hoje",
                "o que eu tenho que saber sobre gripe", "abre o YouTube", "tenho febre hoje o que faço"}) assertNull(s, Agenda.asked(s));
        assertEquals("agenda:hoje", direct("minha agenda"));
    }

    @Test public void theAgendaIsReadAloud() {
        java.time.LocalDate d = java.time.LocalDate.of(2026, 12, 23);
        java.util.List<Agenda.Event> e = new java.util.ArrayList<>();
        assertEquals("Hoje não há nada na sua agenda.", Agenda.say("hoje", e, d));
        e.add(new Agenda.Event("Dentista", d.atTime(14, 30), d.atTime(15, 0), d, d, false));
        assertEquals("Hoje você tem 1 compromisso: Dentista, às 14h30.", Agenda.say("hoje", e, d));
        java.time.LocalDate n = d.plusDays(2);
        e.add(new Agenda.Event("Natal", n.atStartOfDay(), n.atStartOfDay(), n, n, true));
        assertEquals("Nos próximos 7 dias você tem 2 compromissos: hoje, Dentista, às 14h30; sexta-feira, Natal, o dia todo.", Agenda.say("semana", e, d));
        assertEquals("à 1h", Agenda.time(d.atTime(1, 0)));
        assertEquals("normal +2 −3", Voices.toneLabel(1) + " " + Voices.toneLabel(1.2f) + " " + Voices.toneLabel(.7f));
    }

    @Test public void homeLinesAreShort() {
        java.util.List<String[]> n = Painel.headlines("<title>Feed</title><item><title>Chuva - e sol - no Rio - G1</title></item>"
                + "<item><title>Dois &amp; dois</title></item><item><title>Três - X</title></item>", 2);
        assertEquals(2, n.size());
        assertEquals("Chuva - e sol - no Rio|G1", String.join("|", n.get(0)));
        assertEquals("Dois & dois|", String.join("|", n.get(1)));
        assertEquals("Dólar a R$ 5,65|−0,3% no dia · Euro a R$ 6,03", String.join("|", Painel.money("BRL", 5.6453, -.2526, 6.0267)));
        assertEquals("Natal em 2 dias|sexta-feira, 25 de dezembro", String.join("|", Painel.holiday(java.time.LocalDate.of(2026, 12, 23))));
        assertEquals("Ano-Novo em 6 dias", Painel.holiday(java.time.LocalDate.of(2026, 12, 26))[0]);
        assertEquals("Hoje: Carnaval", Painel.holiday(java.time.LocalDate.of(2027, 2, 9))[0]);
        assertEquals("Sexta-feira Santa é amanhã", Painel.holiday(java.time.LocalDate.of(2027, 3, 25))[0]);
        assertEquals(java.time.LocalDate.of(2027, 3, 28), Painel.easter(2027));
        assertEquals(java.time.LocalDate.of(2025, 4, 20), Painel.easter(2025));
    }

    @Test public void speechSpeedMovesInTenthsAndStaysInside() {
        float v = 1;
        for (int i = 0; i < 3; i++) v = Speed.step(v, true);
        assertEquals("1,3×", Speed.label(v));
        for (int i = 0; i < 30; i++) v = Speed.step(v, true);
        assertEquals("2,0×", Speed.label(v));
        for (int i = 0; i < 30; i++) v = Speed.step(v, false);
        assertEquals("0,5×", Speed.label(v));
    }

    @Test public void onlyGoogleKeysAreKept() {
        assertTrue(Company.GOOGLE.looksRight("AIzaSyA0000000000000000000000000000000"));
        assertTrue(Company.GOOGLE.looksRight("AQ.Ab0000000000000000000000000000000"));
        assertFalse(Company.GOOGLE.looksRight("sk-ant-api03-abc_DEF00000000000000"));
        assertFalse(Company.GOOGLE.looksRight("minha senha"));
    }

    @Test public void anAppWithTwoIconsIsListedOnce() {
        assertEquals("Netflix = com.netflix.ninja\nDuas linhas = z.app\n", TvTools.lines(java.util.Arrays.asList(
                new String[] {"z.app", "Duas\nlinhas"}, new String[] {"com.netflix.ninja", "Netflix"},
                new String[] {"br.tv.agente", "Agente"}, new String[] {"com.netflix.ninja", "Netflix"}), "br.tv.agente"));
        assertEquals("", TvTools.lines(new java.util.ArrayList<>(), "br.tv.agente"));
    }
}
