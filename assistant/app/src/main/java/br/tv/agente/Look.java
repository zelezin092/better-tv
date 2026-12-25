package br.tv.agente;

import android.app.PendingIntent;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The look of the TV: "proteção de tela Tóquio", "solta fogos", "dá comida aos peixes", "joga cobrinha", "próximo papel de
 * parede". Only whole sentences like these. The launcher does it (its TimerProvider, "look"), knows the scenes by the names
 * it shows, and says what happened; one from before this knows nothing of it, and then the person is told to update it.
 */
final class Look {
    static final String TOOL = "aparencia_da_tv", SCENE = "cena", FIREWORKS = "fogos", FISH = "peixes", SNAKE = "cobrinha", WALLPAPER = "papel_de_parede";
    /**
     * Scenes too, when the name is none the launcher is known to show, so that the sentence may be about something else:
     * "proteção de tela travou", and "what is screensaver", where what may be a name comes first. See {@link #nothing}.
     */
    static final String LOOSE = "talvez_cena", GUESS = "quem_sabe_cena";
    static final String SURPRISE = "SURPRISE";
    /** The launcher's own words for its scenes (Saver.Scene), for the AI: one it does not have changes nothing. */
    static final List<String> SCENES = List.of("WALLPAPER", "GLOW", "BLACK", "STARS", "AURORA", "FIREFLIES", "SNOW", "BUBBLES", "RAIN", "FIREWORKS", "AQUARIUM",
            "RECIFE", "SAO_PAULO", "NEW_YORK", "TORONTO", "PARIS", "LONDON", "TOKYO", SURPRISE);
    /** The jobs of {@link Phrases} that are for here: they are asked for with a "please" too. */
    static final List<String> JOBS = List.of("scene", "saver", "fireworks", "fish", "snake", "wallpaper");
    private static final int MOST_WORDS = 4, MOST_SIGNS = 12;
    private static final String SAVER = "(?:protecao de tela|protetor de tela|descanso de tela|screensaver|screen saver)", MY = "(?:(?:a|o|na|no|uma|um) )?(?:minha |meu )?",
            PUT = "(?:coloca|coloque|colocar|bota|bote|botar|poe|ponha|por|usa|use|usar|escolhe|escolha|escolher|ativa|ative|ativar|liga|ligue|ligar|mostra|mostre|mostrar|quero(?: ver)?)",
            CHANGE = "(?:muda|mude|mudar|troca|troque|trocar)";
    /** "Troca a proteção de tela de neve" is of the snow that is there now, and not for it. */
    private static final Pattern PICK = Pattern.compile("(?:" + PUT + " " + MY + SAVER + "|" + CHANGE + " " + MY + SAVER + "(?! (?:de|do|da|dos|das) )) (.+)"),
            AS = Pattern.compile(PUT + " (.+) (?:na|no|como) (?:minha |meu )?" + SAVER), BARE = Pattern.compile(SAVER + " (.+)"),
            BOOM = Pattern.compile("(?:solta|solte|soltar|lanca|lance|lancar|estoura|estoure|estourar|acende|acenda|acender) (?:os |uns )?fogos(?: de artificio)?"),
            FEED = Pattern.compile("(?:(?:da|de|dar|joga|jogue|jogar|bota|bote|botar|coloca|coloque|colocar|poe) (?:a )?(?:comida|racao) (?:para|pra|pro|pros|ao|aos) (?:o |os )?"
                    + "|(?:alimenta|alimente|alimentar) (?:o |os ))(?:peixe|peixes|peixinho|peixinhos)"),
            PLAY = Pattern.compile("(?:joga|jogue|jogar|quero jogar|vamos jogar|bora jogar) (?:(?:o )?jogo da |a |o )?(?:cobrinha|snake)|(?:(?:joga|jogue|jogar|quero jogar|vamos jogar|bora jogar) (?:o )?)?jogo da cobra"
                    + "|(?:abre|abra|abrir) (?:(?:o )?jogo da |a )?cobrinha|(?:abre|abra|abrir) (?:o )?jogo da cobra|jogo da cobrinha"),
            NEXT = Pattern.compile("(?:(?:(?:coloca|coloque|bota|bote|poe|ponha|por|mostra|mostre|quero) (?:o |um )?)?(?:proximo|outro)|" + CHANGE + "(?: o| de)?(?: meu)?|(?:passa|passe|passar) (?:o|pro proximo|para o proximo))"
                    + " (?:papel de parede|fundo de tela|wallpaper)"),
            SURPRISES = Pattern.compile("(?:uma )?surpresa|aleatori[ao]|qualquer(?: uma)?");
    /** What the launcher's Portuguese names do not say: the screen is black in the feminine, and the city has another spelling. */
    private static final Map<String, String> ALSO = Map.of("preta", "BLACK", "toda preta", "BLACK", "nova iorque", "NEW_YORK");
    /** The launcher's names in Portuguese, and the pieces of them that are said; those of the other languages are in "named". */
    private static final List<String> NAMED = List.of("papel de parede", "brilho suave", "tudo preto", "preto", "viagem nas estrelas", "estrelas", "aurora boreal", "aurora", "vaga lumes", "neve", "bolhas",
            "chuva digital", "chuva", "fogos de artificio", "fogos", "aquario", "recife", "sao paulo", "nova york", "toronto", "paris", "londres", "toquio", "surpresa a cada vez");
    /** "Please" and "now" in Portuguese; those of the other languages are in "please". */
    private static final List<String> PLEASE = List.of("por favor", "por gentileza", "faz favor", "obrigado", "obrigada", "agora", "ai", "na tv", "na televisao", "na tela", "pra mim", "para mim");
    /**
     * "To the", "of", "my", and "window on": what comes before the name, language by language, because the "no" of Portuguese is a
     * "not" in others. None of these may deny the name or ask for another: no "sem", "from" or "without".
     */
    private static final Map<String, Pattern> LINK = Map.of(
            "pt", link("janela|o|a|os|as|do|da|dos|das|de|para|pra|pro|pras|pros|por|pelo|pela|pelos|pelas|com|no|na|nos|nas|em|num|numa|um|uma|ao|aos|meu|minha"),
            "en", link("window|the|to|on|of|with|a|an|my"),
            "es", link("ventana|el|la|los|las|de|del|a|al|con|en|un|una|por|mi"),
            "fr", link("fenetre|le|la|les|l|de|du|des|d|avec|sur|en|au|aux|a|un|une|mon|ma"),
            "de", link("fenster|der|die|das|den|dem|ein|eine|einen|einem|einer|von|vom|mit|auf|nach|zu|zum|zur|in|ins|im|mein|meine|meinen"),
            "it", link("finestra|il|lo|la|l|i|gli|le|di|del|dello|della|dell|dei|degli|delle|con|su|sul|sullo|sulla|sull|un|uno|una|a|al|allo|alla|all|in|mio|mia"),
            "ru", link("окно|на|с|со|в|во"),
            "ar", link("نافذة|على|الى|مع"));

    private static Pattern link(String words) { return Pattern.compile("^(?:(?:" + words + ") )+"); }

    /** Words for "open", "start" and "switch on", of all the languages: then an installed app of that name comes first. */
    private static final Pattern OPENS = Pattern.compile("(?:^| )(?:abre|abra|abrir|open|start|launch|inicia|ouvre|lance|offne|starte|starten|apri|avvia|открои|запусти|включи|ac|baslat|افتح|شغل|ابدا|열어 ?줘|실행해 ?줘|시작해 ?줘|시작|켜 ?줘)(?= |$)"
            + "|打开|开始|启动|を開いて|を始めて|を起動して");
    /** An app called only "Game" is not the one that "open the snake game" means. */
    private static final Pattern GAME = Pattern.compile("games?|jogos?|juegos?|jeux?|spiele?|giochi|gioco|игр[аы]|oyun(?:lar|u)?|لعبة|العاب|游戏|ゲーム|게임");

    interface Opener { void open(PendingIntent screen) throws Exception; }

    private Look() { }

    /** The Portuguese sentence as {@link Shortcuts#plain} leaves it; null when it is about something else, or not only about this. */
    static Shortcuts.Command asked(String sentence, String apps) {
        String s = polite(sentence);
        // Without the apps: "lance os fogos" is to set them off, though French opens apps with that word.
        if (BOOM.matcher(s).matches()) return command(FIREWORKS, s, "");
        if (FEED.matcher(s).matches()) return command(FISH, s, apps);
        if (PLAY.matcher(s).matches()) return command(SNAKE, s, apps);
        if (NEXT.matcher(s).matches()) return command(WALLPAPER, s, apps);
        for (Pattern p : new Pattern[] {PICK, AS, BARE}) {
            Matcher m = p.matcher(s);
            if (m.matches()) return scene(s, m.group(1));
        }
        return null;
    }

    /** The sentence without its "please", "thank you" and "now", which may come first or last. */
    static String polite(String sentence) {
        List<String> words = L.pt() ? PLEASE : Phrases.words("please");
        String s = L.code().equals("ko") ? sentence.replaceFirst("주세요$", "줘") : sentence, gap = spaces() ? " " : "", before;
        do {
            before = s;
            for (String w : words) {
                if (s.endsWith(gap + w)) s = s.substring(0, s.length() - w.length()).trim();
                if (s.startsWith(w + gap)) s = s.substring(w.length()).trim();
            }
        } while (!before.equals(s));
        return s;
    }

    private static boolean spaces() { return !L.code().equals("zh") && !L.code().equals("ja"); }

    /** One of the other four, with s the whole sentence: "open the snake game" is for an app of that name, if there is one. */
    static Shortcuts.Command command(String what, String s, String apps) {
        Shortcuts.Command app = opens(what) ? app(s, apps) : null;
        return app != null ? app : new Shortcuts.Command(TOOL, Map.of("acao", what, "cena", "-"), done(what, ""));
    }

    /** The installed app with the longest name that is whole in the sentence, or the only one whose name has all that was asked to open. */
    private static Shortcuts.Command app(String s, String apps) {
        if (!OPENS.matcher(s).find()) return null;
        // Without the word for "open": an app called "Start" is not the one that "start the fireworks" means.
        String asked = OPENS.matcher(s).replaceAll(" ").trim(), best = "", pkg = "", label = "";
        for (String line : apps.split("\n")) {
            int cut = line.lastIndexOf(" = ");
            String name = cut < 0 ? "" : Phrases.plain(line.substring(0, cut));
            if (name.length() <= Math.max(1, best.length()) || GAME.matcher(name).matches()) continue;
            // "Открой змейку" and "yılan oyununu aç": the name with the ending that the sentence gives it.
            String ending = L.code().equals("ru") ? name.replaceAll("а(?= |$)", "[ау]").replaceAll("я(?= |$)", "[яю]") : Pattern.quote(name) + (L.code().equals("tr") ? "(?:(?<![aeıioöuü])[ıiuü]|[yn][ıiuü])?" : "");
            if (!Pattern.compile(spaces() ? "(?:^| )" + ending + "(?: |$)" : ending).matcher(asked).find()) continue;
            best = name;
            label = line.substring(0, cut).trim();
            pkg = line.substring(cut + 3).trim();
        }
        return best.isEmpty() ? Shortcuts.app(core(asked), apps) : new Shortcuts.Command("abrir_app", "pacote", pkg, L.t("Abrindo %1$s.", label));
    }

    private static String core(String name) {
        Pattern link = LINK.get(L.code());
        return link == null ? name : link.matcher(name).replaceFirst("");
    }

    /**
     * The scene that s, the whole sentence, gives this name. Null for what cannot be the name of one: too long, or with a number
     * in it, as "iphone 15" and "10 minutos".
     */
    static Shortcuts.Command scene(String s, String name) {
        String core = core(name);
        boolean first = s.startsWith(name);
        if (Phrases.DIGIT.matcher(name).find() || spaces() && core.split(" ").length > (first ? 2 : MOST_WORDS) || !spaces() && core.length() > MOST_SIGNS) return null;
        List<String> any = Phrases.words("surprise");
        if (L.pt() ? SURPRISES.matcher(name).matches() || SURPRISES.matcher(core).matches() : any.contains(name) || any.contains(core)) core = SURPRISE;
        else if (L.pt()) core = ALSO.getOrDefault(core, core);
        return new Shortcuts.Command(TOOL, Map.of("acao", named(core) ? SCENE : first ? GUESS : LOOSE, "cena", core), "");
    }

    /**
     * "Proteção de tela toque" was "Tóquio", and the recogniser had that as its second guess. Only for a scene that is not known,
     * c, and only another sentence that names a known one: nothing else that may have been heard is ever done. Nor is a sentence
     * that only lacks words of the first: "sem neve" is not "neve". Null for none.
     */
    static String meant(Shortcuts.Command c, List<String> heardAs) {
        if (c == null || !c.tool.equals(TOOL) || !LOOSE.equals(c.input.get("acao")) && !GUESS.equals(c.input.get("acao"))) return null;
        String name = together(c.input.get("cena"));
        for (String s : heardAs) {
            Shortcuts.Command other = s == null ? null : Shortcuts.of(s, "");
            if (other != null && other.input.containsKey("cena") && name.contains(together(other.input.get("cena")))) continue;
            if (other != null && other.tool.equals(TOOL) && SCENE.equals(other.input.get("acao"))) return s.trim();
        }
        return null;
    }

    /** A name that the launcher is known to show, however its words are parted. Which scene it is, only the launcher says. */
    private static boolean named(String core) {
        for (String n : L.pt() ? NAMED : Phrases.words("named")) if (together(n).equals(together(core))) return true;
        for (String n : SCENES) if (together(n).equalsIgnoreCase(together(core))) return true;
        return false;
    }

    /** Without the spaces, and without the Arabic article, which may or may not be said. */
    private static String together(String name) { return name.replaceAll("(^| )(?:ال)+", "$1").replaceAll("[ _]", ""); }

    /** Asks the launcher and says what it answered. A screen is opened by opener, from the panel: Android refuses it to who is behind. */
    static String run(Context c, String what, String scene, Opener opener) throws Exception {
        String ask;
        switch (what) {
            case SCENE: case LOOSE: case GUESS: ask = "scene"; break;
            case FIREWORKS: ask = "fireworks"; break;
            case FISH: ask = "fish"; break;
            case SNAKE: ask = "snake"; break;
            case WALLPAPER: ask = "wallpaper"; break;
            default: throw new IllegalArgumentException("ação desconhecida");
        }
        Bundle out = null;
        try {
            Bundle in = new Bundle();
            in.putString("scene", scene);
            out = c.getContentResolver().call(Uri.parse(Countdown.LAUNCHER), "look", ask, in);
        } catch (RuntimeException noLauncher) {
            android.util.Log.w("Agente", "aparência falhou: " + noLauncher.getClass().getSimpleName());
        }
        String state = out == null ? "" : out.getString("state", ""), name = out == null ? "" : out.getString("name", "");
        PendingIntent screen = out == null ? null : out.getParcelable("screen");
        if (state.equals("done") && opens(what)) {
            if (screen == null) state = "";
            else opener.open(screen);
        }
        return say(what, state, name);
    }

    static boolean opens(String what) { return what.equals(FIREWORKS) || what.equals(FISH) || what.equals(SNAKE); }

    /** state is the launcher's answer, empty when it gave none. */
    static String say(String what, String state, String name) {
        switch (state) {
            case "done": return done(what, name);
            case "unknown": return L.t("Não conheço essa cena. A lista está nas configurações da tela inicial, em Proteção de tela.");
            case "none": return L.t("Não há outro papel de parede para mostrar agora. Escolha um nas configurações da tela inicial.");
            case "": case "late": return L.t("Não consegui falar com a tela inicial. Nada foi mudado.");
            // What the launchers from before this say to a call they do not know: off, disabled or refused.
            default: return L.t("Atualize a tela inicial primeiro: esta versão ainda não faz isso.");
        }
    }

    private static String done(String what, String name) {
        switch (what) {
            case FIREWORKS: return L.t("Soltando fogos.");
            case FISH: return L.t("Abrindo o aquário. OK dá comida aos peixes.");
            case SNAKE: return L.t("Abrindo o jogo da cobrinha.");
            case WALLPAPER: return L.t("Certo, a tela inicial vai mostrar o próximo papel de parede.");
            default: return L.t("Proteção de tela: %1$s.", name);
        }
    }

    /**
     * The sentence goes on as if this did not exist. A scene that the launcher does not have is a question for the AI, whatever
     * the sentence looks like; without one, that is said, unless the name came first. What went wrong with the launcher, or an
     * old one, is told to who named a scene for sure, and the other sentences go on in the same way.
     */
    static boolean nothing(Map<String, String> in, String said, boolean key) {
        String how = in.get("acao");
        if (said.equals(say(SCENE, "unknown", ""))) return key || GUESS.equals(how);
        return (GUESS.equals(how) || LOOSE.equals(how) && key) && (said.equals(say(SCENE, "", "")) || said.equals(say(SCENE, "old", "")));
    }
}
