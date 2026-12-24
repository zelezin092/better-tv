package br.tv.agente;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;

/** Turns a request to Gemini into one in OpenAI's format, and the answer back, so that the conversation is written once. */
final class OpenAi {
    private OpenAi() { }

    /** The model's message as it came. It goes back inside the turn: some want their thoughts returned. */
    private static final String AS_IT_CAME = "_original";

    /** extras: what only some models take, left out when one refuses the request. */
    static String request(String gemini, String model, String tokens, JSONObject extras) throws JSONException {
        JSONObject g = new JSONObject(gemini), out = new JSONObject().put("model", model);
        JSONArray messages = new JSONArray().put(new JSONObject().put("role", "system")
                .put("content", g.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text")));
        JSONArray contents = g.getJSONArray("contents");
        for (int i = 0; i < contents.length(); i++) {
            JSONObject content = contents.getJSONObject(i);
            if (content.has(AS_IT_CAME)) {
                messages.put(content.getJSONObject(AS_IT_CAME));
                continue;
            }
            JSONArray parts = content.getJSONArray("parts");
            for (int p = 0; p < parts.length(); p++) {
                JSONObject part = parts.getJSONObject(p), result = part.optJSONObject("functionResponse");
                if (result == null) {
                    messages.put(new JSONObject().put("role", content.getString("role").equals("model") ? "assistant" : "user").put("content", part.getString("text")));
                } else {
                    JSONObject r = result.getJSONObject("response");
                    messages.put(new JSONObject().put("role", "tool").put("tool_call_id", result.getString("id"))
                            .put("content", r.has("output") ? r.getString("output") : r.optString("error")));
                }
            }
        }
        out.put("messages", messages);
        JSONArray tools = g.optJSONArray("tools");
        if (tools != null) {
            JSONArray declared = tools.getJSONObject(0).getJSONArray("functionDeclarations"), list = new JSONArray();
            for (int i = 0; i < declared.length(); i++) {
                JSONObject f = declared.getJSONObject(i), fields = f.optJSONObject("parametersJsonSchema");
                list.put(new JSONObject().put("type", "function").put("function", new JSONObject().put("name", f.getString("name"))
                        .put("description", f.getString("description"))
                        .put("parameters", fields != null ? fields : new JSONObject().put("type", "object").put("properties", new JSONObject()))));
            }
            out.put("tools", list);
        }
        out.put(tokens, g.getJSONObject("generationConfig").getInt("maxOutputTokens"));
        if (extras != null) {
            for (Iterator<String> k = extras.keys(); k.hasNext(); ) {
                String name = k.next();
                out.put(name, extras.get(name));
            }
            if (g.getJSONObject("generationConfig").has("responseMimeType")) out.put("response_format", new JSONObject().put("type", "json_object"));
        }
        return out.toString();
    }

    static JSONObject reply(JSONObject answer) throws JSONException {
        JSONArray choices = answer.optJSONArray("choices");
        JSONObject choice = choices == null ? null : choices.optJSONObject(0), message = choice == null ? null : choice.optJSONObject("message");
        if (message == null) throw new JSONException("resposta sem mensagem");
        JSONArray parts = new JSONArray();
        String text = words(message.opt("content"));
        if (!text.isEmpty()) parts.put(new JSONObject().put("text", text));
        JSONArray calls = message.optJSONArray("tool_calls");
        // Only what every company takes back, and the thoughts under the two names they have.
        JSONObject original = new JSONObject().put("role", "assistant").put("content", message.isNull("content") ? "" : message.get("content"));
        for (String thoughts : new String[] {"reasoning_content", "reasoning_details"}) if (!message.isNull(thoughts)) original.put(thoughts, message.get(thoughts));
        for (int i = 0; calls != null && i < calls.length(); i++) {
            JSONObject call = calls.getJSONObject(i), f = call.getJSONObject("function");
            if (call.optString("id").isEmpty() || call.isNull("id")) call.put("id", "chamada" + i);
            Object given = f.opt("arguments");
            String args = given == null || given == JSONObject.NULL ? "" : given.toString().trim();
            parts.put(new JSONObject().put("functionCall", new JSONObject().put("name", f.getString("name")).put("id", call.getString("id"))
                    .put("args", args.isEmpty() ? new JSONObject() : new JSONObject(args))));
        }
        if (calls != null && calls.length() > 0) original.put("tool_calls", calls);
        JSONObject content = new JSONObject().put("role", "model").put("parts", parts).put(AS_IT_CAME, original);
        String why = choice.optString("finish_reason");
        return new JSONObject().put("candidates", new JSONArray().put(new JSONObject().put("content", content)
                .put("finishReason", why.equals("length") ? "MAX_TOKENS" : why.equals("content_filter") ? "SAFETY" : "STOP")));
    }

    /** What is to be said: a text or a list of pieces, without what the model wrote while thinking. */
    private static String words(Object content) {
        StringBuilder all = new StringBuilder();
        if (content instanceof String) all.append((String) content);
        else if (content instanceof JSONArray) {
            JSONArray pieces = (JSONArray) content;
            for (int i = 0; i < pieces.length(); i++) {
                JSONObject piece = pieces.optJSONObject(i);
                if (piece != null && piece.optString("type").equals("text")) all.append(piece.optString("text"));
            }
        }
        String s = all.toString();
        int end = s.lastIndexOf("</think>");
        return (end >= 0 ? s.substring(end + 8) : s.replaceFirst("(?s)^\\s*<think>.*", "")).trim();
    }
}
