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
     * Scenes too, of sentences that may be about something else: "proteção de tela não funciona" and "Tokyo screensaver". When
     * the launcher has no such scene, the first is for the AI if there is one, and the second is as if it had not been tried.
     */
    static final String LOOSE = "talvez_cena", GUESS = "quem_sabe_cena";
    static final String SURPRISE = "SURPRISE";
    /** The launcher's own words for its scenes (Saver.Scene), for the AI: one it does not have changes nothing. */
    static final List<String> SCENES = List.of("WALLPAPER", "GLOW", "BLACK", "STARS", "AURORA", "FIREFLIES", "SNOW", "BUBBLES", "RAIN", "FIREWORKS", "AQUARIUM",
            "RECIFE", "SAO_PAULO", "NEW_YORK", "TORONTO", "PARIS", "LONDON", "TOKYO", SURPRISE);
    private static final int MOST_WORDS = 4, MOST_SIGNS = 12;
    private static final String SAVER = "(?:protecao de tela|protetor de tela|descanso de tela|screensaver|screen saver)", NOW = "(?: (?:agora|ai|na (?:tv|televisao|tela)))?",
            PUT = "(?:coloca|coloque|colocar|bota|bote|botar|poe|ponha|por|muda|mude|mudar|troca|troque|trocar|usa|use|usar|escolhe|escolha|escolher)";
    private static final Pattern PICK = Pattern.compile(PUT + " (?:a |o |na |no )?" + SAVER + " (.+)"), AS = Pattern.compile(PUT + " (.+) (?:na|no|como) " + SAVER),
            BARE = Pattern.compile(SAVER + " (.+)"),
            BOOM = Pattern.compile("(?:solta|solte|soltar|lanca|lance|lancar|estoura|estoure|estourar|acende|acenda|acender) (?:os |uns )?fogos(?: de artificio)?" + NOW),
            FEED = Pattern.compile("(?:(?:da|de|dar|joga|jogue|jogar|bota|bote|botar|coloca|coloque|colocar|poe) (?:a )?(?:comida|racao) (?:para|pra|pro|pros|ao|aos) (?:o |os )?"
                    + "|(?:alimenta|alimente|alimentar) (?:o |os ))(?:peixe|peixes|peixinho|peixinhos)" + NOW),
            PLAY = Pattern.compile("(?:(?:joga|jogue|jogar|quero jogar|vamos jogar|bora jogar) (?:o jogo da |a |o |jogo da )?(?:cobrinha|snake)|(?:abre|abra|abrir) (?:o jogo da |a |jogo da )?cobrinha|jogo da cobrinha)" + NOW),
            NEXT = Pattern.compile("(?:(?:(?:coloca|coloque|bota|bote|mostra|mostre) (?:o )?)?(?:proximo|outro)|(?:troca|troque|trocar|muda|mude|mudar)(?: o| de)?|(?:passa|passe|passar) (?:o|pro proximo|para o proximo))"
                    + " (?:papel de parede|fundo de tela|wallpaper)" + NOW),
            SURPRISES = Pattern.compile("(?:uma )?surpresa|aleatori[ao]|qualquer(?: uma)?");
    /** What the launcher's Portuguese names do not say: the screen is black in the feminine, and the city has another spelling. */
    private static final Map<String, String> ALSO = Map.of("preta", "BLACK", "toda preta", "BLACK", "nova iorque", "NEW_YORK");
    /** "To the", "of", "with": before the name in the languages that have them. No name begins with one. */
    private static final Pattern LINK = Pattern.compile("^(?:(?:the|to|of|with|o|a|os|as|do|da|dos|das|de|para|pra|pro|pras|pros|com|no|na|em|el|la|los|las|del|al|con|un|una|le|les|l|du|des|d|avec|sur|en|au"
            + "|der|die|das|den|dem|von|vom|mit|auf|il|lo|gli|i|di|della|dell|dello|dei|degli|delle|su|на|с|со|على|الى|من|مع) )+");
    /** Where the verb comes last or nothing parts the words, what follows "screensaver" may be the verb: "Bildschirmschoner ausschalten". */
    private static final List<String> VERB_LAST = List.of("de", "tr", "zh", "ja", "ko");

    interface Opener { void open(PendingIntent screen) throws Exception; }

    private Look() { }

    /** The Portuguese sentence as {@link Shortcuts#plain} leaves it; null when it is about something else, or not only about this. */
    static Shortcuts.Command asked(String s) {
        if (BOOM.matcher(s).matches()) return command(FIREWORKS);
        if (FEED.matcher(s).matches()) return command(FISH);
        if (PLAY.matcher(s).matches()) return command(SNAKE);
        if (NEXT.matcher(s).matches()) return command(WALLPAPER);
        Matcher m = PICK.matcher(s);
        // "Para *" is a scene; "coloca a proteção de tela mais escura" and "coloca o relógio na proteção de tela" are not.
        if (m.matches()) return scene(LINK.matcher(m.group(1)).find() ? SCENE : LOOSE, m.group(1));
        m = AS.matcher(s);
        if (m.matches()) return scene(LOOSE, m.group(1));
        m = BARE.matcher(s);
        return m.matches() ? bare(s, m.group(1)) : null;
    }

    static Shortcuts.Command command(String what) { return new Shortcuts.Command(TOOL, Map.of("acao", what, "cena", "-"), done(what, "")); }

    /** "Muda a proteção de tela para *": a scene for sure, whether there is one of that name or not. */
    static Shortcuts.Command scene(String name) { return scene(SCENE, name); }

    /** "Proteção de tela *" or "* screensaver", with s the whole sentence: it may still be about something else. */
    static Shortcuts.Command bare(String s, String name) {
        if (s.startsWith(name)) return name.split(" ").length > 2 ? null : scene(GUESS, name);
        return scene(LINK.matcher(name).replaceFirst("").contains(" ") || VERB_LAST.contains(L.code()) ? LOOSE : SCENE, name);
    }

    /** Null for what cannot be the name of a scene: too long, or with a number in it, as "iphone 15" and "10 minutos". */
    private static Shortcuts.Command scene(String how, String name) {
        String core = LINK.matcher(name).replaceFirst("");
        boolean spaces = !L.code().equals("zh") && !L.code().equals("ja");
        if (Phrases.DIGIT.matcher(name).find() || spaces && core.split(" ").length > MOST_WORDS || !spaces && core.length() > MOST_SIGNS) return null;
        boolean any = L.pt() ? SURPRISES.matcher(name).matches() || SURPRISES.matcher(core).matches()
                : Phrases.words("surprise").contains(name) || Phrases.words("surprise").contains(core);
        return new Shortcuts.Command(TOOL, Map.of("acao", any ? SCENE : how, "cena", any ? SURPRISE : L.pt() ? ALSO.getOrDefault(core, core) : core), "");
    }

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

    /** The sentence was not about a scene after all, or could not be tried: it goes on as if this did not exist. */
    static boolean nothing(Map<String, String> in, String said, boolean key) {
        String how = in.get("acao");
        if (!GUESS.equals(how) && !(LOOSE.equals(how) && key)) return false;
        for (String state : new String[] {"unknown", "", "old"}) if (said.equals(say(SCENE, state, ""))) return true;
        return false;
    }
}
