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
 * "sum" is what can be around a sum, and the four after it the words between its numbers, all for {@link Quick};
 * "remind" is other ways of asking for a note, taken only when nothing of "doubt", a time or a question, is in the sentence;
 * "reminder" is that noun, only for {@link #reminded}: in "mine" it would keep "the best reminder app" from being searched;
 * the last three are for {@link Look}: "surprise" is other ways of asking for the screensaver that is another one each time,
 * "named" the launcher's names for the others, and "please" what is said before or after a request and is no part of it.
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

    static final List<String> PIECES = List.of("fresh", "known", "later", "mine", "sum", "plus", "minus", "times", "over", "remind", "doubt", "reminder", "surprise", "named", "please");
    /** A digit of any script: most likely an hour or a day, which is for the AI. */
    static final Pattern DIGIT = Pattern.compile("\\p{N}");
    /** "Recuérdeme Javier Bardem": a name with the ending of a verb. */
    private static final Pattern NAME = Pattern.compile("^\\p{Lu}");
    private static final List<String> NAMED = List.of("es", "fr", "it", "ru");
    /**
     * Where the sentences of "remind" alone do not tell something to do from something to be told, as "remind me the name of
     * the actor", what the plain sentence needs as well: a verb in the place where the thing to do has it.
     */
    private static final Map<String, Pattern> TO_DO = Map.of(
            "fr", Pattern.compile(" (?:d|de|a) (?:(?:ne|pas|me|m|l|le|la|les|lui|leur|y|en|nous) )*(?!(?:hier|mer|fer|hiver|cancer|super|premier|dernier|papier|soir|devoir|cher|plaisir|avenir|souvenir|espoir|xavier|omar|olivier)(?: |$))(?:[a-z]+(?:er|ir)|(?:re)?(?:lire|dire|ecrire|faire|mettre|prendre|rendre|vendre|attendre|eteindre|repondre|boire|cuire|conduire|suivre))(?: |$)"),
            "it", Pattern.compile("(?:\\bdi )(?:(?:non|mi|ti|ci|lo|la|li|le) )*[a-z]+(?:are|ere|ire|rre|ar(?:e?l[oaie]|mi|ti|ci|gli)|er(?:l[oaie]|mi|ti|ci|gli)|ir(?:l[oaie]|mi|ti|ci|gli)|arsi|ersi|irsi)(?: |$)"),
            "ar", Pattern.compile("(?:^| )ب?[اأ]ن (?:لا )?[اأآ](?!ل)"),
            "es", Pattern.compile("(?:recordarme|recordar|recuerdeme|recuerdame|olvidar) (?!(?:lugar|mujer|ayer|azucar|bar|mar|celular|javier|omar|neymar|oscar|cesar|edgar|hector|victor|ester|walter|xavier|jennifer)(?: |$))[a-zñ]*[aei]r(?:me|te|se|lo|la|los|las|le|les)?(?: |$)"),
            "ru", Pattern.compile("(?:напомни|напомните|напомнить|забыть|мне|пожалуиста) (?!(?:мать|часть|путь|суть|роль|область|новость|новости|власть|смерть|жизнь|речь|дочь|ночь|вести|кости|гости|сети|дети|пути|сеть|кровь|повесть|память|очередь|площадь|скорость|стоимость|мощность|помощь|печь|вещь|честь|[а-я]+ость)(?: |$))[а-я]+(?:ть|ти|чь|ться|тись)(?: |$)"),
            "tr", Pattern.compile("m[ae][ym][ıi] (?:hatırlat|unutturma)"),
            "zh", Pattern.compile("(?:提醒我|忘了|忘记)(?:一下)?(?:买|交|打|给|吃|关(?!于)|带|拿|取|去|做|写|付|洗|倒|喝|浇|喂|寄|充)(?![的过了])"),
            "ja", Pattern.compile("[をにへ].*(?:[うくぐすつぬぶむ]|(?<![あいや])る)(?:ことを|のを|ように)(?:リマインド|思い出|忘れ)"),
            "ko", Pattern.compile("(?:는 (?:거|것|걸)|기) (?:잊지|까먹지) |[으하가사]라고 (?:알려|상기시켜|리마인드)|(?:사|하|가|먹|내|주|오|보|걸|끄|버리)기 (?:상기시켜|리마인드)"));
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
        String s = plain(question), polite = Look.polite(s);
        for (Form f : forms()) {
            if (PIECES.contains(f.job) || f.job.equals("yes")) continue;
            Matcher m = f.pattern.matcher(Look.JOBS.contains(f.job) ? polite : s);
            if (!m.matches() || f.that && WHAT.matcher(question).find()) continue;
            // "Remind me to take out the cake in 10 minutes" is for a timer, and a note never warns.
            if (f.job.equals("note") && later(question)) return null;
            Shortcuts.Command c = command(f.job, m.groupCount() == 0 ? "" : m.group(1).trim(), question, apps);
            if (c != null) return c;
        }
        String about = later(question) ? null : reminder(question);
        return about != null && !has("doubt", about) && !DIGIT.matcher(about).find() ? note(Notes.ADD, about) : Quick.sum(question);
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

    /** What to do in "can you remind me to *", with a time in it or not; null when it is not plainly something to do. */
    static String reminder(String question) {
        String s = plain(question);
        Pattern verb = TO_DO.get(L.code());
        if (verb != null && !verb.matcher(s).find()) return null;
        for (Form f : forms()) {
            Matcher m = f.pattern.matcher(s);
            if (f.job.equals("remind") && m.matches()) {
                // "Rappelle-moi d'appeler": one word as it is written, and two in the phrase.
                String apart = L.code().equals("fr") ? question.replaceFirst("(?iu)((?:moi|rappeler|oublier)\\s+d)['’](?=\\p{L})", "$1 ") : question;
                String own = Shortcuts.own(apart, m.group(1).trim());
                return NAMED.contains(L.code()) && NAME.matcher(own).find() ? null : own;
            }
        }
        return null;
    }

    /** The sentence kept as a note says "remind me" somewhere, and not only "write down", or writes down "a reminder": one warning too many does no harm. */
    static boolean reminded(String question) { return mine(question) || (noted(question) != null ? has("reminder", question) : reminder(question) != null); }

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
            case "scene": case "saver": return Look.scene(Look.polite(plain(question)), part);
            case "fireworks": return Look.command(Look.FIREWORKS, Look.polite(plain(question)), apps);
            case "fish": return Look.command(Look.FISH, Look.polite(plain(question)), apps);
            case "snake": return Look.command(Look.SNAKE, Look.polite(plain(question)), apps);
            case "wallpaper": return Look.command(Look.WALLPAPER, Look.polite(plain(question)), apps);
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
