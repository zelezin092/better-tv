package br.tv.agente;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * One conversation with the models of Google, on the free tier, or of another company. Each model has its own quota. With "auto" the best
 * of the fast models is asked first; when it gives no answer in time the next is asked too, and the first answer to
 * arrive is used. A hard question makes the model think more. Finished turns are kept as
 * plain text; inside a turn the model's messages go back exactly as they came, because they carry signatures.
 */
final class Gemini {
    static final class Model {
        final String id, label, hint, about, quick, deep;

        Model(String id, String label, String hint, String about, String quick, String deep) {
            this.id = id;
            this.label = label;
            this.hint = hint;
            this.about = about;
            this.quick = quick;
            this.deep = deep;
        }
    }

    static final String URL_BASE = "https://generativelanguage.googleapis.com";
    static final String AUTO = "auto";
    /**
     * In the order "auto" tries them. Measured on the TV on the free tier on 2026-12-23: 3.5 Flash-Lite answered in
     * 1 to 5 s even thinking hard, 3.6 Flash took 6 to 20 s or was overloaded, 3.8 Flash gave nothing in 40 s.
     */
    static final Model[] MODELS = {
            new Model("gemini-3.5-flash-lite", "Gemini 3.5 Flash-Lite", "o mais rápido", "O mais rápido.", "MINIMAL", "HIGH"),
            new Model("gemini-3.1-flash-lite", "Gemini 3.1 Flash-Lite", "rápido, mais antigo", "Rápido, de uma geração anterior.", "MINIMAL", "HIGH"),
            new Model("gemini-3.6-flash", "Gemini 3.6 Flash", "mais inteligente, demora", "Mais inteligente, mas no plano grátis costuma demorar.", "MINIMAL", "LOW"),
            new Model("gemini-3.8-flash", "Gemini 3.8 Flash", "o mais inteligente, demora muito", "O mais inteligente, mas no plano grátis pode passar de 40 segundos.", "LOW", "LOW")};
    private static final int MAX_CALLS = 6, MAX_TURNS = 20;
    private static final long MINUTE = 60_000;
    /** Until when "auto" leaves a model out, because it was slow, out of quota or unavailable. */
    private static final Map<String, Long> RESTING = new ConcurrentHashMap<>();

    final String choice;
    final Company company;
    /** The keys that had been sent when this conversation began. */
    final int keys = KeyVault.sent;
    private final String key, base, system;
    private final List<Model> models;
    private final Skills.Tools tools;
    private final List<JSONObject> history = new ArrayList<>();
    /** How long each step of the last question took. Never holds what was said. */
    final StringBuffer timing = new StringBuffer();
    private final java.util.Set<HttpURLConnection> open = ConcurrentHashMap.newKeySet();
    private volatile java.util.function.BooleanSupplier stopped = () -> false;
    /** How long "auto" waits for one model before it asks the next one too. */
    long patienceQuick = 5_000, patienceDeep = 8_000, patienceSearched = 2_500, patienceWriting = 25_000;
    /** For measuring: how much to think, instead of what the question calls for. */
    String forced;
    private volatile boolean hard;
    private Model answered;
    private boolean searched;

    Gemini(String key, String base, String apps, String choice, Skills.Tools tools) {
        this(Company.GOOGLE, new ArrayList<>(), key, base, apps, choice, tools);
    }

    /** With the company and the model chosen in the settings. */
    static Gemini chosen(android.content.Context c, String apps, Skills.Tools tools) throws Exception {
        Company company = Company.chosen(c);
        return new Gemini(company, company.known(c), KeyVault.read(c, company), null, apps, company.model(c), tools);
    }

    /** known: the models the company said it has. */
    Gemini(Company company, List<String> known, String key, String base, String apps, String choice, Skills.Tools tools) {
        this.company = company;
        models = company.best(known);
        this.key = key;
        this.base = company.url(base);
        this.choice = choice;
        this.tools = tools;
        system = Skills.prompt(apps, company);
    }

    /** Null for "auto" or a model that is no longer offered. */
    static Model model(String id) {
        for (Model m : MODELS) if (m.id.equals(id)) return m;
        return null;
    }

    static void forgetRests() { RESTING.clear(); }

    /** The name of the model behind the last answer, or "". */
    synchronized String answeredBy() { return answered == null ? "" : answered.label + (searched ? L.t(", com pesquisa na internet") : ""); }

    /** A question that is long or asks to explain, compare, work out or write something. */
    static boolean hard(String question) {
        String q = " " + Shortcuts.plain(question) + " ";
        // Chinese and Japanese are written without spaces.
        if (q.trim().split(" ").length > 16 || !L.pt() && q.length() > (L.code().equals("zh") || L.code().equals("ja") ? 30 : 90)) return true;
        return q.matches(".* (?:expli\\w+|compar\\w+|diferencas?|calcul\\w+|resolv\\w+|equacao|analis\\w+|resum\\w+|"
                + "escrev\\w+|traduz\\w*|argument\\w+|vantagens|desvantagens|planej\\w+|roteiro|passo a passo|"
                + "recomend\\w+|suger\\w+|sugira|sugestao|sugestoes|melhor|vale a pena|como funcionam?|"
                + "por que|porque|quantos? (?:e|da|sao) \\d+.*|\\d+ por cento) .*");
    }

    /** The models to try, best first. */
    private List<Model> order(String choice) {
        List<Model> out = new ArrayList<>();
        Model fixed = company.google() ? model(choice) : choice.equals(AUTO) ? null : company.entry(choice);
        if (fixed != null) {
            out.add(fixed);
            return out;
        }
        out.addAll(models);
        List<Model> rested = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Model m : out) if (RESTING.getOrDefault(m.id, 0L) <= now) rested.add(m);
        return rested.isEmpty() ? out : rested;
    }

    /** Opens the connection while the person is still talking, so the question does not wait for it. */
    void warm() {
        try {
            get(company, key, base, company.google() ? "/v1beta/models/" + MODELS[0].id : "/models");
        } catch (IOException | JSONException e) {
            // The question will say what is wrong.
        }
    }

    /** Blocks. Returns the sentence to show and say; problems come back as a sentence too. */
    /** Where the person is, when they let the questions carry it. */
    City city;

    synchronized String ask(String when, String question) { return ask(when, question, () -> false); }

    /** stopped: true once the person gave up on this question; from then on nothing more is sent and no tool runs. */
    synchronized String ask(String when, String question, java.util.function.BooleanSupplier stopped) {
        this.stopped = stopped;
        timing.setLength(0);
        answered = null;
        searched = false;
        hard = hard(question);
        try {
            String head = "[" + when + (city == null ? "" : "; cidade da pessoa: " + city) + "] ";
            JSONObject asked = message("user", new JSONObject().put("text", head + question));
            JSONObject sent = asked;
            String found = Search.fresh(question) || city != null && Search.local(question) ? searchNow(question) : null;
            if (found != null) sent = message("user", new JSONObject().put("text", head + question
                    + "\n\nResultados de uma pesquisa feita agora na internet:\n" + found));
            String answer = loop(sent, order(choice));
            if (answer == null || stopped.getAsBoolean()) return L.t("Não consegui terminar essa resposta. Tente perguntar de outro jeito.");
            history.add(asked);
            history.add(message("model", new JSONObject().put("text", answer)));
            while (history.size() > MAX_TURNS * 2) history.subList(0, 2).clear();
            return answer;
        } catch (IOException | JSONException e) {
            return sentence(e);
        }
    }

    /** The requests under way right now. Closing them ends the wait of a question that was given up; call it off the main thread. */
    Runnable cut() {
        List<HttpURLConnection> open = new ArrayList<>(this.open);
        return () -> { for (HttpURLConnection c : open) c.disconnect(); };
    }

    private void goOn() throws IOException { if (stopped.getAsBoolean()) throw new IOException("cancelada"); }

    private String sentence(Exception e) { return sentence(e, company); }

    private static String sentence(Exception e, Company company) {
        if (e instanceof Refused) return ((Refused) e).sentence(company);
        if (e instanceof java.net.SocketTimeoutException) return company.in(L.t("O Gemini demorou demais para responder. Tente de novo."));
        if (e instanceof IOException) return company.in(L.t("Não consegui falar com o Gemini. Verifique a internet da TV."));
        return company.in(L.t("O Gemini mandou uma resposta que eu não entendi. Tente de novo."));
    }

    /** A request that failed, with the sentence that says why. */
    static final class Trouble extends Exception {
        Trouble(String sentence) { super(sentence); }
    }

    /**
     * One request on its own, for a game or a story: no tools, no conversation, the answer in JSON. Another model is only
     * asked when one fails, or is so slow that it probably will. The same quotas and rests as the questions.
     */
    synchronized String write(String task, String about, boolean deep) throws Trouble {
        stopped = () -> false;
        answered = null;
        searched = false;
        hard = deep;
        try {
            String body = new JSONObject()
                    .put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", task))))
                    .put("contents", new JSONArray().put(message("user", new JSONObject().put("text", about))))
                    .put("generationConfig", new JSONObject().put("maxOutputTokens", 8000).put("responseMimeType", "application/json")
                            .put("thinkingConfig", new JSONObject().put("thinkingLevel", "%NIVEL%"))).toString();
            JSONArray candidates = race(order(choice), body, patienceWriting, patienceWriting).optJSONArray("candidates");
            JSONObject candidate = candidates == null ? null : candidates.optJSONObject(0), content = candidate == null ? null : candidate.optJSONObject("content");
            JSONArray parts = content == null ? null : content.optJSONArray("parts");
            if (parts == null) throw new Trouble(company.in(L.t("O Gemini não quis escrever sobre isso. Tente outro tema.")));
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < parts.length(); i++) if (!parts.getJSONObject(i).optBoolean("thought")) text.append(parts.getJSONObject(i).optString("text"));
            return text.toString();
        } catch (IOException | JSONException e) {
            throw new Trouble(sentence(e));
        }
    }

    /** Saves the trip in which the model only says that it wants to search. Null when the search failed. */
    private String searchNow(String question) throws JSONException {
        JSONObject r = run(new JSONObject().put("name", Skills.SEARCH).put("args", new JSONObject().put("busca", Search.words(city == null ? question : city.in(question), java.time.Year.now().getValue()))
                .put("periodo", Search.period(question)))).getJSONObject("response");
        return r.has("output") ? r.getString("output") : null;
    }

    private String loop(JSONObject asked, List<Model> order) throws IOException, JSONException {
        List<JSONObject> contents = new ArrayList<>(history);
        contents.add(asked);
        // What a timer, the look of the TV or a note answered: already a sentence, and it must be told even when the next trip fails.
        String timers = "", notes = "";
        boolean noted = false;
        for (int call = 0; call < MAX_CALLS; call++) {
            // Only the first request is a race: after it one model holds the turn, with its signatures and actions.
            JSONObject reply;
            try {
                reply = call == 0 ? race(order, contents) : send(answered, contents);
            } catch (IOException | JSONException e) {
                String done = done(timers, notes, noted);
                if (done != null) return done;
                throw e;
            }
            JSONArray candidates = reply.optJSONArray("candidates");
            JSONObject candidate = candidates == null ? null : candidates.optJSONObject(0);
            JSONObject content = candidate == null ? null : candidate.optJSONObject("content");
            JSONArray parts = content == null ? null : content.optJSONArray("parts");
            if (parts == null || !"STOP".equals(candidate.optString("finishReason"))) return done(timers, notes, noted);
            StringBuilder text = new StringBuilder();
            JSONArray results = new JSONArray();
            boolean finished = true;
            for (int i = 0; i < parts.length(); i++) {
                JSONObject part = parts.getJSONObject(i);
                if (part.has("text") && !part.optBoolean("thought")) text.append(part.getString("text"));
                JSONObject use = part.optJSONObject("functionCall");
                if (use != null) {
                    goOn();
                    JSONObject result = run(use);
                    String name = use.getString("name"), told = result.getJSONObject("response").optString("output");
                    if (name.equals(Notes.TOOL)) noted |= Notes.kept(told, use.optJSONObject("args") == null ? "" : use.getJSONObject("args").optString("texto"));
                    if ((name.equals(Countdown.TOOL) || name.equals(Look.TOOL)) && !told.isEmpty()) timers += " " + told;
                    if (name.equals(Notes.TOOL) && !told.isEmpty()) notes += " " + told;
                    finished &= !Skills.READS.contains(use.getString("name")) && result.getJSONObject("response").has("output");
                    results.put(new JSONObject().put("functionResponse", result));
                }
            }
            if (results.length() == 0) return text.toString().trim().isEmpty() ? done(timers, notes, noted) : text.toString().trim();
            // An action that worked needs no second trip to be confirmed.
            if (finished) return text.toString().trim().isEmpty() ? L.t("Pronto.") : text.toString().trim();
            contents.add(content);
            contents.add(new JSONObject().put("role", "user").put("parts", results));
        }
        return done(timers, notes, noted);
    }

    /** The notes last, next to the sentence that the TV will not warn: after a timer it would seem to deny it. */
    private static String done(String timers, String notes, boolean noted) {
        String all = (timers.trim() + " " + notes.trim()).trim();
        return all.isEmpty() ? null : Notes.alone(all, noted);
    }

    private static final class Outcome {
        final Model model;
        final JSONObject reply;
        final Exception error;

        Outcome(Model model, JSONObject reply, Exception error) {
            this.model = model;
            this.reply = reply;
            this.error = error;
        }
    }

    /** Asks the first model, and the next one as well when it fails or is slow. No tool has run yet. */
    private JSONObject race(List<Model> order, List<JSONObject> contents) throws IOException, JSONException {
        return race(order, body(contents), searched ? patienceSearched : hard ? patienceDeep : patienceQuick, patienceQuick);
    }

    /** patience: how long a model is waited for alone; slow: from when on one that lost is left to rest. */
    private JSONObject race(List<Model> order, String body, long patience, long slowFrom) throws IOException, JSONException {
        if (order.size() == 1) {
            answered = order.get(0);
            return send(answered, body);
        }
        BlockingQueue<Outcome> arrived = new LinkedBlockingQueue<>();
        List<Model> waiting = new ArrayList<>();
        Exception last = null;
        int next = 0;
        long start = System.nanoTime();
        while (next < order.size() || !waiting.isEmpty()) {
            if (next < order.size()) {
                Model m = order.get(next++);
                waiting.add(m);
                Thread t = new Thread(() -> {
                    try {
                        arrived.add(new Outcome(m, send(m, body), null));
                    } catch (Exception e) {
                        arrived.add(new Outcome(m, null, e));
                    }
                });
                t.setDaemon(true);
                t.start();
            }
            Outcome o;
            try {
                o = next < order.size() ? arrived.poll(patience, TimeUnit.MILLISECONDS)
                        : arrived.take();
            } catch (InterruptedException e) {
                throw new IOException(e);
            }
            if (o == null) continue;
            waiting.remove(o.model);
            goOn();
            if (o.reply != null) {
                // Whoever was asked before the winner and is still thinking is too slow right now.
                if ((System.nanoTime() - start) / 1_000_000 >= slowFrom) for (Model slow : waiting) if (order.indexOf(slow) < order.indexOf(o.model)) rest(slow, 10 * MINUTE);
                answered = o.model;
                return o.reply;
            }
            last = o.error;
            if (o.error instanceof Refused) {
                Refused e = (Refused) o.error;
                if (!e.otherModelMayWork(company)) throw e;
                rest(o.model, e.restMs());
            } else if (o.error instanceof java.net.SocketTimeoutException) {
                rest(o.model, 10 * MINUTE);
            }
        }
        if (last instanceof IOException) throw (IOException) last;
        throw new IOException(last);
    }

    private static void rest(Model m, long ms) { RESTING.put(m.id, System.currentTimeMillis() + ms); }

    private JSONObject run(JSONObject use) throws JSONException {
        JSONObject outcome = new JSONObject();
        try {
            JSONObject args = use.optJSONObject("args");
            java.util.HashMap<String, Object> in = new java.util.HashMap<>();
            if (args != null) for (java.util.Iterator<String> k = args.keys(); k.hasNext(); ) {
                String name = k.next();
                in.put(name, args.get(name));
            }
            long start = System.nanoTime();
            outcome.put("output", tools.run(use.getString("name"), in));
            if (use.getString("name").equals(Skills.SEARCH)) {
                searched = true;
                // Reading results takes no deep thinking.
                hard = false;
                timing.append("pesquisa " + (System.nanoTime() - start) / 1_000_000 + " ms; ");
            }
        } catch (Exception e) {
            outcome.put("error", "Falhou: " + e.getMessage());
        }
        JSONObject out = new JSONObject().put("name", use.getString("name")).put("response", outcome);
        if (use.has("id")) out.put("id", use.getString("id"));
        return out;
    }

    private static JSONObject message(String role, JSONObject part) throws JSONException {
        return new JSONObject().put("role", role).put("parts", new JSONArray().put(part));
    }

    /** The same for every model; how much each one thinks is filled in when it is sent. */
    private String body(List<JSONObject> contents) throws JSONException {
        JSONArray functions = new JSONArray();
        for (Skills.Spec s : Skills.SPECS) {
            JSONObject f = new JSONObject().put("name", s.name).put("description", s.description);
            if (!s.fields.isEmpty()) {
                JSONObject properties = new JSONObject();
                JSONArray required = new JSONArray();
                for (Map.Entry<String, Map<String, Object>> e : s.fields.entrySet()) {
                    JSONObject field = new JSONObject();
                    for (Map.Entry<String, Object> v : e.getValue().entrySet()) {
                        field.put(v.getKey(), v.getValue() instanceof List ? new JSONArray((List<?>) v.getValue()) : v.getValue());
                    }
                    properties.put(e.getKey(), field);
                    required.put(e.getKey());
                }
                f.put("parametersJsonSchema", new JSONObject().put("type", "object").put("properties", properties)
                        .put("required", required));
            }
            functions.put(f);
        }
        JSONObject body = new JSONObject()
                .put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(new JSONObject().put("text", system))))
                .put("contents", new JSONArray(contents))
                .put("tools", new JSONArray().put(new JSONObject().put("functionDeclarations", functions)))
                .put("generationConfig", new JSONObject().put("maxOutputTokens", 4000)
                        .put("thinkingConfig", new JSONObject().put("thinkingLevel", "%NIVEL%")));
        return body.toString();
    }

    private JSONObject send(Model m, List<JSONObject> contents) throws IOException, JSONException {
        return send(m, body(contents));
    }

    private JSONObject send(Model m, String body) throws IOException, JSONException {
        long start = System.nanoTime();
        String how = "ok ";
        try {
            goOn();
            if (!company.google()) return sendOther(m, body);
            return call(open, stopped, company, base + "/v1beta/models/" + m.id + ":generateContent", key,
                    body.replace("\"thinkingLevel\":\"%NIVEL%\"", "\"thinkingLevel\":\"" + (forced != null ? forced : hard ? m.deep : m.quick) + "\""));
        } catch (IOException e) {
            how = e.getMessage() + " ";
            throw e;
        } finally {
            timing.append(how + m.id + " " + (System.nanoTime() - start) / 1_000_000 + " ms; ");
        }
    }

    /** Not every model takes every option: one that refuses the request is asked again with none. */
    private JSONObject sendOther(Model m, String body) throws IOException, JSONException {
        String url = base + "/chat/completions";
        try {
            return OpenAi.reply(call(open, stopped, company, url, key, OpenAi.request(body, m.id, company.tokens(), new JSONObject(hard ? m.deep : m.quick))));
        } catch (Refused e) {
            if (e.status != 400 && e.status != 422) throw e;
            goOn();
            return OpenAi.reply(call(open, stopped, company, url, key, OpenAi.request(body, m.id, company.tokens(), null)));
        }
    }

    static JSONObject get(Company company, String key, String path) throws IOException, JSONException { return get(company, key, null, path); }

    private static JSONObject get(Company company, String key, String base, String path) throws IOException, JSONException {
        return call(null, null, company, company.url(base) + path, key, null);
    }

    /** Null when the company accepts the key, else the sentence that says why not. */
    static String check(Company company, String key, String base) {
        if (company.google()) return check(key, base);
        try {
            if (company.check != null) get(company, key, base, company.check);
            // NVIDIA shows its list to anyone: only a question, of one word, tries the key.
            else call(null, null, company, company.url(base) + "/chat/completions", key, new JSONObject().put("model", company.auto[0]).put("max_tokens", 1)
                    .put("messages", new JSONArray().put(new JSONObject().put("role", "user").put("content", "oi"))).toString());
            return null;
        } catch (Refused e) {
            // Any other refusal comes after the key was accepted.
            return e.status == 401 || e.status == 403 ? e.sentence(company) : null;
        } catch (IOException | JSONException e) {
            return sentence(e, company);
        }
    }

    /** Null when Google accepts the key, else the sentence that says why not. Reads a model's card: uses no quota of answers. */
    static String check(String key, String base) {
        try {
            get(Company.GOOGLE, key, base, "/v1beta/models/" + MODELS[0].id);
            return null;
        } catch (Refused e) {
            return e.sentence(Company.GOOGLE);
        } catch (IOException | JSONException e) {
            return L.t("Não consegui falar com o Gemini. Verifique a internet da TV.");
        }
    }

    /** open: where the request is kept while it lasts, for cut(); null for one nobody stops. */
    private static JSONObject call(java.util.Set<HttpURLConnection> open, java.util.function.BooleanSupplier stopped, Company company, String url, String key, String body)
            throws IOException, JSONException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        if (open != null) open.add(c);
        try {
            // Asked after it was added: whoever stops the question either finds it there or is seen here.
            if (stopped != null && stopped.getAsBoolean()) throw new IOException("cancelada");
            c.setConnectTimeout(body == null ? 4_000 : 15_000);
            c.setReadTimeout(body == null ? 4_000 : 40_000);
            c.setInstanceFollowRedirects(false);
            if (company.google()) c.setRequestProperty("x-goog-api-key", key);
            else c.setRequestProperty("Authorization", "Bearer " + key);
            if (body != null) {
                byte[] out = body.getBytes(StandardCharsets.UTF_8);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", "application/json");
                c.setFixedLengthStreamingMode(out.length);
                c.getOutputStream().write(out);
            }
            int status = c.getResponseCode();
            String text = read(status < 400 ? c.getInputStream() : c.getErrorStream());
            if (status != 200) throw new Refused(status, text);
            // Read to the end and not disconnected: the connection is used again for the next request.
            return new JSONObject(text);
        } catch (IOException e) {
            if (!(e instanceof Refused)) c.disconnect();
            throw e;
        } finally {
            if (open != null) open.remove(c);
        }
    }

    private static String read(InputStream in) throws IOException {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static final class Refused extends IOException {
        final int status;
        final String body;

        Refused(int status, String body) {
            super("HTTP " + status);
            this.status = status;
            this.body = body;
        }

        /** Google refuses a bad key with 400 too; for the others that is about the model, as one that takes no tools. */
        boolean otherModelMayWork(Company company) { return status == 429 && !broke() || status == 404 || status >= 500 || !company.google() && (status == 400 || status == 410 || status == 422); }

        private boolean broke() { return status == 402 || body.contains("insufficient_quota"); }

        /** Free quotas come back at midnight in California; a per-minute one, in a minute. */
        long restMs() {
            if (status == 404) return 24 * 60 * MINUTE;
            if (status != 429 || !body.contains("PerDay")) return MINUTE;
            java.time.ZonedDateTime now = java.time.ZonedDateTime.now(java.time.ZoneId.of("America/Los_Angeles"));
            return java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.getZone())).toMillis();
        }

        String sentence(Company company) {
            if (!company.google() && broke()) return L.t("A conta na %1$s está sem crédito. Escolha outra empresa ou outro modelo nas configurações do agente.", company.name);
            return company.in(words(!company.google() && status == 403 ? 401 : status));
        }

        private String words(int status) {
            if (status == 401 || body.contains("API_KEY_INVALID")) {
                return L.t("A chave do Gemini não foi aceita. Se ela é nova, espere um minuto; senão, envie outra pelo computador.");
            }
            if (status == 404) return L.t("O Google não oferece mais este modelo. Escolha outro nas configurações do agente.");
            if (status == 403) return L.t("Esta chave do Gemini não tem permissão para usar o modelo.");
            if (status == 429) {
                return body.contains("PerDay") ? L.t("A cota grátis de hoje acabou. Ela volta de madrugada.")
                        : L.t("O Gemini atingiu o limite grátis. Tente de novo daqui a um minuto; se continuar, só amanhã.");
            }
            if (status >= 500) return L.t("O Gemini está com problema agora. Tente de novo daqui a pouco.");
            return L.t("O Gemini recusou o pedido (código %1$d). Comece um novo assunto e tente de novo.", status);
        }
    }
}
