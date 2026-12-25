package br.tv.agente;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the TV answers by itself, without a key and without the AI: the hour, the day, the weather of the chosen city, a
 * coin, a dice and one simple sum. The whole sentence has to match, so "que horas é o jogo" still goes to the AI.
 */
final class Quick {
    static final String TOOL = "resposta_rapida", TIME = "hora", DATE = "data", WEATHER = "clima", FORECAST = "previsao", RAIN = "chuva",
            RAIN_NEXT = "chuva_amanha", COIN = "moeda", DICE = "dado", SUM = "conta";

    private static final long PATIENCE = 12_000;
    private static final String TODAY = "(?: (?:(?:de |para |pra )?hoje|agora|la fora|aqui))?", TOMORROW = " (?:de |para |pra )?amanha",
            SKY = "(?:tempo|clima)", WHICH = "(?:qual (?:e )?)?(?:a )?", CHANCE = WHICH + "(?:chance|probabilidade|previsao) de chuva",
            THROW = "(?:joga|jogue|jogar|lanca|lance|lancar)";
    /** Kind and sentence, as {@link Shortcuts#plain} leaves it. */
    private static final String[][] FORMS = {
            {TIME, "(?:(?:me )?(?:diz|diga|fala|fale) |(?:voce )?sabe (?:me dizer )?)?que horas? (?:sao|e)(?: agora)?|agora sao que horas|(?:me )?(?:diz|diga|fala|fale) (?:as horas|a hora)|hora certa"},
            {DATE, "(?:que|qual) dia (?:da semana |do mes )?e hoje|hoje e que dia(?: da semana| do mes)?|que data e hoje|qual (?:e )?a data(?: de hoje)?|(?:a )?data de hoje|(?:em )?que dia (?:nos )?estamos(?: hoje)?|qual (?:e )?o dia de hoje"},
            {WEATHER, "como (?:e que )?(?:esta|ta|fica|vai estar|vai ficar) o " + SKY + TODAY + "|" + WHICH + "previsao do tempo" + TODAY + "|(?:qual (?:e )?)?(?:o )?clima" + TODAY
                    + "|(?:o )?tempo (?:de )?hoje|" + WHICH + "temperatura(?: atual)?" + TODAY + "|quantos graus (?:esta|ta|estao|tao|faz)(?: fazendo)?" + TODAY + "|(?:esta|ta) chovendo(?: agora| la fora| aqui)?"},
            {FORECAST, "como (?:vai estar|vai ficar|vai ser|fica|estara|esta|sera) o " + SKY + TOMORROW + "|" + WHICH + "previsao(?: do tempo)?" + TOMORROW + "|(?:o )?" + SKY + TOMORROW
                    + "|(?:qual (?:e |sera |vai ser )?)?(?:a )?temperatura" + TOMORROW + "|vai fazer (?:sol|frio|calor) amanha"},
            {RAIN, "(?:sera que )?(?:hoje )?vai chover(?: hoje| aqui| aqui hoje)?|chove hoje|vai ter chuva hoje|tem (?:chance|previsao) de chuva(?: (?:para |pra )?hoje)?|" + CHANCE + "(?: (?:de |para |pra )?hoje)?"},
            {RAIN_NEXT, "(?:sera que )?(?:amanha vai chover|vai chover(?: aqui)? amanha)|amanha chove|chove amanha|vai ter chuva amanha|tem (?:chance|previsao) de chuva" + TOMORROW + "|" + CHANCE + TOMORROW},
            {COIN, THROW + "(?: (?:uma|a))? moeda(?: (?:pra cima|para cima|pro alto|para o alto))?|(?:(?:tira|tire|tirar|joga|jogar|vamos tirar|vamos jogar) (?:no |um )?)?cara ou coroa"},
            {DICE, "(?:joga|jogue|jogar|lanca|lance|lancar|rola|role|rolar)(?: (?:um|o))? dado"}};
    private static final Pattern[] KINDS = new Pattern[FORMS.length];
    static {
        for (int i = 0; i < FORMS.length; i++) KINDS[i] = Pattern.compile(FORMS[i][1]);
    }

    /** On the sentence as it was said, because plain() drops the signs: exactly two whole numbers with something between them. */
    private static final Pattern NUMBERS = Pattern.compile("(\\P{Nd}*)(\\p{Nd}{1,6})(\\P{Nd}+)(\\p{Nd}{1,6})(\\P{Nd}*)"),
            // Nothing else that changes a number may be around them: no "-5", "R$ 5", "0,5", "5%" or "3!".
            BEFORE = Pattern.compile("(?:[\\p{L}\\p{M}\\s'’,:;¿¡?!.…،。、，？！؟]*[\\p{L}\\p{M}\\s:¿¡])?"), AFTER = Pattern.compile("[\\p{L}\\p{M}\\s'’,?.=…،。、，？؟＝]*"),
            WORDS = Pattern.compile("[\\p{L}\\p{M}\\s]+"),
            // These are also dates, scores and names: "24/7", "3 x 1", "4x4".
            DOUBTFUL = Pattern.compile("[-−–－/／xXх]"), ANYTHING = Pattern.compile("|what is|what s|was ist|は|は何|은|는|은 뭐야|는 뭐야|كم|是多少"),
            ASKED = Pattern.compile("(?:(?:me )?(?:diz|diga|fala|fale) )?(?:quanto|quantos)(?: que)? (?:e|da|sao) 1|qual (?:e )?o resultado de 1|(?:calcula|calcule|calcular|soma|some) 1|1(?: (?:e|da) quanto| e igual a(?: quanto)?| igual a(?: quanto)?)?");
    private static final String[] SIGNS = {"+＋", "-−–－", "xX×*✕х", "÷/／"}, JOBS = {"plus", "minus", "times", "over"};
    private static final List<List<String>> PT = List.of(List.of("mais"), List.of("menos"), List.of("vezes", "multiplicado por"), List.of("dividido por", "dividido"));

    private Quick() { }

    /** Portuguese; the sentences of the other languages are in their files. s is the question as {@link Shortcuts#plain} leaves it. */
    static Shortcuts.Command asked(String question, String s) {
        for (int i = 0; i < KINDS.length; i++) if (KINDS[i].matcher(s).matches()) return command(FORMS[i][0]);
        return sum(question);
    }

    static Shortcuts.Command command(String kind) { return new Shortcuts.Command(TOOL, "tipo", kind, ""); }

    /** One sum of two whole numbers, already done; null for anything longer, or that has no short true answer. */
    static Shortcuts.Command sum(String question) {
        Matcher m = NUMBERS.matcher(L.pt() ? question.trim().replaceAll("(?iu)[\\s,]+por favor[\\s.!]*$", "") : question.trim());
        if (!m.matches() || !BEFORE.matcher(m.group(1)).matches() || !AFTER.matcher(m.group(5)).matches()) return null;
        String around = Shortcuts.plain(m.group(1) + " 1 " + m.group(5));
        if (L.pt() ? !ASKED.matcher(around).matches() : !around.equals("1") && !Phrases.sum(around)) return null;
        String sign = m.group(3);
        // With nothing asked around it, or written together after words that can ask anything.
        if (DOUBTFUL.matcher(sign.trim()).matches() && around.equals("1") || DOUBTFUL.matcher(sign).matches() && ANYTHING.matcher(Shortcuts.plain(m.group(1) + " " + m.group(5))).matches()) return null;
        if (padded(m.group(2)) || padded(m.group(4))) return null;
        int how = operation(sign);
        String result = how < 0 ? null : result(Integer.parseInt(m.group(2)), how, Integer.parseInt(m.group(4)));
        return result == null ? null : new Shortcuts.Command(TOOL, Map.of("tipo", SUM, "resposta", result), "");
    }

    /** "007" is a code or a name. */
    private static boolean padded(String number) { return number.length() > 1 && Character.digit(number.charAt(0), 10) == 0; }

    private static int operation(String between) {
        String s = between.trim();
        for (int i = 0; i < SIGNS.length; i++) if (s.length() == 1 && SIGNS[i].contains(s)) return i;
        if (!WORDS.matcher(between).matches()) return -1;
        s = Shortcuts.plain(s);
        for (int i = 0; i < JOBS.length; i++) {
            for (String word : L.pt() ? PT.get(i) : Phrases.words(JOBS[i])) if (s.equals(word)) return i;
        }
        return -1;
    }

    private static String result(long a, int how, long b) {
        BigDecimal r;
        if (how == 3) {
            if (b == 0) return null;
            r = BigDecimal.valueOf(a).divide(BigDecimal.valueOf(b), 2, RoundingMode.HALF_UP);
            // So close to 0, two decimals are too far from the truth: 1 ÷ 150 is not 0.01.
            if (a * 10 < b && r.multiply(BigDecimal.valueOf(b)).compareTo(BigDecimal.valueOf(a)) != 0) return null;
        } else {
            r = BigDecimal.valueOf(how == 0 ? a + b : how == 1 ? a - b : a * b);
        }
        NumberFormat f = NumberFormat.getNumberInstance(L.locale());
        f.setGroupingUsed(false);
        f.setMaximumFractionDigits(2);
        return f.format(r);
    }

    /** Whether the answer may take a while: the weather app asks the internet when what it has is old. */
    static boolean slow(String kind) { return kind.equals(WEATHER) || kind.equals(FORECAST) || kind.equals(RAIN) || kind.equals(RAIN_NEXT); }

    /** Not on the main thread. */
    static String run(Context c, String kind, String done) throws InterruptedException {
        switch (kind) {
            case TIME: return L.time(LocalDateTime.now());
            case DATE: return L.date(LocalDate.now());
            case COIN: return coin(new Random());
            case DICE: return dice(new Random());
            case SUM: return done;
            default:
                if (!slow(kind)) throw new IllegalArgumentException("pergunta desconhecida");
                String items = kind.equals(WEATHER) ? "agora,chuva" : kind.equals(FORECAST) ? "amanha,chuva" : "chuva";
                return weather(kind, () -> rows(c, items), PATIENCE);
        }
    }

    /**
     * Waits for the weather app on a thread of its own: offline, each of its tries can take long, and nothing stops a
     * question to another app. What comes too late is dropped here, but the app keeps it for the next time.
     */
    static String weather(String kind, Callable<List<Row>> reading, long most) throws InterruptedException {
        try {
            return weather(kind, soon(reading, most));
        } catch (TimeoutException late) {
            return L.t("O clima está demorando para chegar. Tente de novo daqui a um minuto.");
        } catch (ExecutionException noApp) {
            return unavailable();
        }
    }

    private static List<Row> soon(Callable<List<Row>> reading, long most) throws InterruptedException, TimeoutException, ExecutionException {
        FutureTask<List<Row>> task = new FutureTask<>(reading);
        Thread t = new Thread(task, "clima");
        t.setDaemon(true);
        t.start();
        return task.get(most, TimeUnit.MILLISECONDS);
    }

    private static final String ELSEWHERE = " Se souber a cidade, procure a previsão com " + Skills.SEARCH + ". Só se também não achar, diga que o clima não está disponível agora. Nunca invente uma previsão.";

    /** Today and tomorrow for the AI's own weather tool. Not on the main thread. */
    static String forAi(Context c) throws InterruptedException { return forAi(() -> rows(c, "agora,amanha,chuva"), PATIENCE); }

    /** The same rows and the same care, told to the AI, which puts them in the person's language. */
    static String forAi(Callable<List<Row>> reading, long most) throws InterruptedException {
        List<Row> rows;
        try {
            rows = soon(reading, most);
        } catch (TimeoutException late) {
            return "O app Clima está demorando demais para responder." + ELSEWHERE;
        } catch (ExecutionException noApp) {
            rows = List.of();
        }
        Row now = find(rows, "agora");
        if (rows.isEmpty() || now != null && now.detail.isEmpty()) {
            return "O app Clima não tem a previsão agora" + (now == null ? "." : " e avisa: " + end(now.headline))
                    + ELSEWHERE;
        }
        boolean old = false;
        for (Row r : rows) old |= r.old();
        StringBuilder out = new StringBuilder(old ? "ATENÇÃO: a leitura é antiga, de até 3 horas atrás. Diga isso à pessoa e não a apresente como o tempo de agora.\n" : "");
        for (Row r : rows) {
            boolean first = old && r == now;
            out.append(first ? "Última leitura" : r.top).append(": ").append(r.headline).append(". ");
            // As in weather(): its high and low may be yesterday's.
            if (!first || find(rows, "chuva") != null) out.append(r.detail);
            out.append('\n');
        }
        return out.toString();
    }

    /** The weather app did not help: with a key, the AI may still find it on the internet. */
    static boolean nothing(String answer) { return answer.equals(unavailable()); }

    private static String unavailable() { return L.t("O clima não está disponível agora. Veja se o app Clima está instalado e abre."); }

    static String coin(Random random) { return random.nextBoolean() ? L.t("Cara.") : L.t("Coroa."); }

    static String dice(Random random) { return String.valueOf(1 + random.nextInt(6)); }

    private static final long GOOD = 30 * 60_000L;

    /** One line of the weather app, which its HomeProvider writes for the home screen. */
    static final class Row {
        final String kind, top, headline, detail;
        /** read is when the weather was read, 0 when it is not told: by a weather app from before it had read_ms, or in a notice. */
        final long start, end, read;

        Row(String kind, String top, String headline, String detail, long start, long end) { this(kind, top, headline, detail, start, end, 0); }

        Row(String kind, String top, String headline, String detail, long start, long end, long read) {
            this.kind = kind;
            this.top = top;
            this.headline = headline;
            this.detail = detail;
            this.start = start;
            this.end = end;
            this.read = read;
        }

        /**
         * A reading is good for 30 minutes, and then it is asked again half an hour after it, or at midnight if that comes
         * first. When the app could not get a new one it gives the old one, for up to three hours, and asks again in exactly
         * five minutes, or at midnight. Just before midnight only the time of the reading, which older weather apps do not
         * tell, says which of the two it is. Just after it, a reading of yesterday is old whatever its age.
         */
        boolean old() {
            long left = end - start, age = start + 1000 - read;
            if (read > 0 && age >= 0) return age >= GOOD || left > 300_900 && left <= 301_000 && end != read + GOOD;
            return left > 300_900 && left <= 301_000 || left <= 300_900 && end % 60_000 == 0;
        }
    }

    private static List<Row> rows(Context c, String items) {
        try (Cursor q = c.getContentResolver().query(Uri.parse("content://br.tv.clima.painel/turns?itens=" + items), null, null, null, null)) {
            if (q == null) throw new IllegalStateException("o app Clima não respondeu");
            return rows(q);
        }
    }

    static List<Row> rows(Cursor q) {
        List<Row> out = new ArrayList<>();
        int read = q.getColumnIndex("read_ms");
        while (q.moveToNext()) {
            out.add(new Row(text(q, "kind"), text(q, "top_line"), text(q, "headline"), text(q, "detail"),
                    q.getLong(q.getColumnIndexOrThrow("start_ms")), q.getLong(q.getColumnIndexOrThrow("end_ms")),
                    read < 0 || q.isNull(read) ? 0 : q.getLong(read)));
        }
        return out;
    }

    private static String text(Cursor q, String column) {
        String s = q.getString(q.getColumnIndexOrThrow(column));
        return s == null ? "" : s;
    }

    static String weather(String kind, List<Row> rows) {
        Row now = find(rows, "agora"), next = find(rows, "amanha"), wet = find(rows, "chuva");
        // "Weather unavailable" and "Choose a city" come in the place of the weather now, whatever was asked for.
        if (now != null && now.detail.isEmpty()) return end(aloud(now.headline));
        boolean tomorrow = kind.equals(FORECAST) || kind.equals(RAIN_NEXT);
        String chance = wet == null ? "" : number(tomorrow ? wet.detail : wet.headline), said;
        // The number is the highest of the whole day, so at night it still says "today" and not "now".
        if (!chance.isEmpty()) chance = tomorrow ? L.t("Chance de chuva amanhã: %1$s%%.", chance) : L.t("Chance de chuva hoje: %1$s%%.", chance);
        boolean old = false;
        for (Row r : rows) old |= r.old();
        if (kind.equals(RAIN) || kind.equals(RAIN_NEXT)) {
            if (chance.isEmpty()) return unavailable();
            said = chance;
        } else {
            Row row = tomorrow ? next : now;
            if (row == null) return unavailable();
            if (tomorrow) {
                String[] t = row.headline.split(" / ");
                said = aloud(row.top) + ": " + (t.length == 2 ? L.t("Máxima de %1$s, mínima de %2$s.", t[0], t[1]) : end(aloud(row.headline))) + " " + end(aloud(row.detail));
            } else if (old) {
                // Its first line says "now". Without the rain of today the reading may be from before midnight, and its high and low too.
                said = end(aloud(row.headline)) + (wet == null ? "" : " " + end(aloud(row.detail)));
            } else {
                said = aloud(row.top) + ": " + end(aloud(row.headline)) + " " + end(aloud(row.detail));
            }
            if (!chance.isEmpty()) said += " " + chance;
        }
        return old ? L.t("Última leitura, de até 3 horas atrás. %1$s", said) : said;
    }

    private static Row find(List<Row> rows, String kind) {
        for (Row r : rows) if (r.kind.equals(kind)) return r;
        return null;
    }

    private static String number(String s) {
        Matcher m = Pattern.compile("\\p{Nd}+").matcher(s);
        return m.find() ? m.group() : "";
    }

    /** The dots, bars and gaps of the screen as the pauses of a sentence. */
    private static String aloud(String s) { return s.trim().replaceAll("\\s*[·/]\\s+|\\s{2,}", ", "); }

    private static String end(String s) { return s.matches("(?s).*[.。!?]") ? s : s + "."; }
}
