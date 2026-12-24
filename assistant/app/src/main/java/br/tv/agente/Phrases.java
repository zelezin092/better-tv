package br.tv.agente;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The plain commands in the languages other than Portuguese, from assets/lingua/xx-frases.txt. Each line is a job and the
 * whole sentences for it: "youtube|search * on youtube". * is any text and # a number. What is not there goes to Gemini.
 * The lines of PIECES are not jobs: most are pieces to look for in a sentence, where a space at the start or the end counts;
 * "sum" is what can be around a sum, and the four after it the words between its numbers, all for {@link Quick}.
 */
final class Phrases {
    private static final class Form {
        final String job;
        final Pattern pattern;
        /** "anota que *", where the "que" is not part of the note. */
        final boolean that;

        Form(String job, String phrase) {
            this.job = job;
            that = phrase.endsWith(" que *");
            StringBuilder p = new StringBuilder();
            Matcher m = Pattern.compile("[*#]|[^*#]+").matcher(phrase);
            while (m.find()) {
                String s = m.group();
                if (s.equals("*")) p.append("(.+)");
                else if (s.equals("#")) p.append("(\\d{1,3})");
                // The space beside a gap counts: "note *" is not "notebook".
                else p.append(s.startsWith(" ") ? " " : " ?").append(Pattern.quote(plain(s))).append(s.endsWith(" ") ? " " : " ?");
            }
            pattern = Pattern.compile(p.toString());
        }
    }

    static final List<String> PIECES = List.of("fresh", "known", "later", "mine", "sum", "plus", "minus", "times", "over");
    /** "Anota qué día viene": without its accent it would look like "anota que". */
    private static final Pattern WHAT = Pattern.compile("(?iu)^\\P{L}*\\p{L}+\\s+qué(?!\\p{L})");
    private static List<String> from = List.of();
    private static List<Form> forms = List.of();

    private Phrases() { }

    /** Small letters, digits and single spaces, without the accents of the Latin letters; the marks of the others stay. */
    static String plain(String s) {
        String apart = Normalizer.normalize(s, Normalizer.Form.NFKD).replaceAll("[\\u0300-\\u036f\\u064b-\\u065f]", "");
        return Normalizer.normalize(apart, Normalizer.Form.NFC).toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{Nd}+]+", " ").trim();
    }

    private static synchronized List<Form> forms() {
        List<String> now = L.phrases();
        if (now != from) {
            List<Form> out = new ArrayList<>();
            for (String line : now) {
                String[] all = line.split("\\|");
                // The longest first: "search for * on youtube" before "search * on youtube", which would look for "for cats".
                java.util.Arrays.sort(all, 1, all.length, java.util.Comparator.comparing(String::length).reversed());
                for (int i = 1; i < all.length; i++) out.add(new Form(all[0], all[i]));
            }
            forms = out;
            from = now;
        }
        return forms;
    }

    /** What the sentence asks for, or null when it is for Gemini. */
    static Shortcuts.Command of(String question, String apps) {
        String s = plain(question);
        for (Form f : forms()) {
            if (PIECES.contains(f.job) || f.job.equals("yes")) continue;
            Matcher m = f.pattern.matcher(s);
            if (!m.matches() || f.that && WHAT.matcher(question).find()) continue;
            // "Remind me to take out the cake in 10 minutes" is for a timer, and a note never warns.
            if (f.job.equals("note") && later(question)) return null;
            Shortcuts.Command c = command(f.job, m.groupCount() == 0 ? "" : m.group(1).trim(), question, apps);
            if (c != null) return c;
        }
        return Quick.sum(question);
    }

    /** What is around a sum, with a 1 in its place. */
    static boolean sum(String around) {
        for (Form f : forms()) {
            Matcher m = f.job.equals("sum") ? f.pattern.matcher(around) : null;
            // Only the 1: "what is minus 5 plus 3" is another sum.
            if (m != null && m.matches() && m.group(1).trim().equals("1")) return true;
        }
        return false;
    }

    /** The words of one of the lists, as {@link #plain} leaves them. */
    static List<String> words(String job) {
        List<String> out = new ArrayList<>();
        for (String line : L.phrases()) {
            String[] all = line.split("\\|");
            if (all[0].equals(job)) for (int i = 1; i < all.length; i++) out.add(plain(all[i]));
        }
        return out;
    }

    /** What the sentence asks to write down, with a time in it or not; null when it is not a note. */
    static String noted(String question) {
        String s = plain(question);
        for (Form f : forms()) {
            Matcher m = f.pattern.matcher(s);
            if (f.job.equals("note") && m.matches() && !(f.that && WHAT.matcher(question).find())) return Shortcuts.own(question, m.group(1).trim());
        }
        return null;
    }

    static boolean yes(String question) {
        String s = plain(question);
        for (Form f : forms()) if (f.job.equals("yes") && f.pattern.matcher(s).matches()) return true;
        return false;
    }

    /** A word in it says that the answer changes with time. */
    static boolean fresh(String question) { return has("fresh", question); }

    /** The weather, the hour or the day, which this TV knows without a search. */
    static boolean known(String question) { return has("known", question); }

    /** "In 10 minutes", "in half an hour". */
    static boolean later(String question) { return has("later", question); }

    /** "Remind me", wherever it is in the sentence. */
    static boolean mine(String question) { return has("mine", question); }

    private static boolean has(String job, String question) {
        String s = " " + plain(question) + " ";
        for (Form f : forms()) if (f.job.equals(job) && f.pattern.matcher(s).find()) return true;
        return false;
    }

    private static Shortcuts.Command command(String job, String part, String question, String apps) {
        String own = part.isEmpty() ? "" : Shortcuts.own(question, part);
        switch (job) {
            case "up": return new Shortcuts.Command("volume", "acao", "aumentar", L.t("Volume aumentado."));
            case "down": return new Shortcuts.Command("volume", "acao", "diminuir", L.t("Volume diminuído."));
            case "mute": return new Shortcuts.Command("volume", "acao", "mudo", L.t("Sem som."));
            case "unmute": return new Shortcuts.Command("volume", "acao", "tirar_do_mudo", L.t("Som ligado."));
            case "pause": return new Shortcuts.Command("reproducao", "acao", "pausar", L.t("Pausado."));
            case "play": return new Shortcuts.Command("reproducao", "acao", "tocar", L.t("Continuando."));
            case "next": return new Shortcuts.Command("reproducao", "acao", "proximo", L.t("Próximo."));
            case "prev": return new Shortcuts.Command("reproducao", "acao", "anterior", L.t("Anterior."));
            case "today": return new Shortcuts.Command(Agenda.TOOL, "quando", "hoje", "");
            case "tomorrow": return new Shortcuts.Command(Agenda.TOOL, "quando", "amanha", "");
            case "week": return new Shortcuts.Command(Agenda.TOOL, "quando", "semana", "");
            case "nextweek": return new Shortcuts.Command(Agenda.TOOL, "quando", Agenda.NEXT, "");
            case "time": return Quick.command(Quick.TIME);
            case "date": return Quick.command(Quick.DATE);
            case "weather": return Quick.command(Quick.WEATHER);
            case "forecast": return Quick.command(Quick.FORECAST);
            case "rain": return Quick.command(Quick.RAIN);
            case "rainnext": return Quick.command(Quick.RAIN_NEXT);
            case "coin": return Quick.command(Quick.COIN);
            case "dice": return Quick.command(Quick.DICE);
            case "warn": return timer(Countdown.WARN, part);
            case "off": return timer(Countdown.OFF, part);
            case "left": return timer(Countdown.LEFT, "0");
            case "cancel": return timer(Countdown.CANCEL, "0");
            case "notes": return note(Notes.READ, "");
            case "wipe": return note(Notes.CLEAR, "");
            case "remove": return note(Notes.REMOVE, part);
            case "note": return note(Notes.ADD, own);
            case "quiz": return new Shortcuts.Command(Quiz.TOOL, "tema", own.isEmpty() ? L.t(Quiz.ANY) : own, L.t("Preparando o desafio."));
            case "story": return new Shortcuts.Command(Story.TOOL, "tema", own.isEmpty() ? L.t("qualquer assunto") : own, L.t("Apagando as luzes."));
            case "luck": return new Shortcuts.Command(Luck.TOOL, Map.of(), L.t("Procurando um canal."));
            case "youtube": return new Shortcuts.Command("buscar_no_youtube", "busca", own, L.t("Procurando no YouTube."));
            case "settings": return new Shortcuts.Command("abrir_configuracoes", "tela", "tv", L.t("Abrindo as configurações."));
            case "open": return Shortcuts.app(part, apps);
            default: return null;
        }
    }

    private static Shortcuts.Command timer(String what, String minutes) {
        return new Shortcuts.Command(Countdown.TOOL, Map.of("acao", what, "minutos", minutes), "");
    }

    private static Shortcuts.Command note(String what, String text) {
        return new Shortcuts.Command(Notes.TOOL, Map.of("acao", what, "texto", text), "");
    }
}
