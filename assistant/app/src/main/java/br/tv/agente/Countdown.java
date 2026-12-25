package br.tv.agente;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The spoken timers: one that warns and one that switches the TV off. The launcher keeps them, because only its button
 * service can draw over an app; here the sentence is understood and the launcher's answer is put into words.
 */
final class Countdown {
    static final String TOOL = "timer", WARN = "avisar", OFF = "desligar", LEFT = "consultar", CANCEL = "cancelar";
    static final int MOST = 180;
    private static final String LAUNCHER = "content://com.gathin.tvhome.timers";

    private static final Map<String, Integer> WORDS = Map.ofEntries(Map.entry("um", 1), Map.entry("uma", 1), Map.entry("dois", 2),
            Map.entry("duas", 2), Map.entry("tres", 3), Map.entry("quatro", 4), Map.entry("cinco", 5), Map.entry("seis", 6), Map.entry("sete", 7),
            Map.entry("oito", 8), Map.entry("nove", 9), Map.entry("dez", 10), Map.entry("onze", 11), Map.entry("doze", 12), Map.entry("treze", 13),
            Map.entry("quatorze", 14), Map.entry("catorze", 14), Map.entry("quinze", 15), Map.entry("dezesseis", 16), Map.entry("dezessete", 17),
            Map.entry("dezoito", 18), Map.entry("dezenove", 19), Map.entry("vinte", 20), Map.entry("trinta", 30), Map.entry("quarenta", 40),
            Map.entry("cinquenta", 50), Map.entry("sessenta", 60), Map.entry("setenta", 70), Map.entry("oitenta", 80), Map.entry("noventa", 90),
            Map.entry("cem", 100), Map.entry("cento", 100));

    private static final Pattern HOURS = Pattern.compile("(?:(.+?) ?)?(?:horas?|h)(?![a-z])(?: e)?(?: ?(.+?))?(?: ?(?:min|minutos?))?"),
            MINUTES = Pattern.compile("(.+?) ?(?:min|minutos?)");
    private static final String AFTER = "(?:em|daqui a|daqui|dentro de|depois de)", TV = "(?:(?:a |essa |minha )?(?:tv|televisao|teve))",
            NAME = "(?:timer|taimer|temporizador|cronometro|alarme)", SWITCH_OFF = "(?:desliga|desligue|desligar|apaga|apague|apagar)(?: " + TV + ")?",
            TELL = "(?:me )?(?:avisa|avise|avisar|chama|chame|lembra|lembre)(?: me)?",
            SET = "(?:(?:coloca|coloque|bota|bote|poe|liga|ligue|cria|crie|faz|faca|marca|marque|programa|programe|inicia|inicie|define|quero) )?";
    private static final Pattern[] SLEEPS = {
            Pattern.compile(SET + "(?:(?:um |o )?" + NAME + " (?:para|pra) )?(?:" + TV + " (?:para|pra) )?" + SWITCH_OFF + " " + AFTER + " (.+)"),
            Pattern.compile(AFTER + " (.+?) " + SWITCH_OFF)}, WARNS = {
            Pattern.compile(TELL + " " + AFTER + " (.+)"), Pattern.compile(AFTER + " (.+?) " + TELL),
            Pattern.compile(SET + "(?:um |o )?" + NAME + "(?: (?:de|em|por|(?:(?:para|pra) )?" + AFTER + "|para|pra))? (.+)")};
    private static final Pattern HOW_LONG = Pattern.compile("(?:quanto(?: tempo)?|quantos minutos) (?:ainda )?faltam?(?: (?:(?:para|pra|no|do|pro) (?:o |a )?(?:"
            + NAME + "|aviso|(?:acabar|terminar|tocar)(?: o (?:tempo|" + NAME + "))?|(?:tv |televisao )?desligar(?: a (?:tv|televisao))?)))?"),
            STOP = Pattern.compile("(?:cancela|cancele|cancelar|desliga|desligue|para|pare|tira|tire|apaga|apague) (?:o |os |todos os )?(?:"
                    + NAME + "|timers|temporizadores|alarmes)|(?:cancela|cancele|cancelar) o desligamento(?: da (?:tv|televisao))?|nao desliga(?: mais)? a (?:tv|televisao)");

    private Countdown() { }

    /** The sentence as {@link Shortcuts#plain} leaves it; null when it is about something else, or not only about this. */
    static Shortcuts.Command asked(String s) {
        if (HOW_LONG.matcher(s).matches()) return command(LEFT, 0);
        if (STOP.matcher(s).matches()) return command(CANCEL, 0);
        int m = first(SLEEPS, s);
        if (m >= 0) return command(OFF, m);
        // "Alarme para duas horas" may be a time of the day: Gemini, which knows the time, decides.
        if (s.matches("(?:.* )?alarme (?:para|pra) (?!daqui |meia hora).*\\bhoras?\\b.*")) return null;
        m = first(WARNS, s);
        return m >= 0 ? command(WARN, m) : null;
    }

    private static Shortcuts.Command command(String what, int minutes) {
        return new Shortcuts.Command(TOOL, Map.of("acao", what, "minutos", String.valueOf(minutes)), "");
    }

    private static int first(Pattern[] forms, String s) {
        for (Pattern p : forms) {
            Matcher m = p.matcher(s);
            int minutes = m.matches() ? minutes(m.group(1)) : -1;
            if (minutes >= 0) return minutes;
        }
        return -1;
    }

    /** "12 minutos", "meia hora", "uma hora e meia", "1h30", "duas horas e dez minutos"; -1 for anything that is not a time. */
    static int minutes(String s) {
        if (s.equals("meia hora")) return 30;
        if (s.equals("hora e meia")) return 90;
        Matcher m = MINUTES.matcher(s);
        if (m.matches() && number(m.group(1)) >= 0) return number(m.group(1));
        m = HOURS.matcher(s);
        if (!m.matches() || m.group(1) == null) return -1;
        int hours = number(m.group(1)), more = m.group(2) == null ? 0 : m.group(2).equals("meia") ? 30 : number(m.group(2));
        return hours < 0 || more < 0 || more > 59 ? -1 : hours * 60 + more;
    }

    /** Digits or words up to 199, "cento e vinte e cinco"; -1 for anything else. */
    static int number(String s) {
        if (s.matches("\\d{1,4}")) return Integer.parseInt(s);
        int sum = 0, room = 1000;
        for (String word : s.split(" e ", -1)) {
            Integer n = WORDS.get(word);
            // Each part is smaller than what the one before leaves open: "vinte e cinco", never "cinco e vinte".
            if (n == null || n >= room || n == 100 && word.equals("cem") && !s.equals("cem")) return -1;
            sum += n;
            room = n == 100 ? 100 : n >= 20 ? 10 : 0;
        }
        return sum;
    }

    /** Asks the launcher and says what it answered. Never throws: a timer that was not set must not sound as if it was. */
    static String run(Context c, String what, String howLong) {
        int minutes = howLong.matches("\\d{1,4}") ? Integer.parseInt(howLong) : minutes(Shortcuts.plain(howLong));
        boolean set = what.equals(WARN) || what.equals(OFF);
        if (!set && !what.equals(LEFT) && !what.equals(CANCEL)) throw new IllegalArgumentException("ação desconhecida");
        if (set && (minutes < 1 || minutes > MOST)) return say(what, minutes, "ok", 0, 0);
        try {
            Bundle in = new Bundle();
            in.putInt("minutes", minutes);
            Bundle out = c.getContentResolver().call(Uri.parse(LAUNCHER), set ? "set" : what.equals(LEFT) ? "left" : "cancel",
                    what.equals(OFF) ? "sleep" : "kitchen", in);
            return out == null ? say(what, minutes, "refused", 0, 0)
                    : say(what, minutes, String.valueOf(out.getString("state")), out.getLong("kitchen"), out.getLong("sleep"));
        } catch (RuntimeException noLauncher) {
            android.util.Log.w("Agente", "timer falhou: " + noLauncher.getClass().getSimpleName());
            return say(what, minutes, "refused", 0, 0);
        }
    }

    /** Whether the launcher's button service, which switches the TV off, is on. Not on the main thread. */
    static boolean canSwitchOff(Context c) { return "ok".equals(state(c, "can")); }

    /** Whether a timer can be set now: the button service is on and the timers are allowed. Changes nothing. Not on the main thread. */
    static boolean works(Context c) { return "ok".equals(state(c, "left")); }

    static boolean switchOff(Context c) { return "ok".equals(state(c, "now")); }

    private static String state(Context c, String method) {
        try {
            Bundle out = c.getContentResolver().call(Uri.parse(LAUNCHER), method, "sleep", null);
            return out == null ? "" : out.getString("state", "");
        } catch (RuntimeException noLauncher) {
            return "";
        }
    }

    static String say(String what, int minutes, String state, long warnMs, long offMs) {
        boolean set = what.equals(WARN) || what.equals(OFF);
        if (set && (minutes < 1 || minutes > MOST)) return L.t("Posso marcar de 1 a %1$d minutos.", MOST);
        switch (state) {
            case "ok": break;
            case "off": return L.t("Para usar o timer, ligue os botões do controle nas configurações.");
            case "disabled": return L.t("Os timers por voz estão desligados nas configurações da tela inicial.");
            default: return L.t("Não consegui falar com a tela inicial. Nenhum timer foi mudado.");
        }
        if (what.equals(WARN)) return L.t("Certo, aviso em %1$s.", time(minutes));
        if (what.equals(OFF)) return L.t("Certo, a TV desliga em %1$s.", time(minutes));
        if (warnMs <= 0 && offMs <= 0) return L.t("Nenhum timer ligado.");
        if (what.equals(CANCEL)) return warnMs > 0 && offMs > 0 ? L.t("Cancelei os dois timers.") : warnMs > 0 ? L.t("Timer cancelado.") : L.t("Certo, a TV não vai mais desligar.");
        if (!L.pt()) return ((warnMs > 0 ? L.t("Aviso: %1$s.", rest(warnMs)) + " " : "") + (offMs > 0 ? L.t("Desligar a TV: %1$s.", rest(offMs)) : "")).trim();
        return ((warnMs > 0 ? left(warnMs) + " para o aviso. " : "") + (offMs > 0 ? left(offMs) + " para a TV desligar." : "")).trim();
    }

    private static String rest(long ms) { return ms < 60_000 ? L.t("menos de 1 minuto") : time((int) ((ms + 59_999) / 60_000)); }

    private static String left(long ms) {
        if (ms < 60_000) return "Falta menos de 1 minuto";
        int minutes = (int) ((ms + 59_999) / 60_000);
        return (minutes == 1 || minutes / 60 == 1 ? "Falta " : "Faltam ") + time(minutes);
    }

    static String time(int minutes) {
        if (!L.pt()) return L.minutes(minutes);
        int h = minutes / 60, m = minutes % 60;
        String hours = h == 0 ? "" : h + (h == 1 ? " hora" : " horas"), rest = m == 0 ? "" : m + (m == 1 ? " minuto" : " minutos");
        return hours.isEmpty() ? rest : rest.isEmpty() ? hours : hours + " e " + rest;
    }
}
