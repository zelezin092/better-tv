package br.tv.agente;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the agent can add to the line under the clock on Home: headlines, the exchange rates and the next holiday. */
final class Painel {
    /** The topic of the owner's own city, which the weather app knows. */
    static final String LOCAL = "LOCAL";
    private static final long FRESH = 30 * 60_000L, RETRY = 5 * 60_000L;
    private static final Pattern ITEM = Pattern.compile("<item>(.*?)</item>", Pattern.DOTALL);

    /** What a source last said, and when it was asked. */
    private static final class Kept {
        List<String[]> rows = new ArrayList<>();
        long asked, read;
        String of = "";
    }

    private static final Kept NEWS = new Kept(), MONEY = new Kept(), HOLIDAYS = new Kept();

    /** The holidays there is a word for in every language. */
    private static final Map<String, String> KNOWN = Map.of("New Year's Day", "Ano-Novo", "Good Friday", "Sexta-feira Santa", "Easter Sunday", "Páscoa",
            "Corpus Christi", "Corpus Christi", "Christmas Day", "Natal", "Labour Day", "Dia do Trabalho");

    /** Where the local name is already English, and truer than the general one: Boxing Day, not St. Stephen's Day. */
    private static final List<String> ENGLISH = List.of("US", "CA", "GB", "IE", "AU", "NZ", "ZA", "NG", "JM", "BB", "BS", "SG");

    private interface Source { List<String[]> read() throws Exception; }

    private Painel() { }

    /** Each {headline, detail}. Old news stay up to two hours when the internet is gone. */
    private static List<String[]> keep(Kept k, String of, long fresh, Source source) {
        synchronized (k) {
            long now = System.currentTimeMillis();
            if (!k.of.equals(of)) {
                k.of = of;
                k.rows = new ArrayList<>();
                k.asked = k.read = 0;
            }
            boolean old = Math.abs(now - k.read) > fresh;
            if (old && Math.abs(now - k.asked) > RETRY) {
                k.asked = now;
                try {
                    k.rows = source.read();
                    k.read = now;
                } catch (Exception offline) {
                    if (Math.abs(now - k.read) > 4 * fresh) k.rows = new ArrayList<>();
                }
            }
            return k.rows;
        }
    }

    /** topic: a section of Google News, such as SPORTS, or empty for the main headlines. */
    static List<String[]> news(String topic, int most, City city) {
        if (LOCAL.equals(topic)) {
            if (city == null) return new ArrayList<>();
            List<String[]> near = keep(NEWS, city + L.code(), FRESH, () -> local(city));
            return near.subList(0, Math.max(0, Math.min(most, near.size())));
        }
        String section = topic != null && topic.matches("[A-Z]{3,20}") ? "/headlines/section/topic/" + topic : "";
        List<String[]> all = keep(NEWS, section + L.code(), FRESH, () -> headlines(
                Search.fetch("https://news.google.com/rss" + section + "?" + L.news()), 5));
        return all.subList(0, Math.max(0, Math.min(most, all.size())));
    }

    /** Google News has a page for the larger cities; for the others, what was written about them this week. */
    static List<String[]> local(City city) throws Exception {
        for (String edition : editions(city.country)) {
            try {
                List<String[]> out = headlines(Search.fetch("https://news.google.com/rss/headlines/section/geo/" + encoded(city.search()) + "?" + edition), 5);
                if (!out.isEmpty()) return out;
            } catch (java.io.IOException none) {
                // The next one, or the search below, may still answer.
            }
        }
        return headlines(Search.fetch("https://news.google.com/rss/search?q="
                + encoded('"' + city.name + '"' + city.search().substring(city.name.length()) + " when:7d") + "&" + L.news()), 5);
    }

    /**
     * Where the city's page is looked for. Only the city's own country has it: first in the language of the TV (French
     * in Montreal), then in the country's main one, which Google picks when no language is asked for.
     */
    static List<String> editions(String country) {
        if (country.isEmpty() || country.equals(L.country())) return List.of(L.news());
        return List.of("hl=" + L.code() + "&gl=" + country + "&ceid=" + country + ":" + L.code(), "gl=" + country);
    }

    private static String encoded(String s) throws Exception { return java.net.URLEncoder.encode(s, "UTF-8").replace("+", "%20"); }

    static List<String[]> headlines(String feed, int most) {
        List<String[]> out = new ArrayList<>();
        Matcher m = ITEM.matcher(feed);
        while (out.size() < most && m.find()) {
            String title = Search.tag(m.group(1), "title");
            // "The headline - The paper"
            int dash = title.lastIndexOf(" - ");
            if (dash > 0) out.add(new String[] {title.substring(0, dash).trim(), title.substring(dash + 3).trim()});
            else if (!title.isEmpty()) out.add(new String[] {title, ""});
        }
        return out;
    }

    /** What a country pays with, or the US dollar when nobody knows. */
    static String currency(String country) {
        try {
            Currency c = Currency.getInstance(new Locale("", country));
            return c == null ? "USD" : c.getCurrencyCode();
        } catch (IllegalArgumentException unknown) {
            return "USD";
        }
    }

    /** The two currencies worth following from this one. */
    static String[] followed(String own) {
        return own.equals("USD") ? new String[] {"EUR", "GBP"} : own.equals("EUR") ? new String[] {"USD", "GBP"} : new String[] {"USD", "EUR"};
    }

    static List<String[]> money(String country) {
        String own = currency(country);
        return keep(MONEY, own + L.code(), FRESH, () -> {
            String[] f = followed(own);
            double first, change = Double.NaN, second;
            try {
                JSONObject r = new JSONObject(Search.fetch("https://economia.awesomeapi.com.br/json/last/" + f[0] + "-" + own + "," + f[1] + "-" + own));
                JSONObject d = r.getJSONObject(f[0] + own);
                first = d.getDouble("bid");
                change = d.optDouble("pctChange");
                second = r.getJSONObject(f[1] + own).getDouble("bid");
            } catch (java.io.IOException | org.json.JSONException notThere) {
                // It has the larger currencies only. This one has nearly all, once a day and without the change.
                JSONObject r = new JSONObject(Search.fetch("https://open.er-api.com/v6/latest/" + own)).getJSONObject("rates");
                first = 1 / r.getDouble(f[0]);
                second = 1 / r.getDouble(f[1]);
            }
            List<String[]> out = new ArrayList<>();
            out.add(money(own, first, change, second));
            return out;
        });
    }

    /** change: in %, or NaN when it is not known. */
    static String[] money(String own, double first, double change, double second) {
        String[] f = followed(own);
        String moved = Double.isNaN(change) ? "" : L.t("%1$s%2$.1f%% no dia", change < 0 ? "−" : "+", Math.abs(change)) + " · ";
        return new String[] {priced(f[0], own, first), moved + priced(f[1], own, second)};
    }

    private static String priced(String what, String own, double price) {
        NumberFormat n = NumberFormat.getCurrencyInstance(L.locale());
        n.setCurrency(Currency.getInstance(own));
        // Whole numbers where one dollar is thousands, and cents even for the yen.
        n.setMinimumFractionDigits(price >= 1000 ? 0 : 2);
        n.setMaximumFractionDigits(price >= 1000 ? 0 : 2);
        String p = n.format(price).replace('\u00a0', ' ');
        switch (what) {
            case "EUR": return L.t("Euro a %1$s", p);
            case "GBP": return L.t("Libra a %1$s", p);
            // In Canada or Australia, "dollar" alone is their own.
            default: return own.equals("BRL") ? L.t("Dólar a %1$s", p) : L.t("Dólar americano a %1$s", p);
        }
    }

    /** The next national holiday of a country. Brazil's are known here; the others come from Nager.Date, twice a day. */
    static List<String[]> holidays(String country, LocalDate today) {
        if (country.equals("BR")) return List.<String[]>of(holiday(today));
        return keep(HOLIDAYS, country + L.code() + today, 24 * FRESH, () -> {
            TreeMap<LocalDate, String> all = new TreeMap<>();
            // Next year's only when this one has no more.
            for (int y = today.getYear(); y <= today.getYear() + 1 && all.ceilingKey(today) == null; y++) {
                try {
                    all.putAll(holidays(Search.fetch("https://date.nager.at/api/v3/PublicHolidays/" + y + "/" + country), country));
                } catch (java.io.IOException e) {
                    // A country it does not have, such as India: an answer too, or it would be asked again every few minutes.
                    if (!"HTTP 204".equals(e.getMessage()) && !"HTTP 404".equals(e.getMessage())) throw e;
                }
            }
            List<String[]> out = new ArrayList<>();
            if (all.ceilingKey(today) != null) out.add(next(all, today));
            return out;
        });
    }

    /** Only the ones for the whole country: which region the city is in is not known in a way that can be matched. */
    static TreeMap<LocalDate, String> holidays(String json, String country) throws org.json.JSONException {
        boolean english = ENGLISH.contains(country), theirs = false;
        for (Locale l : Locale.getAvailableLocales()) theirs |= l.getCountry().equals(country) && l.getLanguage().equals(L.code());
        TreeMap<LocalDate, String> all = new TreeMap<>();
        JSONArray days = new JSONArray(json);
        for (int i = 0; i < days.length(); i++) {
            JSONObject d = days.getJSONObject(i);
            if (!d.optBoolean("global") || !String.valueOf(d.optJSONArray("types")).contains("Public")) continue;
            String name = d.getString("name"), ours = KNOWN.get(name);
            all.putIfAbsent(LocalDate.parse(d.getString("date")), ours != null ? L.t(ours)
                    : english || theirs && !L.code().equals("en") ? d.optString("localName", name) : name);
        }
        return all;
    }

    /** Brazil's next national holiday, today included. */
    static String[] holiday(LocalDate today) {
        TreeMap<LocalDate, String> all = new TreeMap<>();
        for (int y = today.getYear(); y <= today.getYear() + 1; y++) {
            LocalDate easter = easter(y);
            all.put(LocalDate.of(y, 1, 1), "Ano-Novo");
            all.put(easter.minusDays(47), "Carnaval");
            all.put(easter.minusDays(2), "Sexta-feira Santa");
            all.put(easter, "Páscoa");
            all.put(easter.plusDays(60), "Corpus Christi");
            all.put(LocalDate.of(y, 4, 21), "Tiradentes");
            all.put(LocalDate.of(y, 5, 1), "Dia do Trabalho");
            all.put(LocalDate.of(y, 9, 7), "Independência");
            all.put(LocalDate.of(y, 10, 12), "Nossa Senhora Aparecida");
            all.put(LocalDate.of(y, 11, 2), "Finados");
            all.put(LocalDate.of(y, 11, 15), "Proclamação da República");
            all.put(LocalDate.of(y, 11, 20), "Consciência Negra");
            all.put(LocalDate.of(y, 12, 25), "Natal");
        }
        all.replaceAll((day, name) -> L.t(name));
        return next(all, today);
    }

    private static String[] next(TreeMap<LocalDate, String> all, LocalDate today) {
        LocalDate day = all.ceilingKey(today);
        long left = ChronoUnit.DAYS.between(today, day);
        String name = all.get(day);
        return new String[] {left == 0 ? L.t("Hoje: %1$s", name) : left == 1 ? L.t("%1$s é amanhã", name) : L.t("%1$s em %2$d dias", name, left),
                L.date(day)};
    }

    /** Easter Sunday in the Gregorian calendar (Meeus). */
    static LocalDate easter(int y) {
        int a = y % 19, b = y / 100, c = y % 100, d = b / 4, e = b % 4, g = (8 * b + 13) / 25;
        int h = (19 * a + b - d - g + 15) % 30, i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451, n = h + l - 7 * m + 114;
        return LocalDate.of(y, n / 31, n % 31 + 1);
    }
}
