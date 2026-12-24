package br.tv.agente;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Short spoken notes, kept only in this app's own storage. Understood and answered here: they go to Gemini only when the
 * person asks it something that makes it use the notes tool.
 */
final class Notes {
    static final String TOOL = "bilhetes", ADD = "anotar", READ = "ler", REMOVE = "tirar", CLEAR = "apagar_todos";
    static final int MOST = 8, LONGEST = 80;
    private static final String FILE = "bilhetes", KEY = "lista";

    private static final String MANY = "(?:bilhetes|lembretes|anotacoes)", ONE = "(?:bilhete|lembrete|anotacao)", ERASE = "(?:apaga|apague|apagar|"
            + "limpa|limpe|limpar|tira|tire|tirar|remove|remova|remover|risca|risque|riscar|exclui|exclua|excluir)";
    /** On the sentence as it was said, so the note keeps its accents. */
    private static final Pattern WRITE = Pattern.compile("(?iu)^(?:(?:por favor|ei|ol[aá]|oi)[\\s,.!:-]+)*(?:me )?(?:(?:anota|anote|anotar)(?: a[ií])?(?: que)?"
            + "|(?:(?:cria|crie|faz|fa[cç]a|escreve|escreva|deixa|deixe) )?(?:um |novo )*(?:bilhete|lembrete(?: de| para| pra)?))[\\s:,-]+(.+?)(?:[\\s,]+por favor)?[\\s.!]*$"),
            LIST = Pattern.compile("(?:(?:quais|que) (?:sao )?(?:(?:os|as|meus|minhas) )*" + MANY + "(?: (?:que )?(?:eu )?(?:tenho|tem|anotei))?"
                    + "|(?:le|leia|ler|mostra|mostre|ver|veja|fala|fale|diz|diga|lista|liste)(?: me)? (?:(?:os|as|meus|minhas) )*" + MANY
                    + "|(?:(?:os|as|meus|minhas) )*" + MANY + "|(?:o )?que (?:e que )?(?:eu )?(?:anotei|tenho anotado|esta anotado)|tem (?:algum |alguma )?" + ONE + ")"),
            WIPE = Pattern.compile(ERASE + " (?:(?:todos|todas|os|as|meus|minhas) )*" + MANY),
            NUMBERED = Pattern.compile(ERASE + " (?:o |a )?" + ONE + " (?:numero )?(.+)"),
            ABOUT = Pattern.compile(ERASE + " (?:o |a |esse |essa |meu |minha )?" + ONE + "(?: (?:(?:de|do|da|dos|das|sobre|para|pra|que) )?(?:(?:o|a|os|as) )?(.+))?"),
            // Only what the person did: "já vou comprar", "já estou no mercado" and "já acabou o café" do not end a note.
            DONE = Pattern.compile("(?:eu )?ja (?!(?:sei|hei|oi|ai|ali|aqui|vai|foi|sai|cai) )([a-z]+(?:ei|i|iz)) (.+)");
    /** "Me lembra de pagar a conta": for the AI, which has the timers and the notes. */
    private static final Pattern REMIND = Pattern.compile("(?iu)^(?:(?:por favor|ei|ol[aá]|oi)[\\s,.!:-]+)*(?:me (?:lembra|lembre|lembrar)|(?:lembra|lembre|lembrar)[ -]me) (?:de|que|para|pra) (.+?)(?:[\\s,]+por favor)?[\\s.!]*$"),
            /** The same in more words, on the plain sentence: what is asked to be told later, or kept. */
            TELL = Pattern.compile("(?:(?:por favor|ei|ola|oi) )*(?:me (?:lembra|lembre|lembrar|avisa|avise|avisar|chama|chame)|(?:lembra|lembre|lembrar|avisa|avise|avisar) me) (?:de|do|da|dos|das|que|para|pra|em|daqui|dentro) .+|(?:.+ )?lembretes?(?: .+)?");
    private static final List<String> SMALL = Arrays.asList("o", "a", "os", "as", "um", "uma", "de", "do", "da", "dos", "das", "e", "no", "na", "nos", "nas",
            "para", "pra", "pro", "com", "em", "ao", "que", "meu", "minha", "sobre");

    private Notes() { }

    /** s is the question as {@link Shortcuts#plain} leaves it. Null when it is not about the notes. */
    static Shortcuts.Command asked(String question, String s, List<String> notes) {
        if (LIST.matcher(s).matches()) return command(READ, "");
        if (WIPE.matcher(s).matches()) return command(CLEAR, "");
        Matcher m = NUMBERED.matcher(s);
        if (m.matches() && Countdown.number(m.group(1)) > 0) return command(REMOVE, String.valueOf(Countdown.number(m.group(1))));
        m = ABOUT.matcher(s);
        if (m.matches()) return command(REMOVE, m.group(1) == null ? "" : m.group(1));
        // "Já comprei café" is also something people just say: only when a note is about that.
        m = DONE.matcher(s);
        if (m.matches() && !question.trim().endsWith("?") && s.split(" ").length <= 8 && !matches(notes, m.group(2)).isEmpty()) return command(REMOVE, m.group(2));
        return write(question, s);
    }

    private static Shortcuts.Command write(String question, String s) {
        Matcher m = WRITE.matcher(question.trim());
        if (!m.matches() || question.trim().endsWith("?")) return null;
        String text = m.group(1).trim(), p = " " + Shortcuts.plain(text) + " ";
        // Appointments, timers and questions belong to others.
        return others(p) || later(p) ? null : command(ADD, text);
    }

    private static boolean others(String p) {
        return p.trim().isEmpty() || p.matches(" (?:ai|isso|isto|ai isso|uma coisa|algo) ") || p.matches(" (?:na |no |em )?(?:minha |meu )?(?:agenda|calendario) .*") || p.matches(".* (?:na|no) (?:minha |meu )?(?:agenda|calendario) ")
                || p.matches(" (?:qual|quais|quanto|quantos|quem|quando|onde|como|por que|porque|o que) .*");
    }

    private static boolean later(String p) {
        return p.matches(".* (?:em|daqui a|daqui|dentro de) (?:\\d+|[a-z]+(?: e [a-z]+)?) (?:min|minutos?|horas?)(?: .*)?") || p.matches(" (?:em|daqui a|daqui) meia hora .*");
    }

    /** A note with a time in it, which the AI turns into a timer. Without a key there is no AI, and it is better kept than lost. */
    static Shortcuts.Command timed(String question) {
        String text = null;
        if (!L.pt()) {
            if (Phrases.later(question)) text = Phrases.noted(question);
        } else {
            Matcher m = WRITE.matcher(question.trim());
            if (!m.matches()) m = REMIND.matcher(question.trim());
            if (m.matches()) text = m.group(1).trim();
            String p = text == null ? "" : " " + Shortcuts.plain(text) + " ";
            if (others(p) || !later(p)) text = null;
        }
        return text == null ? null : command(ADD, text);
    }

    /** What the person asks to keep or to be reminded of is theirs: it is never looked up on the internet. */
    static boolean own(String question) {
        if (!L.pt()) return Phrases.mine(question) || Phrases.later(question) || Phrases.noted(question) != null;
        return WRITE.matcher(question.trim()).matches() || TELL.matcher(Shortcuts.plain(question)).matches()
                || (" " + Shortcuts.plain(question) + " ").matches(".* (?:me (?:lembra|lembre|lembrar|lembrasse|lembrava)|(?:lembra|lembre|lembrar) me|nao (?:me deix(?:a|e|ar|em)|deix(?:a|e) eu) esquecer) .*");
    }

    private static Shortcuts.Command command(String what, String text) {
        return new Shortcuts.Command(TOOL, Map.of("acao", what, "texto", text), "");
    }

    /** The places of the notes that have every word that matters in what was said. */
    static List<Integer> matches(List<String> notes, String about) {
        List<Integer> out = new ArrayList<>();
        List<String> wanted = words(about);
        if (wanted.isEmpty()) return out;
        for (int i = 0; i < notes.size(); i++) if (words(notes.get(i)).containsAll(wanted)) out.add(i);
        return out;
    }

    /** Without the small words, and with "ovos" as "ovo". */
    private static List<String> words(String s) {
        List<String> out = new ArrayList<>();
        for (String w : Shortcuts.plain(s).split(" ")) {
            if (!w.isEmpty() && !SMALL.contains(w)) out.add(w.length() > 3 && w.endsWith("s") ? w.substring(0, w.length() - 1) : w);
        }
        return out;
    }

    /** Changes notes and says what happened; the text is never empty. */
    static String apply(List<String> notes, String what, String text) {
        String clean = text.replaceAll("\\s+", " ").trim();
        switch (what) {
            case ADD:
                if (clean.isEmpty()) return L.t("Diga o que é para anotar.");
                if (clean.length() > LONGEST) return L.t("Esse bilhete ficou longo demais. O limite é de %1$d letras.", LONGEST);
                for (String n : notes) if (Shortcuts.plain(n).equals(Shortcuts.plain(clean))) return L.t("Esse bilhete já está anotado.");
                if (notes.size() >= MOST) return L.t("Já há %1$d bilhetes. Tire um antes de anotar outro.", MOST);
                notes.add(clean);
                return L.t("Anotado: %1$s.", clean);
            case READ: {
                if (notes.isEmpty()) return L.t("Nenhum bilhete anotado.");
                StringBuilder out = new StringBuilder(!L.pt() ? L.t("Bilhetes") + ": " : notes.size() == 1 ? "1 bilhete: " : notes.size() + " bilhetes: ");
                for (int i = 0; i < notes.size(); i++) out.append(i > 0 ? "; " : "").append(notes.size() == 1 ? "" : (i + 1) + ", ").append(notes.get(i));
                return out.append('.').toString();
            }
            case REMOVE: {
                if (notes.isEmpty()) return L.t("Nenhum bilhete anotado.");
                if (clean.matches("\\d{1,3}")) {
                    int n = Integer.parseInt(clean);
                    return n < 1 || n > notes.size() ? L.t("Não há bilhete número %1$d.", n) : L.t("Tirei o bilhete: %1$s.", notes.remove(n - 1));
                }
                if (clean.isEmpty()) return notes.size() == 1 ? L.t("Tirei o bilhete: %1$s.", notes.remove(0)) : L.t("Qual deles? Diga, por exemplo: tira o bilhete 2.");
                List<Integer> found = matches(notes, clean);
                if (found.isEmpty()) return L.t("Não achei um bilhete sobre %1$s.", clean);
                if (found.size() == 1) return L.t("Tirei o bilhete: %1$s.", notes.remove((int) found.get(0)));
                StringBuilder out = new StringBuilder(L.t("Mais de um bilhete fala disso, então não tirei nenhum: "));
                for (int i = 0; i < found.size(); i++) out.append(i > 0 ? "; " : "").append(found.get(i) + 1).append(", ").append(notes.get(found.get(i)));
                return out.append(L.t(". Diga o número: tira o bilhete %1$d.", found.get(0) + 1)).toString();
            }
            case CLEAR:
                if (notes.isEmpty()) return L.t("Nenhum bilhete anotado.");
                notes.clear();
                return L.t("Apaguei todos os bilhetes.");
            default:
                throw new IllegalArgumentException("ação desconhecida");
        }
    }

    /** The question before erasing everything; null when there is nothing to ask. */
    static String confirm(List<String> notes) {
        return notes.isEmpty() ? null : (!L.pt() ? L.t("Apagar todos os bilhetes?") : notes.size() == 1 ? "Apagar o único bilhete?" : "Apagar os " + notes.size() + " bilhetes?")
                + L.t(" Aperte OK em Apagar, ou no microfone e diga sim.");
    }

    static boolean yes(String s) {
        if (!L.pt()) return Phrases.yes(s);
        return s.matches("(?:sim|isso|claro|confirmo|confirma|pode|pode sim|pode apagar|sim pode|sim pode apagar|sim apaga|apaga|apague|apagar|apaga tudo)(?: por favor)?");
    }

    static synchronized List<String> load(Context c) {
        List<String> out = new ArrayList<>();
        for (String n : prefs(c).getString(KEY, "").split("\n")) if (!n.isEmpty()) out.add(n);
        return out;
    }

    static synchronized String run(Context c, String what, String text) {
        List<String> notes = load(c), before = new ArrayList<>(notes);
        String said = apply(notes, what, text);
        if (!notes.equals(before)) {
            prefs(c).edit().putString(KEY, String.join("\n", notes)).apply();
            c.getContentResolver().notifyChange(AgendaProvider.CHANGED, null);
        }
        return said;
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }
}
