package br.tv.agente;

import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What the agent can add to the line under the clock on Home: headlines, the dollar and the next holiday. */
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

    private static final Kept NEWS = new Kept(), MONEY = new Kept();

    private interface Source { List<String[]> read() throws Exception; }

    private Painel() { }

    /** Each {headline, detail}. Old news stay up to two hours when the internet is gone. */
    private static List<String[]> keep(Kept k, String of, Source source) {
        synchronized (k) {
            long now = System.currentTimeMillis();
            if (!k.of.equals(of)) {
                k.of = of;
                k.rows = new ArrayList<>();
                k.asked = k.read = 0;
            }
            boolean old = Math.abs(now - k.read) > FRESH;
            if (old && Math.abs(now - k.asked) > RETRY) {
                k.asked = now;
                try {
                    k.rows = source.read();
                    k.read = now;
                } catch (Exception offline) {
                    if (Math.abs(now - k.read) > 4 * FRESH) k.rows = new ArrayList<>();
                }
            }
            return k.rows;
        }
    }

    /** topic: a section of Google News, such as SPORTS, or empty for the main headlines. */
    static List<String[]> news(String topic, int most, City city) {
        if (LOCAL.equals(topic)) {
            if (city == null) return new ArrayList<>();
            List<String[]> near = keep(NEWS, city + L.code(), () -> local(city));
            return near.subList(0, Math.max(0, Math.min(most, near.size())));
        }
        String section = topic != null && topic.matches("[A-Z]{3,20}") ? "/headlines/section/topic/" + topic : "";
        List<String[]> all = keep(NEWS, section + L.code(), () -> headlines(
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

    static List<String[]> money() {
        return keep(MONEY, L.code(), () -> {
            JSONObject r = new JSONObject(Search.fetch("https://economia.awesomeapi.com.br/json/last/USD-BRL,EUR-BRL"));
            JSONObject d = r.getJSONObject("USDBRL"), e = r.getJSONObject("EURBRL");
            List<String[]> out = new ArrayList<>();
            out.add(money(d.getDouble("bid"), d.optDouble("pctChange", 0), e.getDouble("bid")));
            return out;
        });
    }

    static String[] money(double dollar, double change, double euro) {
        return new String[] {L.t("Dólar a R$ %1$.2f", dollar),
                L.t("%1$s%2$.1f%% no dia · Euro a R$ %3$.2f", change < 0 ? "−" : "+", Math.abs(change), euro)};
    }

    /** The next national holiday, today included. */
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
        LocalDate day = all.ceilingKey(today);
        long left = ChronoUnit.DAYS.between(today, day);
        String name = L.t(all.get(day));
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
