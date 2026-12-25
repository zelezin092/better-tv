package br.tv.agente;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.List;
import java.util.function.Predicate;

/** "Experimente: …": one thing that can be asked, on screen while the assistant listens. Another each time, and only what this TV can do now. */
final class Tips {
    /** What has to be there for an example to work. */
    enum Need { NOTHING, TIMER, WEATHER, CALENDAR, YOUTUBE, KEY }

    static final class Tip {
        final Need need;
        /** The sentence in Portuguese, which {@link L#t} turns into the one of the language in use. */
        final String text;

        Tip(Need need, String text) {
            this.need = need;
            this.text = text;
        }
    }

    static final List<Tip> ALL = List.of(
            new Tip(Need.NOTHING, "que horas são?"),
            new Tip(Need.NOTHING, "que dia é hoje?"),
            new Tip(Need.NOTHING, "quanto é 12 vezes 8?"),
            new Tip(Need.NOTHING, "joga uma moeda"),
            new Tip(Need.NOTHING, "anota comprar leite"),
            new Tip(Need.TIMER, "me avisa em 10 minutos"),
            new Tip(Need.TIMER, "desliga a TV em 30 minutos"),
            new Tip(Need.WEATHER, "vai chover amanhã?"),
            new Tip(Need.WEATHER, "como está o tempo?"),
            new Tip(Need.CALENDAR, "minha agenda de hoje"),
            new Tip(Need.YOUTUBE, "procura receitas no YouTube"),
            new Tip(Need.YOUTUBE, "canal da sorte"),
            new Tip(Need.KEY, "me conta uma história de dragões"),
            new Tip(Need.KEY, "desafio sobre cinema"),
            new Tip(Need.KEY, "por que o céu é azul?"),
            new Tip(Need.KEY, "me indica um filme de comédia"),
            new Tip(Need.KEY, "quem ganhou o jogo de ontem?"));
    private static final String LAST = "dica";

    private Tips() { }

    /** The line to show, or null when none can be told. Not on the main thread: it asks the launcher and the weather app. */
    static String next(Context c) {
        try {
            SharedPreferences o = c.getSharedPreferences("opcoes", Context.MODE_PRIVATE);
            int i = after(o.getInt(LAST, -1), need -> has(c, need));
            if (i < 0) return null;
            o.edit().putInt(LAST, i).apply();
            return L.t("Experimente: “%1$s”", L.t(ALL.get(i).text));
        } catch (RuntimeException e) {
            // Only a hint: better none than trouble.
            android.util.Log.w("Agente", "dica falhou: " + e.getClass().getSimpleName());
            return null;
        }
    }

    /** The place of the next example that works, going around the list; -1 when there is none. */
    static int after(int last, Predicate<Need> has) {
        for (int k = 1; k <= ALL.size(); k++) {
            int i = Math.floorMod(last + k, ALL.size());
            if (has.test(ALL.get(i).need)) return i;
        }
        return -1;
    }

    private static boolean has(Context c, Need need) {
        switch (need) {
            case NOTHING: return true;
            case TIMER: return Countdown.works(c);
            case WEATHER: return City.of(c) != null;
            case CALENDAR: return Agenda.on(c);
            case YOUTUBE: return TvTools.hasYoutube(c);
            case KEY: return KeyVault.has(c);
            default: return false;
        }
    }
}
