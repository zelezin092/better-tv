package br.tv.agente;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Who runs the model. Google has a format of its own; the others share the one OpenAI made, with small differences. */
final class Company {
    final String id, name;
    /** Asked with a key and answers 200 only when the key is good; null where only a real question tells. */
    final String check;
    final boolean free;
    /** What the models "auto" uses are called, best first. The list the company gives replaces the ones that are gone. */
    final String[] auto;
    private final String key, base, shown, tokens, quick, deep;

    private Company(String id, String name, String base, String check, String key, boolean free, String tokens, String shown,
                    String quick, String deep, String... auto) {
        this.id = id;
        this.name = name;
        this.base = base;
        this.check = check;
        this.key = key;
        this.free = free;
        this.tokens = tokens;
        this.shown = shown;
        this.quick = quick;
        this.deep = deep;
        this.auto = auto;
    }

    static final Company GOOGLE = new Company("gemini", "Gemini", Gemini.URL_BASE, null, "(AIza|AQ\\.)[A-Za-z0-9._-]{16,190}", true, "", ".*", "{}", "{}");
    private static final String LOW = "{\"reasoning_effort\":\"low\"}", MEDIUM = "{\"reasoning_effort\":\"medium\"}", NONE = "{\"reasoning_effort\":\"none\"}";

    /** Names of models and what each API takes: read in the companies' own pages on 2026-12-24. */
    static final Company[] ALL = {GOOGLE,
            new Company("nvidia", "NVIDIA", "https://integrate.api.nvidia.com/v1", null, "nvapi-[A-Za-z0-9_-]{20,190}", true, "max_tokens", ".*",
                    "{\"chat_template_kwargs\":{\"enable_thinking\":false}}", "{}",
                    "nvidia/nemotron-3.5-lightning-30b-a3b", "z-ai/glm-5.3-flash", "minimaxai/minimax-m3.1-flash", "qwen/qwen4-35b-a3b"),
            new Company("groq", "Groq", "https://api.groq.com/openai/v1", "/models", "gsk_[A-Za-z0-9]{20,190}", true, "max_completion_tokens", ".*",
                    LOW, MEDIUM, "openai/gpt-oss-120b", "openai/gpt-oss-20b", "qwen/qwen3.8-27b"),
            // Only what costs nothing is offered here: the rest of the list would spend the person's money.
            new Company("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "/key", "sk-or-[A-Za-z0-9_-]{20,190}", true, "max_tokens", ".*:free|openrouter/free",
                    "{\"reasoning\":{\"effort\":\"low\"}}", "{\"reasoning\":{\"effort\":\"medium\"}}",
                    "nvidia/nemotron-3.5-lightning:free", "google/gemma-4-31b-it:free", "openrouter/free"),
            new Company("cerebras", "Cerebras", "https://api.cerebras.ai/v1", "/models", "csk-[A-Za-z0-9_-]{20,190}", false, "max_completion_tokens", ".*",
                    LOW, MEDIUM, "gpt-oss-120b", "qwen-3.8-27b"),
            new Company("mistral", "Mistral", "https://api.mistral.ai/v1", "/models", "[A-Za-z0-9]{24,190}", false, "max_tokens", ".*-latest",
                    "{}", "{}", "mistral-small-latest", "mistral-medium-latest"),
            // With tools, this format only takes the models that can answer without thinking first.
            new Company("openai", "OpenAI", "https://api.openai.com/v1", "/models", "sk-(?!or-|ant-)[A-Za-z0-9_-]{20,250}", false, "max_completion_tokens", "gpt-[\\d.]+-(luna|terra)",
                    NONE, NONE, "gpt-6-luna", "gpt-6.1-terra"),
            new Company("deepseek", "DeepSeek", "https://api.deepseek.com", "/models", "sk-(?!or-|ant-|proj-)[A-Za-z0-9_-]{20,190}", false, "max_tokens", ".*",
                    "{\"thinking\":{\"type\":\"disabled\"}}", "{\"thinking\":{\"type\":\"enabled\"}}", "deepseek-flash", "deepseek-v4-pro"),
            new Company("xai", "xAI", "https://api.x.ai/v1", "/models", "xai-[A-Za-z0-9_-]{20,190}", false, "max_tokens", "grok-\\d.*",
                    LOW, MEDIUM, "grok-4.7", "grok-4.6")};

    /** What lists of models have besides those that talk. */
    private static final String NOT_CHAT = "(?i).*(embed|rerank|retriev|guard|safety|moderation|whisper|tts|voice|speech|transcri|audio|image|imagine|video|ocr"
            + "|clip|translate|topic-control|pii|riva|cosmos|starcoder|calibration|decision|decider|realtime|codex|bodybuilder).*";

    static Company of(String id) {
        for (Company c : ALL) if (c.id.equals(id)) return c;
        return GOOGLE;
    }

    private static SharedPreferences options(Context c) { return c.getSharedPreferences("opcoes", Context.MODE_PRIVATE); }

    static Company chosen(Context c) { return of(options(c).getString("empresa", GOOGLE.id)); }

    void choose(Context c) { options(c).edit().putString("empresa", id).commit(); }

    boolean google() { return this == GOOGLE; }

    boolean looksRight(String key) { return key.matches(this.key); }

    /** Each company keeps its own choice of model. Google's is where it has always been. */
    private String slot() { return google() ? "modelo" : "modelo_" + id; }

    String model(Context c) { return options(c).getString(slot(), Gemini.AUTO); }

    void setModel(Context c, String model) { options(c).edit().putString(slot(), model).commit(); }

    /** The models the company said it has, the last time it was asked; empty when it never was. */
    List<String> known(Context c) {
        String all = options(c).getString("lista_" + id, "");
        return all.isEmpty() ? new ArrayList<>() : new ArrayList<>(Arrays.asList(all.split("\n")));
    }

    /** Off the main thread. Keeps the old list when the company does not answer. */
    void refresh(Context c) {
        if (google()) return;
        try {
            List<String> all = talkers(Gemini.get(this, KeyVault.read(c, this), "/models"));
            if (!all.isEmpty()) options(c).edit().putString("lista_" + id, String.join("\n", all)).commit();
        } catch (Exception offline) {
            // The names in this file still work.
        }
    }

    /** The models that talk, in a list as the companies send it. */
    List<String> talkers(JSONObject answer) {
        List<String> out = new ArrayList<>();
        JSONArray data = answer.optJSONArray("data");
        for (int i = 0; data != null && i < data.length(); i++) {
            JSONObject m = data.optJSONObject(i);
            String name = m == null ? "" : m.optString("id");
            if (!name.isEmpty() && name.matches(shown) && !name.matches(NOT_CHAT) && !out.contains(name)) out.add(name);
        }
        Collections.sort(out);
        return out;
    }

    /** For "auto": the ones known to be good that still exist; when none does, the first quick ones of the list. */
    List<Gemini.Model> best(List<String> known) {
        if (google()) return Arrays.asList(Gemini.MODELS);
        List<Gemini.Model> out = new ArrayList<>();
        for (String a : auto) if (known.isEmpty() || known.contains(a)) out.add(entry(a));
        for (int pass = 0; pass < 2 && out.isEmpty(); pass++) {
            for (String k : known) if (out.size() < 3 && (pass == 1 || k.matches("(?i).*(flash|lightning|mini|small|fast|lite|instant|luna).*"))) out.add(entry(k));
        }
        return out;
    }

    Gemini.Model entry(String model) { return new Gemini.Model(model, name + " · " + brief(model), "", "", quick, deep); }

    static String brief(String model) { return model.substring(model.lastIndexOf('/') + 1).replace(":free", ""); }

    String url(String base) { return base == null ? this.base : base; }

    String tokens() { return tokens; }

    /** A sentence written about Gemini, said about this company. */
    String in(String sentence) {
        if (google()) return sentence;
        String s = sentence;
        if (L.pt()) s = s.replace("O Gemini", "A " + name).replace("o Gemini", "a " + name).replace("do Gemini", "da " + name).replace("O Google", "A " + name);
        return s.replace("Gemini", name).replace("Google", name);
    }
}
