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
 */
final class Phrases {
    private static final class Form {
        final String job;
        final Pattern pattern;

        Form(String job, String phrase) {
            this.job = job;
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
            if (f.job.equals("fresh") || f.job.equals("yes")) continue;
            Matcher m = f.pattern.matcher(s);
            if (!m.matches()) continue;
            Shortcuts.Command c = command(f.job, m.groupCount() == 0 ? "" : m.group(1).trim(), question, apps);
            if (c != null) return c;
        }
        return null;
    }

    static boolean yes(String question) {
        String s = plain(question);
        for (Form f : forms()) if (f.job.equals("yes") && f.pattern.matcher(s).matches()) return true;
        return false;
    }

    /** A word in it says that the answer changes with time. */
    static boolean fresh(String question) {
        String s = " " + plain(question) + " ";
        for (Form f : forms()) if (f.job.equals("fresh") && f.pattern.matcher(s).find()) return true;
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
