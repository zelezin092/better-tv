package br.tv.agente;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;

import java.util.Locale;
import java.util.regex.Pattern;

/** The city chosen in the weather app: for the local headlines on Home and, unless turned off, for the questions. */
final class City {
    static final String ON = "cidade";
    private static final String WEATHER = "content://br.tv.clima.painel";
    /** Words that mean "where I am". "Da cidade de Olinda" and "daqui a 5 minutos" do not. */
    private static final Pattern HERE = Pattern.compile("(?iu)(?<!\\p{L})(?:"
            + "(?:(?:d|n)?a |em )?(?:minha|nossa) (?:cidade|região)|(?:d|n)?es[st]a cidade|(?:d|n)a (?:cidade|região)(?! d[eoa]s? )"
            + "|(?:aqui )?perto (?:de mim|de casa|daqui)|aqui perto|(?:aqui )?por aqui|aqui na (?:cidade|região)|daqui(?! (?:a|há|uns|pra|para) )"
            + "|(?:in |from )?my (?:city|town|area)|near (?:me|here)|nearby|around here"
            + "|(?:en |de )?mi ciudad|cerca de (?:mí|aquí)|(?:dans |de )?ma ville|près (?:de chez moi|d['’]ici)"
            + "|(?:in )?meiner stadt|in meiner nähe|(?:nella |della )?mia città|vicino a me|qui vicino)(?!\\p{L})");
    final String name, detail;
    /** Two letters, such as "CA", or "" when it is not known. */
    final String country;

    City(String name, String detail) { this(name, detail, ""); }

    City(String name, String detail, String country) {
        this.name = clean(name);
        this.detail = clean(detail);
        this.country = country != null && country.matches("[A-Za-z]{2}") ? country.toUpperCase(Locale.ROOT) : named(this.detail);
    }

    /** The letters of the country that "Pernambuco, Brasil" ends with: cities chosen before 1.5.1 came without them. */
    private static String named(String detail) {
        String last = detail.substring(detail.lastIndexOf(',') + 1).trim();
        if (last.isEmpty()) return "";
        for (Locale in : new Locale[] {L.locale(), Locale.getDefault(), Locale.ENGLISH, new Locale("pt", "BR")}) {
            for (String c : Locale.getISOCountries()) if (new Locale("", c).getDisplayCountry(in).equalsIgnoreCase(last)) return c;
        }
        return "";
    }

    /** Whose holidays and money to show: the city's country, else the one the TV was set up for, else Brazil. */
    static String country(City city, Locale tv) {
        if (city != null && !city.country.isEmpty()) return city.country;
        return tv.getCountry().matches("[A-Z]{2}") ? tv.getCountry() : "BR";
    }

    private static String clean(String s) {
        String t = s == null ? "" : s.replaceAll("[\\[\\]\\p{Cntrl}]", " ").trim();
        return t.length() > 80 ? t.substring(0, 80) : t;
    }

    /** Null when no city was chosen yet or the weather app is missing. */
    static City of(Context c) {
        try {
            Bundle b = c.getContentResolver().call(Uri.parse(WEATHER), "city", null, null);
            City here = b == null ? null : new City(b.getString("name"), b.getString("detail"), b.getString("country"));
            return here == null || here.name.isEmpty() ? null : here;
        } catch (RuntimeException e) {
            return null;
        }
    }

    static boolean on(Context c) { return c.getSharedPreferences("opcoes", Context.MODE_PRIVATE).getBoolean(ON, true); }

    /** For the questions: null too when the owner turned it off. */
    static City asked(Context c) { return on(c) ? of(c) : null; }

    static boolean here(String question) { return HERE.matcher(question).find(); }

    /** The question with the city in place of "my city" or "near me", which a search engine cannot place. */
    String in(String question) { return HERE.matcher(question).replaceAll(java.util.regex.Matcher.quoteReplacement(search())).trim(); }

    private String region() { return detail.split(",")[0].trim(); }

    /** "Recife Pernambuco": many cities share a name. */
    String search() { return region().isEmpty() || region().equalsIgnoreCase(name) ? name : name + " " + region(); }

    /** "Recife, Pernambuco, Brasil". */
    @Override public String toString() { return detail.isEmpty() ? name : name + ", " + detail; }
}
