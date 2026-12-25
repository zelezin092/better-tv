package br.tv.agente;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/** Questions given up halfway, and what a timer said when the trip after it fails. The Gemini here is a socket on this PC. */
public class GiveUpTest {
    private static final String MODEL = Gemini.MODELS[0].id;
    private final AtomicInteger asked = new AtomicInteger();
    private final List<String> ran = Collections.synchronizedList(new ArrayList<>());
    private final CountDownLatch arrived = new CountDownLatch(1);
    private ServerSocket server;

    /** The answer to the nth request, status first; null to never answer. */
    private interface Script { String answer(int n); }

    @Before public void fresh() { Gemini.forgetRests(); }

    @After public void close() throws Exception { if (server != null) server.close(); }

    private Gemini gemini(String choice, Script script) throws Exception {
        server = new ServerSocket(0, 20, InetAddress.getLoopbackAddress());
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Socket s = server.accept();
                    new Thread(() -> serve(s, script)).start();
                } catch (Exception closed) {
                    return;
                }
            }
        });
        t.setDaemon(true);
        t.start();
        return new Gemini("chave", "http://127.0.0.1:" + server.getLocalPort(), "", choice, (name, in) -> {
            ran.add(name);
            return "Certo, aviso em 10 minutos.";
        });
    }

    private void serve(Socket s, Script script) {
        try {
            InputStream in = s.getInputStream();
            StringBuilder head = new StringBuilder();
            while (head.indexOf("\r\n\r\n") < 0) head.append((char) in.read());
            int length = Integer.parseInt(head.toString().replaceAll("(?is).*content-length: *(\\d+).*", "$1"));
            for (int i = 0; i < length; i++) in.read();
            String a = script.answer(asked.incrementAndGet());
            arrived.countDown();
            if (a == null) return;   // left open, as a slow Gemini
            byte[] body = a.substring(4).getBytes(StandardCharsets.UTF_8);
            s.getOutputStream().write(("HTTP/1.1 " + a.substring(0, 3) + " x\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes());
            s.getOutputStream().write(body);
            s.close();
        } catch (Exception gone) {
            // The client hung up.
        }
    }

    private static String reply(String part) { return "200 {\"candidates\":[{\"finishReason\":\"STOP\",\"content\":{\"role\":\"model\",\"parts\":[" + part + "]}}]}"; }

    private static String use(String tool) { return reply("{\"functionCall\":{\"name\":\"" + tool + "\",\"args\":{}}}"); }

    @Test(timeout = 20_000) public void aTimerThatWasSetIsToldEvenWhenTheNextTripFails() throws Exception {
        assertEquals("Certo, aviso em 10 minutos.", gemini(MODEL, n -> n == 1 ? use(Countdown.TOOL) : "503 {}").ask("agora", "timer para o bolo"));
        assertEquals(1, ran.size());
    }

    /** The scene was kept, or the launcher refused: that is what is told, and not that something failed. */
    @Test(timeout = 60_000) public void theLookIsToldWhenTheNextTripFailsOrSaysNothing() throws Exception {
        for (String told : new String[] {"Proteção de tela: Neve.", "Atualize a tela inicial primeiro: esta versão ainda não faz isso."}) {
            for (String next : new String[] {"503 {}", reply("{\"text\":\"\"}"), "200 {\"candidates\":[]}"}) {
                Gemini.forgetRests();
                asked.set(0);
                gemini(MODEL, n -> n == 1 ? use(Look.TOOL) : next);
                assertEquals(told, new Gemini("chave", "http://127.0.0.1:" + server.getLocalPort(), "", MODEL, (name, in) -> told).ask("agora", "quero neve quando a TV descansar"));
                server.close();
            }
        }
    }

    @Test(timeout = 20_000) public void aNoteIsToldWhenTheModelThenSaysNothing() throws Exception {
        assertEquals("Certo, aviso em 10 minutos.", gemini(MODEL, n -> n == 1 ? use(Notes.TOOL) : reply("{\"text\":\"\"}")).ask("agora", "guarda isso"));
    }

    private static String keep(String text) { return "{\"functionCall\":{\"name\":\"" + Notes.TOOL + "\",\"args\":{\"acao\":\"anotar\",\"texto\":\"" + text + "\"}}}"; }

    /** The tools as they really answer: notes kept in a list, and a timer. */
    private Gemini noting(Script script) throws Exception {
        List<String> notes = new ArrayList<>();
        gemini(MODEL, script);
        return new Gemini("chave", "http://127.0.0.1:" + server.getLocalPort(), "", MODEL, (name, in) ->
                name.equals(Notes.TOOL) ? Notes.apply(notes, String.valueOf(in.get("acao")), String.valueOf(in.get("texto"))) : "Certo, aviso em 10 minutos.");
    }

    @Test(timeout = 60_000) public void theAisNotesSayOnceThatTheTvWillNotWarn() throws Exception {
        String warning = " A TV não vai avisar: isso só fica escrito na tela inicial.", timer = "{\"functionCall\":{\"name\":\"" + Countdown.TOOL + "\",\"args\":{}}}";
        String[][] kept = {
                {keep("comprar pão"), "Anotado: comprar pão."},
                {keep("comprar pão") + "," + keep("pagar a luz"), "Anotado: comprar pão. Anotado: pagar a luz."},
                {keep("comprar pão") + "," + keep("comprar pão"), "Anotado: comprar pão. Esse bilhete já está anotado."},
                {keep("comprar pão") + "," + timer, "Certo, aviso em 10 minutos. Anotado: comprar pão."},
                {timer + "," + keep("comprar pão"), "Certo, aviso em 10 minutos. Anotado: comprar pão."}};
        // The next trip fails, says nothing, or is cut short.
        for (String next : new String[] {"503 {}", reply("{\"text\":\"\"}"), "200 {\"candidates\":[]}"}) for (String[] k : kept) {
            Gemini.forgetRests();
            asked.set(0);
            assertEquals(k[1] + warning, noting(n -> n == 1 ? reply(k[0]) : next).ask("agora", "guarda isso"));
            server.close();
        }
        // One in each trip, until there are no more trips.
        Gemini.forgetRests();
        asked.set(0);
        String said = noting(n -> reply(keep("bilhete " + n))).ask("agora", "guarda isso");
        assertTrue(said, said.startsWith("Anotado: bilhete 1. Anotado: bilhete 2.") && said.endsWith("." + warning));
        assertEquals(said, said.indexOf(warning), said.lastIndexOf(warning));
        server.close();
        // Only a timer, or a note that was not kept.
        for (String none : new String[] {timer, keep("x".concat("y".repeat(100)))}) {
            Gemini.forgetRests();
            asked.set(0);
            assertFalse(noting(n -> n == 1 ? reply(none) : "503 {}").ask("agora", "guarda isso").contains(warning));
            server.close();
        }
    }

    @Test(timeout = 20_000) public void theModelsOwnWordsStillWin() throws Exception {
        assertEquals("Feito!", gemini(MODEL, n -> n == 1 ? use(Countdown.TOOL) : reply("{\"text\":\"Feito!\"}")).ask("agora", "timer"));
    }

    @Test(timeout = 20_000) public void aFailedForecastIsStillAFailure() throws Exception {
        assertTrue(gemini(MODEL, n -> n == 1 ? use("previsao_do_tempo") : "503 {}").ask("agora", "vai chover").contains("problema"));
    }

    private void givenUp(String choice) throws Exception {
        AtomicBoolean stop = new AtomicBoolean();
        Gemini g = gemini(choice, n -> null);
        CountDownLatch over = new CountDownLatch(1);
        Thread t = new Thread(() -> { g.ask("agora", "abre a netflix", stop::get); over.countDown(); });
        t.start();
        assertTrue(arrived.await(5, TimeUnit.SECONDS));
        stop.set(true);
        g.cut().run();
        assertTrue("still waiting", over.await(3, TimeUnit.SECONDS));
        assertEquals("no other model is asked", 1, asked.get());
        assertTrue(ran.isEmpty());
    }

    @Test(timeout = 20_000) public void givingUpEndsTheWait() throws Exception { givenUp(MODEL); }

    @Test(timeout = 20_000) public void givingUpEndsTheRaceToo() throws Exception { givenUp(Gemini.AUTO); }

    @Test(timeout = 20_000) public void whatWasGivenUpIsNotDone() throws Exception {
        AtomicBoolean stop = new AtomicBoolean();
        gemini(MODEL, n -> { stop.set(true); return use("volume"); }).ask("agora", "aumenta", stop::get);
        assertTrue(ran.isEmpty());
    }

    /** The search before the first request sends the words to Google News and Bing: not those of a note. */
    @Test(timeout = 20_000) public void aNoteIsNotSearchedOnTheWay() throws Exception {
        Gemini g = gemini(MODEL, n -> reply("{\"text\":\"Certo.\"}"));
        g.city = new City("Recife", "Pernambuco, Brasil");
        for (String s : new String[] {"anota pagar a conta de internet em 2 horas", "me lembra de ver o jogo hoje", "anota comprar pão perto de casa em 2 horas"}) g.ask("agora", s);
        assertEquals("[]", ran.toString());
        g.ask("agora", "quem ganhou o jogo hoje");
        assertEquals("[" + Skills.SEARCH + "]", ran.toString());
    }

    @Test public void whatIsOnlyReadStaysLonger() {
        assertEquals(2000, VoiceActivity.stays("Certo.", true));
        assertTrue(VoiceActivity.stays(new String(new char[400]), false) > 20_000);
    }
}
