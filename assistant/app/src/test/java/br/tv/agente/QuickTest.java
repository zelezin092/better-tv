package br.tv.agente;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Test;

import java.io.FileInputStream;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** What is answered at once, without a key, and what only looks like it. */
public class QuickTest {
    private static final String APPS = "Clima = cl\nWeather = we\nWetter = wt\nNetflix = nf\nYouTube = yt\n";

    private static void use(String language) { L.set(new Locale(language), name -> new FileInputStream("src/main/assets/lingua/" + name)); }

    @After public void back() { use("pt"); }

    /** The kind, the result of a sum, or the tool of another command. */
    private static String on(String said) {
        Shortcuts.Command c = Shortcuts.of(said, APPS);
        return c == null ? "IA" : !c.tool.equals(Quick.TOOL) ? c.tool : c.input.getOrDefault("resposta", c.input.get("tipo"));
    }

    private static void all(String kind, String... said) { for (String s : said) assertEquals(L.code() + ": " + s, kind, on(s)); }

    @Test public void portugueseIsUnderstood() {
        all("hora", "Que horas são?", "que horas são agora", "me diz as horas", "você sabe que horas são", "por favor, que horas são", "me fala que horas são");
        all("data", "Que dia é hoje?", "que dia da semana é hoje", "qual é a data de hoje", "hoje é que dia", "em que dia estamos", "data de hoje");
        all("clima", "Como está o tempo?", "como tá o clima hoje", "qual a previsão do tempo", "previsão do tempo para hoje", "qual é a temperatura agora", "quantos graus está fazendo",
                "clima", "está chovendo?", "temperatura", "como vai ficar o tempo hoje");
        all("previsao", "Como vai estar o tempo amanhã?", "previsão do tempo para amanhã", "previsão de amanhã", "o tempo amanhã", "clima amanhã", "vai fazer sol amanhã", "qual vai ser a temperatura amanhã");
        all("chuva", "Vai chover?", "vai chover hoje", "será que vai chover hoje", "hoje vai chover", "qual a chance de chuva", "chance de chuva hoje", "tem previsão de chuva para hoje");
        all("chuva_amanha", "Vai chover amanhã?", "vai chover amanhã por favor", "amanhã vai chover", "chance de chuva amanhã", "qual é a probabilidade de chuva para amanhã");
        all("moeda", "Joga uma moeda", "jogue uma moeda pra cima", "cara ou coroa?", "tira cara ou coroa");
        all("dado", "Joga um dado", "rola o dado", "role um dado", "lança um dado");
    }

    @Test public void whatOnlyLooksLikeItGoesOn() {
        String[][] asked = {
                {"pt", "que horas é o jogo", "que horas são em Tóquio", "que horas começa a novela", "que dia é o Natal", "que dia é hoje no Japão", "que dia é amanhã", "hoje é dia de quê", "quanto falta para o Natal",
                        "vai chover em Londres", "como está o tempo em Recife", "previsão do tempo em São Paulo amanhã", "vai chover hoje à noite", "vai chover na semana que vem", "clima organizacional", "o que é clima",
                        "previsão do jogo de amanhã", "qual a temperatura do sol", "temperatura do forno", "tempo de jogo", "quanto tempo", "joga uma moeda na fonte", "quem canta cara ou coroa", "moeda do Japão",
                        "o dado foi lançado", "joga dados comigo", "toca cara ou coroa", "vai chover dinheiro", "chove chuva", "e se vai chover amanhã"},
                {"en", "what time is the game", "what time is it in London", "what time is it in New York now", "what day is Christmas", "what day is it tomorrow", "weather in London", "what's the weather in Paris today",
                        "will it rain in London tomorrow", "will it rain tonight", "will it rain this weekend", "play Heads or Tails song", "who sings Heads or Tails", "how to flip a coin", "what is the capital of France",
                        "roll the dice lyrics", "rolling dice", "weather channel", "is it raining men", "how hot is it on the sun", "the time machine", "today's date in Japan", "it will rain tomorrow they said"},
                {"es", "a qué hora es el partido", "qué hora es en Madrid", "qué día es Navidad", "qué tiempo hace en Londres", "va a llover en Lima mañana", "el tiempo", "canción cara o cruz", "qué hora es la película",
                        "clima laboral", "va a llover esta noche"},
                {"fr", "à quelle heure est le match", "quelle heure est-il à Tokyo", "quel jour est Noël", "météo à Londres", "quel temps fait-il à Paris", "va-t-il pleuvoir à Lyon demain", "le temps des cerises",
                        "chanson pile ou face", "la météo des plages"},
                {"de", "wann ist das Spiel", "wie spät ist es in London", "welcher Tag ist Weihnachten", "Wetter in London", "wie wird das Wetter morgen in Berlin", "regnet es in Hamburg", "Kopf oder Zahl Lied",
                        "Würfel kaufen", "Wetter App"},
                {"it", "a che ora è la partita", "che ora è a Londra", "che giorno è Natale", "meteo Londra", "che tempo fa a Roma", "pioverà a Milano domani", "che tempo che fa", "canzone testa o croce", "piove canzone"},
                {"ru", "во сколько матч", "который час в Лондоне", "какой день Рождество", "погода в Лондоне", "будет ли завтра дождь в Москве", "какая погода завтра в Сочи", "песня орёл или решка", "ну погоди"},
                {"tr", "maç saat kaçta", "Londra'da saat kaç", "Noel günlerden ne", "Londra hava durumu", "yarın İzmir'de yağmur yağacak mı", "Hava Yolları", "yazı tura şarkısı", "zar atma oyunu"},
                {"ar", "متى تبدأ المباراة", "كم الساعة في لندن", "الطقس في لندن", "هل ستمطر غدا في القاهرة", "كيف الطقس في دبي", "أي يوم عيد الميلاد", "أغنية صورة أم كتابة"},
                {"zh", "比赛几点开始", "伦敦现在几点", "圣诞节是星期几", "伦敦天气怎么样", "明天北京会下雨吗", "天气之子", "掷骰子的歌", "硬币收藏"},
                {"ja", "試合は何時", "ロンドンは今何時", "クリスマスは何曜日", "ロンドンの天気", "明日の東京の天気", "明日大阪は雨が降りますか", "天気の子", "コイントスの歌", "サイコロの作り方"},
                {"ko", "경기 몇 시에 시작해", "런던 지금 몇 시야", "크리스마스 무슨 요일이야", "런던 날씨", "내일 부산에 비 와", "가수 비 나이", "동전 던지기 확률", "주사위 게임 추천", "날씨의 아이"}};
        assertEquals(L.ALL.length, asked.length);
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) assertEquals(a[0] + ": " + a[i], "IA", on(a[i]));
        }
    }

    @Test public void otherCommandsKeepTheirSentences() {
        all(Notes.TOOL, "anota que vai chover amanhã", "anota 5 + 3", "anota jogar uma moeda", "cria um lembrete ver que horas são");
        all("abrir_app", "abre o clima");
        all(Agenda.TOOL, "o que eu tenho amanhã");
        all(Countdown.TOOL, "quanto falta", "timer de 5 minutos");
        String[][] notes = {{"en", "note what time is it", "write down 5 + 3", "remind me to flip a coin"}, {"es", "anota va a llover mañana"}, {"fr", "note il va pleuvoir demain"}, {"de", "notiere Wetter morgen"},
                {"it", "annota pioverà domani"}, {"ru", "запиши погода завтра"}, {"tr", "not al yarın hava nasıl"}, {"ar", "دون الطقس غدا"}, {"zh", "记下明天会下雨吗"}, {"ja", "明日の天気とメモして"}, {"ko", "내일 날씨 메모해 줘"}};
        for (String[] a : notes) {
            use(a[0]);
            all(Notes.TOOL, Arrays.copyOfRange(a, 1, a.length));
        }
        use("en");
        all("abrir_app", "open Weather");
        all(Quiz.TOOL, "quiz about heads or tails", "quiz about 5 + 3");
        all(Story.TOOL, "tell me a story about the weather");
        all("buscar_no_youtube", "search heads or tails on youtube");
        use("de");
        all("abrir_app", "öffne Wetter");
    }

    @Test public void sumsAreDoneInEveryLanguage() {
        String[][] asked = {
                {"pt", "quanto é 12 vezes 8", "quanto dá 12 × 8?", "quanto é 12x8", "calcula 12 * 8", "12 multiplicado por 8", "Quanto é 12 vezes 8, por favor", "12 vezes 8 é igual a quanto"},
                {"en", "what is 12 times 8", "What's 12 * 8?", "how much is 12x8", "calculate 12 multiplied by 8", "12 times 8 equals", "what does 12 times 8 equal", "12×8"},
                {"es", "¿Cuánto es 12 por 8?", "cuánto es 12 multiplicado por 8", "calcula 12 × 8"}, {"fr", "combien font 12 fois 8", "12 fois 8 ça fait combien", "calcule 12 × 8", "12 multiplié par 8"},
                {"de", "Was ist 12 mal 8?", "wie viel ist 12 mal 8", "12 mal 8", "berechne 12 × 8"}, {"it", "quanto fa 12 per 8", "12 per 8", "quanto fa 12 x 8?"},
                {"ru", "сколько будет 12 умножить на 8", "сколько 12 умножить на 8"}, {"tr", "12 çarpı 8 kaç eder", "12 çarpı 8", "12 kere 8 kaç"}, {"ar", "كم يساوي 12 ضرب 8", "12 في 8", "12 × 8 يساوي كم"},
                {"zh", "12乘以8等于多少", "12乘8是多少", "12×8", "算一下12乘以8"}, {"ja", "12かける8は", "12掛ける8は何ですか", "12×8は", "12かける8を計算して"}, {"ko", "12 곱하기 8은", "12 곱하기 8은 얼마야", "12 × 8", "12곱하기8은?"}};
        assertEquals(L.ALL.length, asked.length);
        for (String[] a : asked) {
            use(a[0]);
            String want = a[0].equals("ar") ? on("12 × 8") : "96";
            assertEquals(96, Integer.parseInt(want));
            all(want, Arrays.copyOfRange(a, 1, a.length));
        }
        String[][] rest = {{"pt", "2 mais 3", "10 menos 4", "20 dividido por 4"}, {"en", "2 plus 3", "10 minus 4", "20 divided by 4"}, {"es", "2 más 3", "10 menos 4", "20 entre 4"}, {"fr", "2 plus 3", "10 moins 4", "20 divisé par 4"},
                {"de", "2 plus 3", "10 minus 4", "20 geteilt durch 4"}, {"it", "2 più 3", "10 meno 4", "20 diviso 4"}, {"ru", "2 плюс 3", "10 минус 4", "20 разделить на 4"}, {"tr", "2 artı 3", "10 eksi 4", "20 bölü 4"},
                {"ar", "2 زائد 3", "10 ناقص 4", "20 على 4"}, {"zh", "2加3", "10减4", "20除以4"}, {"ja", "2足す3", "10引く4", "20割る4"}, {"ko", "2 더하기 3", "10 빼기 4", "20 나누기 4"}};
        for (String[] a : rest) {
            use(a[0]);
            assertEquals(a[1], 5, Integer.parseInt(on(a[1])));
            assertEquals(a[2], 6, Integer.parseInt(on(a[2])));
            assertEquals(a[3], 5, Integer.parseInt(on(a[3])));
        }
    }

    @Test public void aSumIsRightOrIsNotDone() {
        all("3,33", "quanto é 10 dividido por 3");
        all("0,67", "2 ÷ 3");
        all("2,5", "quanto é 5/2");
        all("-3", "quanto é 5 - 8", "quanto é 5 menos 8");
        all("999998000001", "quanto é 999999 x 999999");
        all("8", "quanto é 10 - 2");
        all("0,05", "1 dividido por 20");
        all("0,1", "1 dividido por 10");
        all("0,11", "1 dividido por 9");
        all("0", "0 dividido por 5", "7 vezes 0");
        for (String s : new String[] {"5 dividido por 0", "1 dividido por 1000", "1 dividido por 150", "1 dividido por 11", "3 x 1", "10 - 2", "2024 - 2025", "24 / 7", "3 х 1", "quanto é 007 + 1", "quanto é 5 + 03", "00 + 1", "quanto é 1,5 + 2", "quanto é 1.5 + 2", "quanto é 2 + 1,5", "10% + 5", "5 + 10%", "quanto é 10% de 50", "2 + 3 + 4", "2 + 3 x 4", "quanto é -5 + 3",
                "quanto é menos 5 mais 3", "R$ 5 + 3", "quanto é 5 + 3!", "quanto é 5 + 3 reais", "1234567 + 1", "1.000 + 5", "quanto é 5 + -3", "24/7", "7x1", "4x4", "5-3", "Sport 2 x 1", "10:30 - 8", "2 ao quadrado",
                "raiz de 9 mais 2", "abre 2 + 2", "12 por 8", "o que é 5 + 3", ",5 + 3", "(5 + 3", "5 mais", "mais 5", "5 e 3", "2 mais 3 é igual a 6"}) {
            assertEquals(s, "IA", on(s));
        }
        use("en");
        all("3.33", "what is 10 divided by 3");
        all("96", "what is 12 times 8");
        for (String s : new String[] {"what is 9/11", "what's 24/7", "what is a 4x4", "what is 4x4", "what is 7-11", "what is minus 5 plus 3", "what is the square root of 9 plus 2", "what is 5 plus 3 dollars", "how much is $5 + 3",
                "what is 5 plus 3 times 2", "what is half of 5 plus 3", "10 / 0", "what is 5 to 3", "how much is 20 percent of 50", "what is 2 and 2"}) assertEquals(s, "IA", on(s));
        use("ja");
        all("IA", "9/11は", "9／11", "9／11は何", "3－1", "3−1", "2かける3たす4は");
        use("ko");
        all("IA", "9/11은");
        use("zh");
        all("IA", "8除2", "2加3乘4");
    }

    private static final long NOW = 1_798_100_000_000L + 12_345;
    private static final long NEW = 29 * 60_000L + 1000, OLD = 5 * 60_000L + 1000;

    private static Quick.Row now(long left) { return new Quick.Row("agora", "Recife · agora", "28°  Ensolarado", "Máx 30° · Mín 24° · Umidade 70%", NOW, NOW + left); }
    private static Quick.Row next(long left) { return new Quick.Row("amanha", "Recife · amanhã", "31° / 25°", "Chuva fraca", NOW + 1, NOW + left); }
    private static Quick.Row wet(long left, String tomorrow) { return new Quick.Row("chuva", "Recife · chuva hoje", "40% de chance de chuva", tomorrow, NOW + 3, NOW + left); }

    /** The AI's own weather tool is as honest as the answer without it. */
    @Test public void theAiIsToldWhenTheWeatherIsOld() throws Exception {
        String fresh = Quick.forAi(() -> List.of(now(NEW), next(NEW), wet(NEW, "Amanhã 80%")), 5_000);
        assertEquals("Recife · agora: 28°  Ensolarado. Máx 30° · Mín 24° · Umidade 70%\nRecife · amanhã: 31° / 25°. Chuva fraca\nRecife · chuva hoje: 40% de chance de chuva. Amanhã 80%\n", fresh);
        String old = Quick.forAi(() -> List.of(now(OLD), next(OLD), wet(OLD, "")), 5_000);
        assertTrue(old, old.startsWith("ATENÇÃO: a leitura é antiga, de até 3 horas atrás."));
        assertTrue(old, old.contains("\nÚltima leitura: 28°  Ensolarado. Máx 30°"));
        assertFalse("not as now: " + old, old.contains("· agora"));
        String late = Quick.forAi(() -> List.of(now(OLD)), 5_000);
        assertFalse("the high may be yesterday's: " + late, late.contains("Máx"));
    }

    @Test(timeout = 10_000) public void theAiIsToldWhenThereIsNoWeather() throws Exception {
        String none = "O app Clima não tem a previsão agora";
        assertTrue(Quick.forAi(() -> { throw new SecurityException("no app"); }, 5_000).startsWith(none + "."));
        assertTrue(Quick.forAi(List::of, 5_000).startsWith(none + "."));
        String offline = Quick.forAi(() -> List.of(new Quick.Row("agora", "Recife", "Sem internet para ver o clima", "", NOW, NOW + NEW)), 5_000);
        assertTrue(offline, offline.startsWith(none + " e avisa: Sem internet para ver o clima. "));
        java.util.concurrent.CountDownLatch never = new java.util.concurrent.CountDownLatch(1);
        String slow = Quick.forAi(() -> { never.await(); return List.of(now(NEW)); }, 50);
        assertTrue(slow, slow.contains("está demorando"));
        // The internet may still know: first there, and only then "not available"; and never a guess.
        for (String s : new String[] {offline, slow, Quick.forAi(List::of, 5_000)}) {
            assertTrue(s, s.contains(Skills.SEARCH) && s.indexOf(Skills.SEARCH) < s.indexOf("não está disponível") && s.contains("Nunca invente"));
        }
        for (Skills.Spec k : Skills.SPECS) if (k.name.equals("previsao_do_tempo")) assertTrue(k.description, k.description.contains(Skills.SEARCH));
        // The tool itself has no other way to the weather app.
        String tools = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("src/main/java/br/tv/agente/TvTools.java")), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(tools.contains("return Quick.forAi(activity);"));
        assertFalse(tools.contains("br.tv.clima.painel"));
    }

    @Test public void theWeatherIsSaidInASentence() {
        assertEquals("Recife, agora: 28°, Ensolarado. Máx 30°, Mín 24°, Umidade 70%. Chance de chuva hoje: 40%.", Quick.weather(Quick.WEATHER, List.of(now(NEW), wet(NEW, "Amanhã 80%"))));
        assertEquals("Recife, agora: 28°, Ensolarado. Máx 30°, Mín 24°, Umidade 70%.", Quick.weather(Quick.WEATHER, List.of(now(NEW))));
        assertEquals("Recife, amanhã: Máxima de 31°, mínima de 25°. Chuva fraca. Chance de chuva amanhã: 80%.", Quick.weather(Quick.FORECAST, List.of(next(NEW), wet(NEW, "Amanhã 80%"))));
        assertEquals("Recife, amanhã: Máxima de 31°, mínima de 25°. Chuva fraca.", Quick.weather(Quick.FORECAST, List.of(next(NEW), wet(NEW, ""))));
        assertEquals("Chance de chuva hoje: 40%.", Quick.weather(Quick.RAIN, List.of(wet(NEW, "Amanhã 80%"))));
        assertEquals("Chance de chuva amanhã: 80%.", Quick.weather(Quick.RAIN_NEXT, List.of(wet(NEW, "Amanhã 80%"))));
        use("tr");
        assertEquals("Yarın yağmur ihtimali: %80.", Quick.weather(Quick.RAIN_NEXT, List.of(wet(NEW, "Yarın %80"))));
    }

    private static Quick.Row read(long start, long end, long read) { return new Quick.Row("agora", "Recife · agora", "28°", "Máx 30°", start, end, read); }

    /** With the time of the reading, "just before midnight" is no longer a guess. */
    @Test public void theTimeOfTheReadingTellsWhetherItIsOld() {
        long min = 60_000, midnight = NOW / min * min + 120_000;
        assertFalse("read 10 minutes ago", read(NOW, midnight, NOW - 10 * min).old());
        assertEquals("Recife, agora: 28°. Máx 30°.", Quick.weather(Quick.WEATHER, List.of(read(NOW, midnight, NOW - 10 * min))));
        assertTrue("read two hours ago", read(NOW, midnight, NOW - 120 * min).old());
        assertTrue("just over half an hour", read(NOW, midnight, NOW - 30 * min).old());
        assertTrue("offline", read(NOW, NOW + 301_000, NOW - 40 * min).old());
        // Read at 23:50 and asked at 00:05 without internet: 15 minutes old, with the high and low of yesterday.
        assertTrue("yesterday's", read(NOW, NOW + 301_000, NOW - 15 * min).old());
        // A new one with five minutes to go is not the old one that asks again in five minutes.
        assertFalse("25 minutes old", read(NOW, NOW + 300_950, NOW + 300_950 - 30 * min).old());
        // Not told, or a clock that was put back: the rule from before.
        for (long unknown : new long[] {0, NOW + 60 * min}) {
            assertTrue(read(NOW, midnight, unknown).old());
            assertTrue(read(NOW, NOW + 301_000, unknown).old());
            assertFalse(read(NOW, NOW + 20 * min, unknown).old());
        }
    }

    /** Only what {@link Quick#rows} uses of a cursor, with one row. */
    private static android.database.Cursor cursor(List<String> columns, Object... row) {
        int[] at = {-1};
        return (android.database.Cursor) java.lang.reflect.Proxy.newProxyInstance(QuickTest.class.getClassLoader(), new Class<?>[] {android.database.Cursor.class}, (self, method, a) -> {
            switch (method.getName()) {
                case "moveToNext": return ++at[0] < 1;
                case "getColumnIndex": return columns.indexOf(a[0]);
                case "getColumnIndexOrThrow":
                    if (!columns.contains(a[0])) throw new IllegalArgumentException("" + a[0]);
                    return columns.indexOf(a[0]);
                case "isNull": return row[(int) a[0]] == null;
                case "getString": return (String) row[(int) a[0]];
                case "getLong": return row[(int) a[0]] == null ? 0L : (long) row[(int) a[0]];
                default: throw new UnsupportedOperationException(method.getName());
            }
        });
    }

    @Test public void theWeatherAppFromBeforeStillWorks() {
        List<String> before = List.of("kind", "top_line", "headline", "detail", "start_ms", "end_ms"), with = List.of("kind", "top_line", "headline", "detail", "start_ms", "end_ms", "read_ms");
        Quick.Row old = Quick.rows(cursor(before, "agora", "Recife", "28°", "x", NOW, NOW + NEW)).get(0);
        assertEquals(0, old.read);
        assertEquals(NOW + NEW, old.end);
        assertFalse(old.old());
        assertEquals(NOW - 5, Quick.rows(cursor(with, "agora", "Recife", "28°", "x", NOW, NOW + NEW, NOW - 5)).get(0).read);
        assertEquals("a notice", 0, Quick.rows(cursor(with, "agora", "Recife", "Offline", "", NOW, NOW + NEW, null)).get(0).read);
    }

    /** Offline the weather app gives its last reading, and after three hours only says that there is none. */
    @Test public void anOldReadingIsNeverSaidAsTheWeatherNow() {
        String old = "Última leitura, de até 3 horas atrás. ";
        assertEquals(old + "28°, Ensolarado. Máx 30°, Mín 24°, Umidade 70%. Chance de chuva hoje: 40%.", Quick.weather(Quick.WEATHER, List.of(now(OLD), wet(OLD, ""))));
        assertEquals("the high may be yesterday's", old + "28°, Ensolarado.", Quick.weather(Quick.WEATHER, List.of(now(OLD))));
        assertEquals(old + "Chance de chuva hoje: 40%.", Quick.weather(Quick.RAIN, List.of(wet(OLD, ""))));
        assertEquals(old + "Recife, amanhã: Máxima de 31°, mínima de 25°. Chuva fraca.", Quick.weather(Quick.FORECAST, List.of(next(OLD))));
        // Just before midnight both an old and a new one end at midnight.
        long midnight = NOW / 60_000 * 60_000 + 120_000;
        assertTrue(new Quick.Row("agora", "", "28°", "x", NOW, midnight).old());
        assertFalse(new Quick.Row("agora", "", "28°", "x", NOW, NOW + 120_000).old());
        assertFalse(now(NEW).old());
        for (String notice : new String[] {"Clima indisponível", "Escolha uma cidade para ver a previsão."}) {
            for (String kind : new String[] {Quick.WEATHER, Quick.FORECAST, Quick.RAIN, Quick.RAIN_NEXT}) {
                assertEquals(notice.replaceAll("\\.$", "") + ".", Quick.weather(kind, List.of(new Quick.Row("agora", "Recife", notice, "", NOW, NOW + 61_000))));
            }
        }
    }

    private static final String NONE = "O clima não está disponível agora. Veja se o app Clima está instalado e abre.";

    @Test public void withoutTheRowItSaysThatThereIsNoWeather() throws Exception {
        for (String kind : new String[] {Quick.WEATHER, Quick.FORECAST, Quick.RAIN, Quick.RAIN_NEXT}) {
            assertEquals(NONE, Quick.weather(kind, List.of()));
            assertTrue(Quick.nothing(Quick.weather(kind, List.of())));
            assertEquals(NONE, Quick.weather(kind, () -> { throw new IllegalStateException("no app"); }, 5000));
        }
        assertEquals(NONE, Quick.weather(Quick.RAIN_NEXT, List.of(wet(NEW, ""))));
        assertEquals("Chance de chuva hoje: 40%.", Quick.weather(Quick.RAIN, () -> List.of(wet(NEW, "")), 5000));
    }

    @Test public void aSlowWeatherAppIsNotWaitedForForEver() throws Exception {
        java.util.concurrent.CountDownLatch never = new java.util.concurrent.CountDownLatch(1);
        long start = System.nanoTime();
        assertEquals("O clima está demorando para chegar. Tente de novo daqui a um minuto.", Quick.weather(Quick.WEATHER, () -> {
            never.await();
            return List.of(now(NEW));
        }, 100));
        assertTrue((System.nanoTime() - start) / 1_000_000 < 3000);
        // The one still waiting does not hold the next.
        assertEquals("Chance de chuva hoje: 40%.", Quick.weather(Quick.RAIN, () -> List.of(wet(NEW, "")), 5000));
        never.countDown();
    }

    @Test public void theNameOfADiceIsNotAThrow() {
        for (String[] a : new String[][] {{"de", "Würfel"}, {"ja", "サイコロ"}, {"ko", "주사위"}, {"en", "dice"}, {"pt", "dado"}}) {
            use(a[0]);
            all("IA", a[1]);
        }
    }

    @Test public void coinAndDiceUseEverySide() {
        Set<String> coin = new HashSet<>(), dice = new HashSet<>();
        Random random = new Random(1);
        for (int i = 0; i < 500; i++) {
            coin.add(Quick.coin(random));
            dice.add(Quick.dice(random));
        }
        assertEquals(new HashSet<>(Arrays.asList("Cara.", "Coroa.")), coin);
        assertEquals(new HashSet<>(Arrays.asList("1", "2", "3", "4", "5", "6")), dice);
    }

    /** Whatever comes after "remind me", it is the person's own. */
    @Test public void aReminderIsPrivateEvenAsAQuestion() {
        String[][] mine = {{"pt", "me lembra qual remédio tomar hoje", "me lembra quem ganhou o jogo de ontem", "não me deixa esquecer de pagar a internet hoje", "não me deixe esquecer o jogo de hoje", "me lembra que amanhã tem jogo"},
                {"en", "remind me what medicine to take today", "remind me who won the game yesterday", "don't let me forget to pay the internet today", "please don’t let me forget the game today", "do not let me forget the game today"},
                {"es", "recuérdame qué medicina tomar hoy", "recuérdame cómo se llama el fontanero"}, {"fr", "rappelle-moi quel médicament prendre aujourd'hui"}, {"it", "ricordami quale medicina prendere oggi"},
                {"de", "erinnere mich, welche Medizin ich heute nehme", "kannst du mich heute an die Internetrechnung erinnern", "mich morgen an die Internetrechnung erinnern", "erinnerst du mich heute an die Internetrechnung"},
                {"ru", "напомни мне какое лекарство принять сегодня"}, {"tr", "hatırlat bana bugün hangi ilacı alacağım"}};
        for (String[] a : mine) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) {
                assertFalse(a[i], Search.fresh(a[i]));
                assertFalse(a[i], Search.local(a[i]));
            }
        }
        for (String[] a : new String[][] {{"es", "recuérdame qué medicina tomar hoy", "qué medicina tomar hoy"}, {"es", "recuérdame cómo se llama el fontanero", "cómo se llama el fontanero"},
                {"ru", "напомни мне какое лекарство принять сегодня", "какое лекарство принять сегодня"}}) {
            use(a[0]);
            Shortcuts.Command c = Shortcuts.of(a[1], APPS);
            assertEquals(a[1], Notes.TOOL, c.tool);
            assertEquals(Notes.ADD, c.input.get("acao"));
            assertEquals(a[2], c.input.get("texto"));
        }
        use("de");
        assertTrue(Search.fresh("Was interessiert mich heute an Nachrichten"));
    }
}
