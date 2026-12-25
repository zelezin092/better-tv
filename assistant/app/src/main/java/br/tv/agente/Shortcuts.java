package br.tv.agente;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Plain commands the TV understands by itself, with no AI, no internet and no quota. The whole sentence has to
 * match: anything longer or unclear returns null and goes to the AI.
 */
final class Shortcuts {
    static final class Command {
        final String tool, shown;
        final Map<String, String> input;

        Command(String tool, String field, String value, String shown) {
            this(tool, Map.of(field, value), shown);
        }

        Command(String tool, Map<String, String> input, String shown) {
            this.tool = tool;
            this.input = input;
            this.shown = shown;
        }
    }

    private static final String SOUND = "(?: (?:o |a )?(?:volume|som)(?: da (?:tv|televisao))?)";
    private static final String MEDIA = "(?: (?:o |a )?(?:video|filme|musica|serie|episodio))";
    private static final Pattern OPEN = Pattern.compile(
            "(?:abre|abra|abrir|abri|inicia|iniciar|entra n|entrar n|vai pr)(?:o|a|os|as)?(?: (?:o|a|os|as|app|aplicativo|do|da))* (.+)");
    private static final Pattern YOUTUBE = Pattern.compile(
            "(?:procura|procure|procurar|busca|busque|buscar|pesquisa|pesquise|pesquisar)(?: por)? (.+) no youtube");

    private Shortcuts() { }

    static String plain(String s) {
        if (!L.pt()) return Phrases.plain(s);
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9+]+", " ").trim();
    }

    /** apps has one "name = package" per line, as TvTools.apps gives it. */
    static Command of(String question, String apps) { return of(question, apps, java.util.List.of()); }

    /** The piece of the question that reads like part, which is plain, in the person's own spelling. */
    static String own(String question, String part) {
        String[] words = question.trim().split("\\s+");
        int many = part.split(" ").length;
        for (int from = 0; from < words.length; from++) {
            for (int to = Math.min(words.length, from + many); to > from; to--) {
                String s = String.join(" ", java.util.Arrays.asList(words).subList(from, to));
                if (plain(s).equals(part)) return s.replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N}+]+$", "");
            }
        }
        return part;
    }

    /** key: whether there is an AI for what is not understood here. */
    static Command of(String question, String apps, java.util.List<String> notes, boolean key) {
        Command c = of(question, apps, notes);
        return c != null || key ? c : Notes.timed(question);
    }

    /** notes are the person's own, for "já comprei café". */
    static Command of(String question, String apps, java.util.List<String> notes) {
        if (!L.pt()) return Phrases.of(question, apps);
        String s = plain(question).replaceAll("^(?:(?:por favor|ei|ola|oi) )+", "").replaceAll("(?: por favor)+$", "");
        String when = Agenda.asked(question);
        if (when != null) return new Command(Agenda.TOOL, "quando", when, "");
        Command timer = Countdown.asked(s);
        if (timer != null) return timer;
        Command more = Notes.asked(question, s, notes);
        if (more == null) more = Quiz.asked(question, s);
        if (more == null) more = Story.asked(question, s);
        if (more == null) more = Luck.asked(s);
        if (more == null) more = Quick.asked(question, s);
        if (more == null) more = Look.asked(s, apps);
        if (more != null) return more;
        if (s.matches("(?:aumenta|aumente|aumentar|sobe|suba|subir)" + SOUND + "|mais alto|volume mais alto")) {
            return new Command("volume", "acao", "aumentar", "Volume aumentado.");
        }
        if (s.matches("(?:abaixa|abaixe|abaixar|baixa|baixe|baixar|diminui|diminua|diminuir)" + SOUND
                + "|mais baixo|volume mais baixo")) {
            return new Command("volume", "acao", "diminuir", "Volume diminuído.");
        }
        if (s.matches("(?:tira|tire|tirar|desliga|desligue|corta)" + SOUND + "|mudo|(?:coloca|bota|poe|deixa)(?: a tv)? no mudo|silencia|silenciar")) {
            return new Command("volume", "acao", "mudo", "Sem som.");
        }
        if (s.matches("(?:tira|tire|tirar|sai|sair) do mudo|(?:liga|ligue|volta)" + SOUND)) {
            return new Command("volume", "acao", "tirar_do_mudo", "Som ligado.");
        }
        if (s.matches("(?:pausa|pause|pausar)" + MEDIA + "?|(?:para|pare|parar)" + MEDIA)) {
            return new Command("reproducao", "acao", "pausar", "Pausado.");
        }
        if (s.matches("(?:continua|continue|continuar|despausa|despausar)" + MEDIA + "?|play|(?:da|dar) play")) {
            return new Command("reproducao", "acao", "tocar", "Continuando.");
        }
        if (s.matches("(?:pula|pular|passa|passar)" + MEDIA + "|proxim[oa]" + MEDIA + "?")) {
            return new Command("reproducao", "acao", "proximo", "Próximo.");
        }
        if (s.matches("(?:(?:video|musica|episodio) )?anterior")) {
            return new Command("reproducao", "acao", "anterior", "Anterior.");
        }
        Matcher m = YOUTUBE.matcher(s);
        if (m.matches()) {
            // The person's own spelling, accents included, when it can be cut out of the sentence.
            Matcher own = Pattern.compile("(?iu)^\\S+(?: por)? (.+) no youtube\\W*$").matcher(question.trim());
            String what = own.matches() && plain(own.group(1)).equals(m.group(1)) ? own.group(1) : m.group(1);
            return new Command("buscar_no_youtube", "busca", what, "Procurando no YouTube.");
        }
        m = OPEN.matcher(s);
        if (!m.matches()) return null;
        String name = m.group(1);
        if (name.matches("configuracoes(?: da (?:tv|televisao))?")) {
            return new Command("abrir_configuracoes", "tela", "tv", "Abrindo as configurações.");
        }
        return app(name, apps);
    }

    /** Only one app with that name, or only one whose name has all those words. */
    static Command app(String wanted, String apps) {
        String close = null, closeLabel = null;
        int found = 0;
        for (String line : apps.split("\n")) {
            int cut = line.lastIndexOf(" = ");
            if (cut < 0) continue;
            String label = line.substring(0, cut).trim(), pkg = line.substring(cut + 3).trim(), name = plain(label);
            // "Disney+" is said "Disney" or "Disney Plus".
            if (name.replaceAll("[ +]", "").equals(wanted.replaceAll("[ +]", "")) || name.replace("+", "plus").replace(" ", "").equals(wanted.replace("+", "plus").replace(" ", ""))) {
                return new Command("abrir_app", "pacote", pkg, L.t("Abrindo %1$s.", label));
            }
            if ((" " + name + " ").contains(" " + wanted + " ")) {
                found++;
                close = pkg;
                closeLabel = label;
            }
        }
        return found == 1 ? new Command("abrir_app", "pacote", close, L.t("Abrindo %1$s.", closeLabel)) : null;
    }
}
