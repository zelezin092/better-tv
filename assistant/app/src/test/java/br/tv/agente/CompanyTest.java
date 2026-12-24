package br.tv.agente;

import static org.junit.Assert.*;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** The companies that speak OpenAI's format, played by a socket on this PC. */
public class CompanyTest {
    private static final Company NVIDIA = Company.of("nvidia");
    private final List<String> heads = Collections.synchronizedList(new ArrayList<>()), bodies = Collections.synchronizedList(new ArrayList<>());
    private final List<String> ran = Collections.synchronizedList(new ArrayList<>());
    private ServerSocket server;

    private interface Script { String answer(int n, String body); }

    @Before public void fresh() { Gemini.forgetRests(); }

    @After public void close() throws Exception {
        bodies.clear();
        if (server != null) server.close();
        L.set(new Locale("pt"), n -> Files.newInputStream(Paths.get("src/main/assets/lingua", n)));
        Gemini.forgetRests();
    }

    private String listen(Script script) throws Exception {
        // Its own variable: a thread that is still ending must not answer for the next server.
        ServerSocket mine = server = new ServerSocket(0, 20, InetAddress.getLoopbackAddress());
        Thread t = new Thread(() -> {
            while (true) {
                try (Socket s = mine.accept()) {
                    InputStream in = s.getInputStream();
                    StringBuilder head = new StringBuilder();
                    while (head.indexOf("\r\n\r\n") < 0) head.append((char) in.read());
                    int length = head.toString().toLowerCase().contains("content-length") ? Integer.parseInt(head.toString().replaceAll("(?is).*content-length: *(\\d+).*", "$1")) : 0;
                    byte[] got = new byte[length];
                    for (int i = 0; i < length; i++) got[i] = (byte) in.read();
                    String body = new String(got, StandardCharsets.UTF_8);
                    heads.add(head.toString());
                    bodies.add(body);
                    String a = script.answer(bodies.size(), body);
                    byte[] out = a.substring(4).getBytes(StandardCharsets.UTF_8);
                    s.getOutputStream().write(("HTTP/1.1 " + a.substring(0, 3) + " x\r\nContent-Length: " + out.length + "\r\nConnection: close\r\n\r\n").getBytes());
                    s.getOutputStream().write(out);
                } catch (Exception closed) {
                    if (mine.isClosed()) return;
                }
            }
        });
        t.setDaemon(true);
        t.start();
        return "http://127.0.0.1:" + mine.getLocalPort();
    }

    private Gemini talk(Company c, String model, Script script) throws Exception {
        return new Gemini(c, new ArrayList<>(), "nvapi-teste", listen(script), "YouTube = x", model, (name, in) -> {
            ran.add(name + in);
            return "Sol, 31 graus.";
        });
    }

    private static String says(String text) { return "200 {\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"role\":\"assistant\",\"content\":" + JSONObject.quote(text) + "}}]}"; }

    private static String use(String tool, String args) {
        return "200 {\"choices\":[{\"finish_reason\":\"tool_calls\",\"message\":{\"role\":\"assistant\",\"content\":null,\"reasoning\":\"x\",\"reasoning_content\":\"penso\",\"tool_calls\":["
                + "{\"id\":\"c9\",\"type\":\"function\",\"function\":{\"name\":\"" + tool + "\",\"arguments\":" + JSONObject.quote(args) + "}}]}}]}";
    }

    @Test(timeout = 20_000) public void aQuestionIsAnswered() throws Exception {
        Gemini g = talk(NVIDIA, Gemini.AUTO, (n, b) -> says("<think>hum</think>\nCamberra."));
        assertEquals("Camberra.", g.ask("agora", "capital da Austrália"));
        assertEquals("NVIDIA · nemotron-3.5-lightning-30b-a3b", g.answeredBy());
        assertTrue(heads.get(0), heads.get(0).startsWith("POST /chat/completions ") && heads.get(0).contains("Authorization: Bearer nvapi-teste") && !heads.get(0).contains("goog"));
        JSONObject b = new JSONObject(bodies.get(0));
        assertEquals("nvidia/nemotron-3.5-lightning-30b-a3b", b.getString("model"));
        assertEquals("system", b.getJSONArray("messages").getJSONObject(0).getString("role"));
        assertTrue(b.getJSONArray("messages").getJSONObject(0).getString("content").contains("modelo da NVIDIA"));
        assertEquals("[agora] capital da Austrália", b.getJSONArray("messages").getJSONObject(1).getString("content"));
        assertEquals(Skills.SPECS.size(), b.getJSONArray("tools").length());
        assertEquals("object", b.getJSONArray("tools").getJSONObject(5).getJSONObject("function").getJSONObject("parameters").getString("type"));
        assertEquals(4000, b.getInt("max_tokens"));
        assertFalse(b.getJSONObject("chat_template_kwargs").getBoolean("enable_thinking"));
    }

    @Test(timeout = 20_000) public void aToolRunsAndItsResultGoesBack() throws Exception {
        assertEquals("Faz sol.", talk(NVIDIA, "a/b", (n, b) -> n == 1 ? use("previsao_do_tempo", "") : says("Faz sol.")).ask("agora", "como está lá fora"));
        assertEquals("[previsao_do_tempo{}]", ran.toString());
        JSONArray m = new JSONObject(bodies.get(1)).getJSONArray("messages");
        JSONObject asked = m.getJSONObject(2), result = m.getJSONObject(3);
        assertEquals("assistant", asked.getString("role"));
        assertEquals("c9", asked.getJSONArray("tool_calls").getJSONObject(0).getString("id"));
        assertEquals("DeepSeek wants it back", "penso", asked.getString("reasoning_content"));
        assertFalse("Groq refuses it", asked.has("reasoning"));
        assertEquals("tool", result.getString("role"));
        assertEquals("c9", result.getString("tool_call_id"));
        assertEquals("Sol, 31 graus.", result.getString("content"));
    }

    @Test(timeout = 20_000) public void anActionNeedsNoSecondTrip() throws Exception {
        assertEquals("Pronto.", talk(NVIDIA, "a/b", (n, b) -> use("volume", "{\"acao\":\"aumentar\"}")).ask("agora", "deixa mais alto"));
        assertEquals("[volume{acao=aumentar}]", ran.toString());
        assertEquals(1, bodies.size());
    }

    @Test(timeout = 20_000) public void theConversationIsRemembered() throws Exception {
        Gemini g = talk(NVIDIA, "a/b", (n, b) -> says("Resposta " + n + "."));
        g.ask("agora", "um");
        g.ask("agora", "dois");
        JSONArray m = new JSONObject(bodies.get(1)).getJSONArray("messages");
        assertEquals(4, m.length());
        assertEquals("assistant", m.getJSONObject(2).getString("role"));
        assertEquals("Resposta 1.", m.getJSONObject(2).getString("content"));
    }

    @Test(timeout = 20_000) public void anOptionTheModelRefusesIsLeftOut() throws Exception {
        assertEquals("Oi.", talk(NVIDIA, "a/b", (n, b) -> b.contains("chat_template_kwargs") ? "400 {}" : says("Oi.")).ask("agora", "oi"));
        assertEquals(2, bodies.size());
    }

    @Test(timeout = 20_000) public void autoGoesToTheNextModel() throws Exception {
        Gemini g = talk(NVIDIA, Gemini.AUTO, (n, b) -> b.contains("nemotron") ? "404 {}" : says("Oi."));
        assertEquals("Oi.", g.ask("agora", "oi"));
        assertEquals("NVIDIA · glm-5.3-flash", g.answeredBy());
    }

    @Test(timeout = 20_000) public void refusalsNameTheCompany() throws Exception {
        for (String status : new String[] {"401", "403"}) {
            String s = talk(NVIDIA, Gemini.AUTO, (n, b) -> status + " {}").ask("agora", "oi");
            assertTrue(s, s.startsWith("A chave da NVIDIA não foi aceita"));
            close();
        }
        String s = talk(Company.of("openai"), Gemini.AUTO, (n, b) -> "429 {\"error\":{\"code\":\"insufficient_quota\"}}").ask("agora", "oi");
        assertEquals("A conta na OpenAI está sem crédito. Escolha outra empresa ou outro modelo nas configurações do agente.", s);
        assertEquals("no use asking another model", 1, bodies.size());
        close();
        s = talk(NVIDIA, "a/b", (n, b) -> "503 {}").ask("agora", "oi");
        assertEquals("A NVIDIA está com problema agora. Tente de novo daqui a pouco.", s);
        close();
        s = talk(NVIDIA, "a/b", (n, b) -> "200 {\"error\":1}").ask("agora", "oi");
        assertEquals("A NVIDIA mandou uma resposta que eu não entendi. Tente de novo.", s);
    }

    @Test public void noLanguageBlamesGemini() {
        for (String[] l : L.ALL) {
            L.set(new Locale(l[0]), n -> Files.newInputStream(Paths.get("src/main/assets/lingua", n)));
            for (String s : new String[] {"A chave do Gemini não foi aceita. Se ela é nova, espere um minuto; senão, envie outra pelo computador.", "Chave do Gemini", "Apagar a chave do Gemini?",
                    "Falta a chave do Gemini. Envie pelo computador, com o arquivo CHANGE-KEY.", "O Google não oferece mais este modelo. Escolha outro nas configurações do agente."}) {
                String said = NVIDIA.in(L.t(s));
                assertTrue(l[0] + ": " + said, said.contains("NVIDIA") && !said.contains("Gemini") && !said.contains("Google"));
                assertEquals(L.t(s), Company.GOOGLE.in(L.t(s)));
            }
        }
    }

    @Test(timeout = 20_000) public void aStoryComesInJson() throws Exception {
        assertEquals("{\"a\":1}", talk(Company.of("groq"), "a/b", (n, b) -> says("{\"a\":1}")).write("tarefa", "tema", true));
        JSONObject b = new JSONObject(bodies.get(0));
        assertEquals("json_object", b.getJSONObject("response_format").getString("type"));
        assertEquals(8000, b.getInt("max_completion_tokens"));
        assertEquals("medium", b.getString("reasoning_effort"));
        assertFalse(b.has("tools"));
    }

    @Test(timeout = 20_000) public void theKeyIsTried() throws Exception {
        assertNull(Gemini.check(NVIDIA, "k", listen((n, b) -> says("x"))));
        assertEquals(1, new JSONObject(bodies.get(0)).getInt("max_tokens"));
        close();
        assertNotNull(Gemini.check(NVIDIA, "k", listen((n, b) -> "403 {}")));
        close();
        assertNull("the key was fine", Gemini.check(NVIDIA, "k", listen((n, b) -> "404 {}")));
        close();
        assertNotNull(Gemini.check(Company.of("openrouter"), "k", listen((n, b) -> "401 {}")));
        assertTrue(heads.get(heads.size() - 1).startsWith("GET /key "));
        close();
        assertNotNull(Gemini.check(NVIDIA, "k", "http://127.0.0.1:1"));
    }

    private static List<String> names(List<Gemini.Model> models) {
        List<String> out = new ArrayList<>();
        for (Gemini.Model m : models) out.add(m.id);
        return out;
    }

    @Test public void theListLosesWhatDoesNotTalk() throws Exception {
        JSONObject all = new JSONObject("{\"data\":[{\"id\":\"nvidia/nemotron-3.5-embed-8b\"},{\"id\":\"z-ai/glm-5.3-flash\"},{\"id\":\"nvidia/riva-translate-4b\"},{\"id\":\"a/b:free\"},{\"id\":\"openrouter/free\"},{},{\"id\":\"caro/pago\"}]}");
        assertEquals("[a/b:free, caro/pago, openrouter/free, z-ai/glm-5.3-flash]", NVIDIA.talkers(all).toString());
        assertEquals("only what is free", "[a/b:free, openrouter/free]", Company.of("openrouter").talkers(all).toString());
        assertEquals("[]", NVIDIA.talkers(new JSONObject()).toString());
        for (Company c : Company.ALL) {
            JSONArray data = new JSONArray();
            for (String a : c.auto) data.put(new JSONObject().put("id", a));
            assertEquals(c.name + " hides none of its own", c.auto.length, c.talkers(new JSONObject().put("data", data)).size());
        }
    }

    @Test public void autoFollowsTheList() {
        assertEquals("[z-ai/glm-5.3-flash]", names(NVIDIA.best(Arrays.asList("x/y", "z-ai/glm-5.3-flash"))).toString());
        assertEquals("the quick ones when all changed", "[novo/z-flash]", names(NVIDIA.best(Arrays.asList("novo/grande", "novo/z-flash"))).toString());
        assertEquals("[novo/grande]", names(NVIDIA.best(Collections.singletonList("novo/grande"))).toString());
        assertEquals(4, NVIDIA.best(new ArrayList<>()).size());
    }

    @Test public void eachKeyHasItsLook() {
        String x = "0123456789abcdefghijABCDEFGHIJ";
        String[][] all = {{"gemini", "AIza" + x}, {"nvidia", "nvapi-" + x}, {"groq", "gsk_" + x}, {"openrouter", "sk-or-v1-" + x}, {"cerebras", "csk-" + x},
                {"mistral", x}, {"openai", "sk-proj-" + x}, {"deepseek", "sk-" + x}, {"xai", "xai-" + x}};
        assertEquals(all.length, Company.ALL.length);
        for (String[] a : all) {
            assertTrue(a[0], Company.of(a[0]).looksRight(a[1]));
            assertFalse(a[0], Company.of(a[0]).looksRight("curta"));
        }
        assertFalse(Company.of("openai").looksRight("sk-or-v1-" + x));
        assertFalse(NVIDIA.looksRight("AIza" + x));
        assertSame(Company.GOOGLE, Company.of(null));
    }
}
