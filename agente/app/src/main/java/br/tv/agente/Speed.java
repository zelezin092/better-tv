package br.tv.agente;

import android.content.SharedPreferences;

/** How fast the agent talks: 1 is the voice's own pace. */
final class Speed {
    static final String KEY = "velocidade";
    /** The voice refuses more than 4000 letters at once. */
    private static final int MOST = 3500;
    static final float MIN = .5f, MAX = 2f;

    private Speed() { }

    static float of(SharedPreferences options) { return clean(options.getFloat(KEY, 1)); }

    static float step(float now, boolean faster) { return clean(now + (faster ? .1f : -.1f)); }

    /** On a tenth and inside the limits. */
    static float clean(float v) { return Math.max(MIN, Math.min(MAX, Math.round(v * 10) / 10f)); }

    /**
     * Where to cut an answer so its first piece is short and the voice starts sooner: each piece ends at punctuation,
     * where the voice pauses anyway. Joined, the pieces are the text.
     */
    static java.util.List<String> pieces(String text) {
        java.util.List<String> out = new java.util.ArrayList<>();
        java.util.regex.Matcher first = java.util.regex.Pattern.compile("^.{12,}?(?:[,;:.!?،؛؟]\\s+|[，。！？；：、])").matcher(text);
        if (first.find() && first.end() < text.length()) {
            out.add(text.substring(0, first.end()));
            out.addAll(Story.pieces(text.substring(first.end()), MOST));
        } else out.addAll(Story.pieces(text, MOST));
        return out;
    }

    static String label(float v) { return String.format(L.locale(), "%.1f×", v); }
}
