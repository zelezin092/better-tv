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
    /** "Me lembra de pagar a conta em 10 minutos": for the AI, which has the timers. */
    private static final Pattern REMIND = Pattern.compile("(?iu)^(?:(?:por favor|ei|ol[aá]|oi)[\\s,.!:-]+)*(?:me (?:lembra|lembre|lembrar)|(?:lembra|lembre|lembrar)[ -]me) (?:de|que|para|pra) (.+?)(?:[\\s,]+por favor)?[\\s.!]*$"),
            /** The same in more words, on the plain sentence: what is asked to be told later, or kept. */
            TELL = Pattern.compile("(?:(?:por favor|ei|ola|oi) )*(?:me (?:lembra|lembre|lembrar|avisa|avise|avisar|chama|chame)|(?:lembra|lembre|lembrar|avisa|avise|avisar) me) (?:de|do|da|dos|das|que|para|pra|em|daqui|dentro) .+|(?:.+ )?lembretes?(?: .+)?");
    /** Asked in any of these ways, something to do is a note like any other, but only when no time is told: then it is for the AI. */
    private static final Pattern PLAINLY = Pattern.compile("(?iu)^(?:(?:por favor|ei|ol[aá]|oi)[\\s,.!:-]+)*(?:(?:(?:voc[eê] )?(?:pode|poderia|consegue) )?me (?:lembra|lembre|lembrar)|(?:lembra|lembre|lembrar)[ -]me|n[aã]o (?:me deix(?:a|e|ar|em)|deix(?:a|e) eu) esquecer)"
                    + " (?:de|para|pra|que (?:eu )?(?:preciso|devo|tenho (?:que|de))) (.+?)(?:[\\s,]+por favor)?[\\s.!?]*$"),
            /** "Comprar pão", "não esquecer a chave": it starts with what is to be done. */
            TO_DO = Pattern.compile(" (?:(?:eu|nao|me|nos|se) )*(?!(?:lugar|bar|mar|ar|par|celular|mulher|colher|acucar|qualquer|familiar|solar|popular|neymar|omar|oscar|cesar|edgar|osmar|gilmar|valdir|jair|vladimir|javier|xavier|victor|walter|wagner|ester|jennifer|roger|peter) )(?:[a-z]*[aei]r|por|propor|compor|repor) .*"),
            /** "Me lembra de Neymar gols": a name with the ending of a verb. */
            NAME = Pattern.compile("(?:(?:[Ee]u|[Nn][aã]o|[Mm]e|[Nn]os|[Ss]e)\\s+)*\\p{Lu}.*"),
            TIME = Pattern.compile(".* (?:amanha|hoje|ontem|manha|tarde|noite|madrugada|meio dia|meia noite|cedo|agora|ja|jaja|logo|breve|depois|antes|daqui|durante|natal|pascoa|carnaval|reveillon|ano novo|aniversario|feriado|ferias|meia|instante|pouco|fim|final|inicio|comeco|intervalo|ao [a-z]+[aei]r|dentro|quando|enquanto|assim que|se|ate|sempre|cada|tod[ao]s?|diariamente|proxim[ao]s?|minutos?|min|horas?|dias?|semanas?|mes|meses|anos?"
                    + "|segunda|terca|quarta|quinta|sexta|sabado|domingo|feira|janeiro|fevereiro|marco|abril|maio|junho|julho|agosto|setembro|outubro|novembro|dezembro|no (?:almoco|jantar|intervalo)"
                    + "|(?:a|as|pra|pela|pelas|umas) uma|por volta|perto das?|segundos?|apos|momentos?|instantes|imediatamente|cedinho|amanhecer|anoitecer|entardecer|por do sol|primeir[ao]|terceir[ao]"
                    // Any number: an hour, a day, how long. Not "um" and "uma", which are "a" as well, nor "quarto", a bedroom.
                    + "|duas|dois|tres|quatro|cinco|seis|sete|oito|nove|dez|onze|doze|treze|quatorze|catorze|quinze|dezesseis|dezasseis|dezessete|dezassete|dezoito|dezenove|dezanove|vinte|trinta|quarenta|cinquenta|sessenta|setenta|oitenta|noventa|cem|cento|mil|duzia) .*");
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
        Shortcuts.Command c = write(question, s);
        return c != null ? c : remind(question);
    }

    /** "Me lembra de comprar leite". A question ("me lembra quem ganhou") or something with a time stays for the AI. */
    private static Shortcuts.Command remind(String question) {
        Matcher m = PLAINLY.matcher(question.trim());
        if (!m.matches()) return null;
        String text = m.group(1).trim(), p = " " + Shortcuts.plain(text) + " ";
        return !TO_DO.matcher(p).matches() || TIME.matcher(p).matches() || Phrases.DIGIT.matcher(text).find() || NAME.matcher(text).matches() || others(p) || later(p) ? null : command(ADD, text);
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

    /** The sentence kept as a note is a reminder, and not only something to write down. */
    static boolean reminded(String question) {
        if (!L.pt()) return Phrases.reminded(question);
        Matcher m = WRITE.matcher(question.trim());
        // "Anota um lembrete: comprar pão" asks for one as well, but not "anota que o Zé me lembra de tudo".
        return m.matches() ? Shortcuts.plain(question.trim().substring(0, m.start(1))).contains("lembrete")
                || Shortcuts.plain(m.group(1)).matches("(?:(?:um|o|outro|mais|novo|para|pra|eu|e) )*(?:lembretes?|me (?:lembra|lembre|lembrar|avisa|avise|avisar)|(?:lembra|lembre|lembrar|avisa|avise|avisar) me|nao (?:me deix(?:a|e|es|ar|em)|deix(?:a|e) eu) esquecer|(?:para|pra) (?:(?:eu|mim|(?:a )?gente) )?(?:nao )?(?:me )?(?:lembrar|esquecer))(?: .*)?|.+ (?:para|pra) (?:(?:eu|mim|(?:a )?gente) )?nao (?:me )?esquecer") : PLAINLY.matcher(question.trim()).matches() || REMIND.matcher(question.trim()).matches();
    }

    /**
     * What is said after a sentence was kept here. A note never warns, and who asked to be reminded must know it, whatever
     * the time was called. noKey is why there was no timer; null when there is a key.
     */
    static String answer(String said, String question, String text, String noKey) {
        return said + (kept(said, text) && reminded(question) ? " " + noWarning() : "")
                + (noKey != null && timed(question) != null ? " " + noKey : "");
    }

    static boolean kept(String said, String text) {
        return said.equals(L.t("Anotado: %1$s.", text.replaceAll("\\s+", " ").trim())) || said.equals(L.t("Esse bilhete já está anotado."));
    }

    private static String noWarning() { return L.t("A TV não vai avisar: isso só fica escrito na tela inicial."); }

    /** What the tools did, told without the AI because it did not come back. With a note in it, nobody knows if a reminder was asked for, so it is said, once. */
    static String alone(String done, boolean noted) { return done != null && noted ? done + " " + noWarning() : done; }

    /** What the person asks to keep or to be reminded of is theirs: it is never looked up on the internet. */
    static boolean own(String question) {
        if (!L.pt()) return Phrases.mine(question) || Phrases.later(question) || Phrases.noted(question) != null || Phrases.reminder(question) != null;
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
