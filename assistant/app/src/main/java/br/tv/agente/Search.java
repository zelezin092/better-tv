package br.tv.agente;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Looks something up on the internet. Google does not let a free key use its search with Gemini 3, so this reads the
 * public feeds of Google News and Bing, which need no key. Only the search words are sent.
 */
final class Search {
    private static final int MOST_BYTES = 90_000, EACH = 8;
    /** The longest wait for all sources, and for the last ones once two have answered. */
    private static final long PATIENCE = 3_000, GRACE = 400;
    private static final Pattern ITEM = Pattern.compile("<item>(.*?)</item>", Pattern.DOTALL);

    private Search() { }

    /** A question whose answer changes with time, so it is worth searching before the model asks for it. */
    static boolean fresh(String question) {
        if (Notes.own(question)) return false;
        if (!L.pt()) return Phrases.fresh(question) && !Phrases.known(question);
        String q = " " + Shortcuts.plain(question) + " ";
        if (q.matches(".* (?:chov\\w+|chuva|temperatura|previsao|clima|que horas|que dia|youtube|volume) .*")) return false;
        return q.matches(".* (?:noticias?|manchetes?|placar|resultados?|jogos?|jogou|partida|campeonato|tabela|rodada|"
                + "ganhou|ganharam|venceu|cotacao|dolar|euro|bitcoin|bolsa|precos?|quanto (?:esta|custa|ta)|hoje|agora|ontem|"
                + "ultim[ao]s?|atual|atualmente|recentes?|novidades?|lancamentos?|lancou|estreia|estreou|"
                + "(?:n?esse|n?este) (?:ano|mes)|(?:n?essa|n?esta) semana|202[5-9]|pesquis\\w+|internet) .*");
    }

    /** A question about where the person is, which only a search can answer. The weather app knows its part. */
    static boolean local(String question) {
        return City.here(question) && !Notes.own(question) && !Phrases.known(question) && !(" " + Shortcuts.plain(question) + " ").matches(".* (?:chov\\w+|chuva|temperatura|previsao|clima|que horas|weather|rain) .*");
    }

    /** What to look for: the question with the year in place of "this year", which a search engine cannot place. */
    static String words(String question, int year) {
        return question.replaceAll("(?iu)\\b(?:d|n)?es[st]e ano\\b", String.valueOf(year))
                .replaceAll("(?iu)\\b(?:d|n)?o ano passado\\b|\\bano passado\\b", String.valueOf(year - 1));
    }

    static String period(String question) {
        String q = " " + Shortcuts.plain(question) + " ";
        return !q.matches(".* (?:noticias?|manchetes?|novidades?) .*") ? "qualquer" : q.contains(" hoje ") ? "hoje" : "semana";
    }

    /** Blocks. period is "hoje", "semana" or "qualquer". Throws when no source answered. */
    static String run(String words, String period) throws Exception {
        String q = URLEncoder.encode(words, "UTF-8");
        String recent = "hoje".equals(period) ? "+when:1d" : "semana".equals(period) ? "+when:7d" : "";
        String market = "&cc=" + L.country() + "&setlang=" + L.speech();
        return ask("https://news.google.com/rss/search?" + L.news() + "&q=" + q + recent,
                "https://www.bing.com/news/search?format=rss" + market + "&q=" + q,
                "https://www.bing.com/search?format=rss" + market + "&q=" + q);
    }

    /** All the sources at once, in the order of names. */
    static String ask(String... urls) throws Exception {
        String[] names = {"Notícias (título, veículo e data)", "Notícias com resumo", "Páginas da web"};
        String[] found = new String[urls.length];
        CountDownLatch left = new CountDownLatch(urls.length);
        for (int i = 0; i < urls.length; i++) {
            int n = i;
            Thread t = new Thread(() -> {
                try {
                    String list = items(fetch(urls[n]), n > 0, n < 2);
                    synchronized (found) { found[n] = list; }
                } catch (IOException | RuntimeException e) {
                    // The others may still answer.
                } finally {
                    left.countDown();
                }
            });
            t.setDaemon(true);
            t.start();
        }
        long start = System.nanoTime(), enough = 0;
        while (!left.await(40, TimeUnit.MILLISECONDS)) {
            long now = System.nanoTime();
            if (enough == 0 && enough(found)) enough = now;
            if (now - start > PATIENCE * 1_000_000 || enough != 0 && now - enough > GRACE * 1_000_000) break;
        }
        StringBuilder out = new StringBuilder();
        boolean any = false;
        synchronized (found) {
            for (int i = 0; i < found.length; i++) {
                any |= found[i] != null;
                if (found[i] != null && !found[i].isEmpty()) out.append(names[i]).append(":\n").append(found[i]);
            }
        }
        if (!any) throw new IOException("a pesquisa na internet não respondeu");
        return out.length() == 0 ? "A pesquisa não achou nada." : out.toString();
    }

    /** Two answered and one of them found something. A source that failed is no reason to hurry the others. */
    private static boolean enough(String[] found) {
        int answered = 0;
        boolean some = false;
        synchronized (found) {
            for (String f : found) {
                if (f != null) answered++;
                some |= f != null && !f.isEmpty();
            }
        }
        return answered >= 2 && some;
    }

    /** The first items of a feed, one per line. */
    static String items(String feed, boolean summary, boolean date) {
        StringBuilder out = new StringBuilder();
        Matcher m = ITEM.matcher(feed);
        for (int n = 0; n < EACH && m.find(); n++) {
            String item = m.group(1);
            out.append("- ").append(cut(tag(item, "title"), 160));
            // A page's date is when Bing read it, which says nothing about how new the page is.
            if (date) out.append(" (").append(cut(tag(item, "pubDate"), 17).trim()).append(')');
            if (summary) out.append(": ").append(cut(tag(item, "description"), 320));
            out.append('\n');
        }
        return out.toString();
    }

    private static String cut(String s, int most) { return s.length() > most ? s.substring(0, most) : s; }

    static String tag(String item, String name) {
        Matcher m = Pattern.compile("<" + name + "[^>]*>(.*?)</" + name + ">", Pattern.DOTALL).matcher(item);
        if (!m.find()) return "";
        // Twice: the text is escaped for the feed and may be a piece of a page inside it.
        String s = m.group(1).replace("<![CDATA[", "").replace("]]>", "");
        return plain(plain(s)).replaceAll("\\s+", " ").trim();
    }

    private static String plain(String s) {
        Matcher m = Pattern.compile("&#(x?)([0-9a-fA-F]{1,6});").matcher(s);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String letter;
            try {
                letter = new String(Character.toChars(Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16)));
            } catch (IllegalArgumentException e) {
                letter = " ";
            }
            m.appendReplacement(out, Matcher.quoteReplacement(letter));
        }
        m.appendTail(out);
        return out.toString().replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"").replace("&apos;", "'")
                .replace("&nbsp;", " ").replace("&amp;", "&").replaceAll("</?[a-zA-Z][^<>]*>", " ");
    }

    static String fetch(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(3_000);
            c.setReadTimeout(4_000);
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; AgenteTV)");
            if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            try (InputStream in = c.getInputStream()) {
                for (int n; out.size() < MOST_BYTES && (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            }
            return new String(out.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } finally {
            c.disconnect();
        }
    }
}
