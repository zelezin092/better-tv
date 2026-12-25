package br.tv.agente;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The texts and the plain commands in every language that can be chosen. */
public class LanguagesTest {
    private static final L.Files FILES = name -> new FileInputStream("src/main/assets/lingua/" + name);
    private static final String APPS = "Netflix = nf\nYouTube = yt\n";

    private static void use(String language) { L.set(new Locale(language), FILES); }

    @After public void back() { use("pt"); }

    private static String on(String said) {
        Shortcuts.Command c = Shortcuts.of(said, APPS);
        return c == null ? "IA" : c.tool + " " + new java.util.TreeMap<>(c.input);
    }

    @Test public void everyTextInTheCodeIsInTheList() throws Exception {
        Set<String> known = new HashSet<>(L.read(FILES, "pt.txt"));
        Pattern said = Pattern.compile("\\bL\\.t\\(\"((?:[^\"\\\\]|\\\\.)*)\"\\s*[,)]");
        int found = 0;
        for (File f : new File("src/main/java/br/tv/agente").listFiles()) {
            Matcher m = said.matcher(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8));
            while (m.find()) {
                String key = m.group(1).replace("\\n", "\n").replace("\\\"", "\"");
                assertTrue(f.getName() + ": " + key, known.contains(key));
                found++;
            }
        }
        assertTrue("" + found, found > 100);
    }

    @Test public void everyLanguageHasEveryText() throws Exception {
        List<String> pt = L.read(FILES, "pt.txt");
        Pattern hole = Pattern.compile("%\\d\\$[\\d.]*[sdf]|%%");
        for (String[] l : L.ALL) {
            List<String> its = L.read(FILES, l[0] + ".txt");
            assertEquals(l[0], pt.size(), its.size());
            for (int i = 0; i < pt.size(); i++) {
                List<String> a = new java.util.ArrayList<>(), b = new java.util.ArrayList<>();
                for (Matcher m = hole.matcher(pt.get(i)); m.find(); ) a.add(m.group());
                for (Matcher m = hole.matcher(its.get(i)); m.find(); ) b.add(m.group());
                java.util.Collections.sort(a);
                java.util.Collections.sort(b);
                assertEquals(l[0] + ": " + its.get(i), a, b);
            }
        }
    }

    /** Each sentence, said as it is written, does its own job and not that of another line. */
    @Test public void everyPhraseDoesItsJob() throws Exception {
        for (String[] l : L.ALL) {
            if (l[0].equals("pt")) continue;
            use(l[0]);
            for (String line : L.phrases()) {
                String[] all = line.split("\\|");
                if (Phrases.PIECES.contains(all[0])) continue;
                for (int i = 1; i < all.length; i++) {
                    String said = all[i].replace("#", "12").replace("*", "Netflix"), at = l[0] + " " + all[0] + ": " + said;
                    if (all[0].equals("yes")) {
                        assertTrue(at, Notes.yes(said));
                        continue;
                    }
                    String did = on(said);
                    assertTrue(at + " -> " + did, did.contains(expected(all[0])));
                    if (all[i].contains("#")) assertTrue(at + " -> " + did, did.contains("12"));
                    if (all[i].contains("*") && !all[0].equals("open")) assertTrue(at + " -> " + did, did.toLowerCase(Locale.ROOT).contains("netflix"));
                }
            }
        }
    }

    private static String expected(String job) {
        switch (job) {
            case "up": return "volume {acao=aumentar";
            case "down": return "volume {acao=diminuir";
            case "mute": return "volume {acao=mudo";
            case "unmute": return "volume {acao=tirar_do_mudo";
            case "pause": return "reproducao {acao=pausar";
            case "play": return "reproducao {acao=tocar";
            case "next": return "reproducao {acao=proximo";
            case "prev": return "reproducao {acao=anterior";
            case "today": return Agenda.TOOL + " {quando=hoje";
            case "tomorrow": return Agenda.TOOL + " {quando=amanha";
            case "week": return Agenda.TOOL + " {quando=semana";
            case "nextweek": return Agenda.TOOL + " {quando=" + Agenda.NEXT;
            case "time": return Quick.TOOL + " {tipo=" + Quick.TIME + "}";
            case "date": return Quick.TOOL + " {tipo=" + Quick.DATE + "}";
            case "weather": return Quick.TOOL + " {tipo=" + Quick.WEATHER + "}";
            case "forecast": return Quick.TOOL + " {tipo=" + Quick.FORECAST + "}";
            case "rain": return Quick.TOOL + " {tipo=" + Quick.RAIN + "}";
            case "rainnext": return Quick.TOOL + " {tipo=" + Quick.RAIN_NEXT + "}";
            case "coin": return Quick.TOOL + " {tipo=" + Quick.COIN + "}";
            case "dice": return Quick.TOOL + " {tipo=" + Quick.DICE + "}";
            case "warn": return Countdown.TOOL + " {acao=" + Countdown.WARN;
            case "off": return Countdown.TOOL + " {acao=" + Countdown.OFF;
            case "left": return Countdown.TOOL + " {acao=" + Countdown.LEFT;
            case "cancel": return Countdown.TOOL + " {acao=" + Countdown.CANCEL;
            case "notes": return Notes.TOOL + " {acao=" + Notes.READ;
            case "wipe": return Notes.TOOL + " {acao=" + Notes.CLEAR;
            case "remove": return Notes.TOOL + " {acao=" + Notes.REMOVE;
            case "note": return Notes.TOOL + " {acao=" + Notes.ADD;
            case "quiz": return Quiz.TOOL;
            case "story": return Story.TOOL;
            case "luck": return Luck.TOOL;
            case "youtube": return "buscar_no_youtube";
            case "settings": return "abrir_configuracoes";
            case "open": return "nf";
            default: throw new AssertionError(job);
        }
    }

    @Test public void whatIsNotACommandGoesToGemini() {
        String[][] asked = {{"en", "what is the capital of France", "open the door", "notebook prices", "I want to know about volume"},
                {"es", "cuál es la capital de Francia"}, {"fr", "quelle est la capitale de la France"}, {"de", "was ist die Hauptstadt von Frankreich"},
                {"it", "qual è la capitale della Francia"}, {"ru", "какая столица Франции"}, {"tr", "Fransa'nın başkenti neresi"},
                {"ar", "ما هي عاصمة فرنسا"}, {"zh", "法国的首都是哪里"}, {"ja", "フランスの首都はどこ"}, {"ko", "프랑스의 수도는 어디야"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) {
                assertEquals(a[i], "IA", on(a[i]));
                assertFalse(a[i], Notes.yes(a[i]));
            }
        }
    }

    @Test public void theNewsNeedTheInternet() {
        String[][] asked = {{"en", "latest news"}, {"ja", "今日のニュースは"}, {"zh", "今天有什么新闻"}, {"ko", "오늘 뉴스 알려줘"}, {"ar", "ما آخر الأخبار"}, {"ru", "Какой счёт матча"}, {"de", "Wer hat gewonnen?"}};
        for (String[] a : asked) {
            use(a[0]);
            assertTrue(a[1], Search.fresh(a[1]));
        }
    }

    /** "Search for cats on YouTube" looks for cats, not for "for cats": the longer sentence is the one that was said. */
    @Test public void onlyTheSubjectIsCutOut() {
        for (String[] l : L.ALL) {
            use(l[0]);
            for (String line : L.phrases()) {
                String[] all = line.split("\\|");
                if (all[0].equals("open") || Phrases.PIECES.contains(all[0])) continue;
                for (int i = 1; i < all.length; i++) {
                    if (!all[i].contains("*")) continue;
                    Shortcuts.Command c = Shortcuts.of(all[i].replace("*", "Netflix"), APPS);
                    String got = c.input.getOrDefault("busca", c.input.getOrDefault("tema", c.input.get("texto")));
                    assertEquals(l[0] + " " + all[i], "netflix", got.toLowerCase(Locale.ROOT));
                }
            }
        }
        use("en");
        assertEquals("cats", Shortcuts.of("Search for cats on YouTube", APPS).input.get("busca"));
        use("de");
        assertEquals("Katzen", Shortcuts.of("Suche nach Katzen auf YouTube", APPS).input.get("busca"));
    }

    /** {language, sentence, the note in it}: a note never warns, so with a time in it the AI makes a timer of it. */
    private static final String[][] REMINDERS = {
            {"en", "Remind me to take out the cake in 10 minutes", "take out the cake in 10 minutes"},
            {"en", "remind me to call mom in half an hour", "call mom in half an hour"}, {"en", "remind me to leave in an hour", "leave in an hour"},
            {"en", "Remind me to stretch in fifteen minutes", "stretch in fifteen minutes"},
            {"en", "remind me to pay the internet bill in 2 hours", "pay the internet bill in 2 hours"},
            {"en", "remind me to check the oven today in 20 minutes", "check the oven today in 20 minutes"},
            {"es", "Recuérdame sacar el pastel en 10 minutos", "sacar el pastel en 10 minutos"},
            {"es", "recuérdame en media hora sacar el pastel", "en media hora sacar el pastel"},
            {"es", "anota que llame a mamá dentro de una hora", "llame a mamá dentro de una hora"}, {"es", "recuérdame salir en quince minutos", "salir en quince minutos"},
            {"fr", "Rappelle-moi de sortir le gâteau dans 10 minutes", "sortir le gâteau dans 10 minutes"},
            {"fr", "rappelle-moi de sortir dans une heure", "sortir dans une heure"}, {"fr", "rappelle-moi de sortir dans un quart d'heure", "sortir dans un quart d'heure"},
            {"fr", "rappelle-moi de sortir dans vingt minutes", "sortir dans vingt minutes"},
            {"de", "Erinnere mich an den Kuchen in 10 Minuten", "den Kuchen in 10 Minuten"},
            {"de", "erinnere mich an den Kuchen in einer halben Stunde", "den Kuchen in einer halben Stunde"},
            {"de", "erinnere mich an den Tee in einer Viertelstunde", "den Tee in einer Viertelstunde"}, {"de", "erinnere mich an den Tee in fünf Minuten", "den Tee in fünf Minuten"},
            {"it", "Ricordami di togliere la torta tra 10 minuti", "togliere la torta tra 10 minuti"}, {"it", "ricordami di uscire tra un'ora", "uscire tra un'ora"},
            {"it", "ricordami di uscire tra mezzora", "uscire tra mezzora"}, {"it", "ricordami di uscire tra mezz'ora", "uscire tra mezz'ora"},
            {"it", "ricordami di uscire fra dieci minuti", "uscire fra dieci minuti"},
            {"ru", "Напомни мне выключить духовку через 10 минут", "выключить духовку через 10 минут"},
            {"ru", "напомни мне через час выключить духовку", "через час выключить духовку"}, {"ru", "запиши выключить духовку через пять минут", "выключить духовку через пять минут"},
            {"tr", "not al 10 dakika sonra keki çıkar", "10 dakika sonra keki çıkar"}, {"tr", "not al yarım saat sonra keki çıkar", "yarım saat sonra keki çıkar"},
            {"tr", "not al on dakika sonra keki çıkar", "on dakika sonra keki çıkar"},
            // Not for the other commands either: this one ends like a search on YouTube.
            {"tr", "not al 10 dakika sonra youtube'da ara", "10 dakika sonra youtube'da ara"},
            {"ar", "ذكرني أن أخرج الكعكة بعد 10 دقائق", "أخرج الكعكة بعد 10 دقائق"}, {"ar", "ذكرني أن أخرج الكعكة خلال 10 دقائق", "أخرج الكعكة خلال 10 دقائق"},
            {"ar", "ذكرني أن أخرج الكعكة بعد خمس دقائق", "أخرج الكعكة بعد خمس دقائق"}, {"ar", "ذكرني أن أخرج بعد ساعة", "أخرج بعد ساعة"},
            {"zh", "提醒我要10分钟后关火", "10分钟后关火"}, {"zh", "提醒我要一个小时以后关火", "一个小时以后关火"}, {"zh", "提醒我要十分钟后关火", "十分钟后关火"},
            {"ja", "10分後に火を止めるとメモして", "10分後に火を止める"}, {"ja", "一時間後に火を止めるとメモして", "一時間後に火を止める"},
            {"ko", "10분 후에 불 끄기 메모해 줘", "10분 후에 불 끄기"}, {"ko", "한 시간 뒤에 불 끄기 메모해 줘", "한 시간 뒤에 불 끄기"},
            {"pt", "Anota tirar o bolo em 10 minutos", "tirar o bolo em 10 minutos"}, {"pt", "anota pagar a conta de internet em 2 horas", "pagar a conta de internet em 2 horas"},
            {"pt", "cria um lembrete para ver o forno hoje em vinte minutos", "ver o forno hoje em vinte minutos"},
            {"pt", "Me lembra de pagar a internet daqui a meia hora.", "pagar a internet daqui a meia hora"}};

    @Test public void aReminderWithATimeIsForTheTimer() {
        for (String[] a : REMINDERS) {
            use(a[0]);
            assertEquals(a[0] + " " + a[1], "IA", on(a[1]));
        }
        use("es");
        assertEquals("timer {acao=avisar, minutos=10}", on("Recuérdame en 10 minutos"));
        use("ru");
        assertEquals("timer {acao=avisar, minutos=10}", on("Напомни мне через 10 минут"));
    }

    /** Notes work without the key: with nobody to set the timer, the note is kept and not lost. */
    @Test public void withoutTheKeyAReminderWithATimeIsKeptAsANote() {
        Set<String> all = new HashSet<>();
        for (String[] a : REMINDERS) {
            use(a[0]);
            all.add(a[0]);
            assertNull(a[1], Shortcuts.of(a[1], APPS, List.of(), true));
            Shortcuts.Command c = Shortcuts.of(a[1], APPS, List.of(), false);
            assertNotNull(a[1], c);
            assertEquals(a[1], Notes.TOOL + " {acao=anotar, texto=" + a[2] + "}", c.tool + " " + new java.util.TreeMap<>(c.input));
        }
        assertEquals("every language", L.ALL.length, all.size());
        // What else is for the AI still says that the key is missing.
        for (String[] a : new String[][] {{"en", "who won the game in 10 minutes"}, {"pt", "quem ganhou o jogo"}, {"pt", "anota na agenda reunião em 2 horas"}, {"pt", "anota quanto falta em 10 minutos"}}) {
            use(a[0]);
            assertNull(a[1], Shortcuts.of(a[1], APPS, List.of(), false));
        }
    }

    /** What is to be written down or reminded of is private: its words are not sent to Google News and Bing. */
    @Test public void aNoteIsNeverSearched() {
        List<String[]> asked = new java.util.ArrayList<>(java.util.Arrays.asList(REMINDERS));
        for (String[] a : new String[][] {{"en", "remind me in 2 hours to pay the internet bill"}, {"en", "write down buy bread near me today"}, {"es", "recuérdame pagar internet hoy"},
                {"pt", "me lembra de pagar a internet hoje"}, {"pt", "me lembra daqui a 2 horas de pagar a internet"}, {"pt", "me avisa em 2 horas para ver o jogo de hoje"},
                {"pt", "coloca um lembrete de pagar a internet hoje"}, {"pt", "anota comprar pão perto de casa em 2 horas"}, {"pt", "anota quanto custa a internet hoje"}}) asked.add(a);
        for (String[] a : asked) {
            use(a[0]);
            assertFalse(a[1], Search.fresh(a[1]));
            assertFalse(a[1], Search.local(a[1]));
        }
        use("pt");
        assertTrue(Search.fresh("quem ganhou o jogo de ontem"));
        assertTrue(Search.local("qual a melhor pizzaria perto de mim"));
    }

    /** A number or a place beside a word for time is not "in so long". */
    @Test public void aReminderIsNeverSearchedWhateverComesFirst() {
        String[][] all = {{"en", "can you remind me tomorrow to pay the internet bill today"}, {"es", "recuérdame mañana pagar internet hoy"},
                {"fr", "rappelle-moi demain de payer internet"}, {"de", "erinnere mich heute an die Internetrechnung"}, {"it", "ricordami domani di pagare internet oggi"},
                {"tr", "yarın internet faturasını ödememi hatırlat"}, {"ru", "напомни завтра оплатить интернет"}, {"ar", "ذكرني غدا بدفع فاتورة الإنترنت"},
                {"zh", "明天提醒我交今天的网费"}, {"ja", "今日のインターネット代をリマインドして"}, {"ko", "오늘 인터넷 요금 잊지 않게 해 줘"},
                {"es", "no me dejes olvidar la medicina de hoy"}, {"fr", "fais-moi penser à payer internet aujourd'hui"},
                {"it", "non farmi dimenticare la medicina di oggi"}, {"de", "lass mich die Medizin heute nicht vergessen"}, {"tr", "bugün ilacımı unutturma"},
                {"ru", "не дай мне забыть сегодня про лекарство"}, {"ar", "لا تدعني أنسى دواء اليوم"}, {"zh", "别让我忘记今天吃药"}, {"ko", "오늘 약 먹으라고 알려 줘"},
                {"pt", "me lembra amanhã de pagar a internet"}, {"pt", "você pode me lembrar de pagar a internet hoje"}, {"pt", "daqui a 10 minutos me lembra de ver o jogo"}};
        for (String[] a : all) {
            use(a[0]);
            assertFalse(a[1], Search.fresh(a[1]));
            assertFalse(a[1], Search.local(a[1]));
        }
        use("de");
        assertTrue(Search.fresh("aktuelle Nachrichten zum Unwetter in Bayern"));
    }

    @Test public void anOrdinaryNoteStaysANote() {
        for (String[] a : new String[][] {
                {"en", "write down take the pill in the morning an hour before breakfast", "take the pill in the morning an hour before breakfast"},
                {"en", "Remind me to buy bread in the morning", "buy bread in the morning"},
                {"en", "remind me to call the plumber in a couple of days", "call the plumber in a couple of days"},
                {"es", "recuérdame poner la carne en el horno 40 minutos", "poner la carne en el horno 40 minutos"},
                {"es", "recuérdame llamar en el horario de oficina", "llamar en el horario de oficina"},
                {"es", "Recuérdame comprar pan en la tienda", "comprar pan en la tienda"},
                {"es", "anota qué día viene el técnico", "qué día viene el técnico"}, {"es", "Anota que venga el técnico", "venga el técnico"},
                {"es", "anota que no sé qué comprar", "no sé qué comprar"},
                {"fr", "note être dans le train à 9 heures", "être dans le train à 9 heures"},
                {"de", "notiere Kuchen in den Ofen 40 Minuten", "Kuchen in den Ofen 40 Minuten"},
                {"it", "annota riunione tra le 2 e le 4 ore", "riunione tra le 2 e le 4 ore"},
                {"ru", "запиши поезд через Москву идёт 5 часов", "поезд через Москву идёт 5 часов"},
                {"ar", "دون خذ الدواء بعد الأكل كل 8 ساعات", "خذ الدواء بعد الأكل كل 8 ساعات"},
                {"tr", "not al toplantı 2 saat sürecek", "toplantı 2 saat sürecek"}, {"zh", "记下饭后吃药", "饭后吃药"},
                {"ja", "営業時間後に電話とメモして", "営業時間後に電話"},
                {"ko", "화분 뒤에 열쇠 있음 메모해 줘", "화분 뒤에 열쇠 있음"}, {"ko", "점심시간 후에 전화하기 메모해 줘", "점심시간 후에 전화하기"}}) {
            use(a[0]);
            assertEquals(a[1], Notes.TOOL + " {acao=anotar, texto=" + a[2] + "}", on(a[1]));
        }
    }

    /** The weather app and the clock answer these: a search would only make the person wait. */
    @Test public void theWeatherAndTheClockNeedNoSearch() {
        String[][] asked = {{"en", "Will it rain today?", "What's the weather today in my city", "what time is it now", "what day is today", "do I need an umbrella today"},
                {"es", "¿Va a llover hoy?", "qué tiempo hace en mi ciudad", "qué día es hoy", "¿Cómo está el clima hoy?", "cómo está el clima en mi ciudad", "el tiempo hoy", "el tiempo mañana en mi ciudad"},
                {"fr", "Est-ce qu'il va pleuvoir aujourd'hui ?", "Quel temps fait-il dans ma ville", "quel jour on est aujourd'hui"},
                {"de", "Regnet es heute?", "Wird es heute regnen?", "Brauche ich heute einen Regenschirm", "Wie ist das Wetter in meiner Stadt", "welcher Tag ist heute"},
                {"it", "Pioverà oggi?", "che tempo fa nella mia città", "che tempo fa oggi", "che giorno è oggi"},
                {"ru", "Будет ли сегодня дождь?", "какая сегодня погода", "какой сегодня день"},
                {"tr", "Bugün yağmur yağacak mı?", "bugün hava nasıl", "bugün hava durumu"}, {"ar", "هل ستمطر اليوم؟", "كيف الطقس اليوم", "كيف الجو اليوم", "هل سينزل المطر اليوم"},
                {"zh", "今天会下雨吗", "今天天气怎么样", "今天星期几", "今天多少度"}, {"ja", "今日は雨が降りますか", "今日雨降る？", "今日の天気は", "今日は何曜日"},
                {"ko", "오늘 비가 와?", "오늘 비 오나요", "오늘 비 올까", "오늘 날씨 어때", "오늘 무슨 요일이야"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) {
                assertFalse(a[i], Search.fresh(a[i]));
                assertFalse(a[i], Search.local(a[i]));
            }
        }
    }

    /** Names and other things that only sound like the weather are still looked up at once. */
    @Test public void whatOnlySoundsLikeTheWeatherIsSearched() {
        String[][] asked = {{"en", "latest news from Ukraine", "price of a train ticket today", "What time is the game today?", "latest season of The Umbrella Academy"},
                {"es", "¿A qué hora es el partido hoy?", "últimas noticias de El Tiempo", "pronóstico del partido de hoy"},
                {"fr", "dernières nouvelles du journal Le Temps"}, {"de", "Ergebnis Jahn Regensburg heute"}, {"it", "ospiti di Che tempo che fa oggi", "ultime notizie de Il Tempo"},
                {"ru", "когда выйдет новая серия Ну погоди", "последние новости: дождались"}, {"tr", "Türk Hava Yolları hisse fiyatı bugün"},
                {"ar", "آخر أخبار المطرب عمرو دياب", "آخر أخبار سلاح الجو اليوم"}, {"ja", "天気の子の最新情報"}, {"ko", "가수 비 오늘 뉴스", "가수 비 올해 콘서트", "가수 비 온라인 콘서트 오늘"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) assertTrue(a[i], Search.fresh(a[i]));
        }
        use("en");
        assertTrue(Search.local("events near me"));
        use("es");
        assertTrue(Search.local("qué hacer en mi ciudad en el tiempo libre"));
    }

    /** The TV writes "Disney+" and the person says "Disney Plus". */
    @Test public void aPlusInTheNameCanBeSaid() {
        String apps = "Disney+ = dp\nParamount+ = pp\nPlus Player = other\n";
        for (String[] a : new String[][] {{"pt", "Abre o Disney Plus", "dp"}, {"pt", "abre o Disney+", "dp"}, {"pt", "abre o disney", "dp"},
                {"en", "open Paramount Plus", "pp"}, {"es", "abre Disney Plus", "dp"}}) {
            use(a[0]);
            Shortcuts.Command c = Shortcuts.of(a[1], apps);
            assertNotNull(a[1], c);
            assertEquals(a[1], a[2], c.input.get("pacote"));
        }
        assertNull(Shortcuts.of("abre plus", apps + "Globo Plus = gp\n"));
    }

    @Test public void anotherLanguageIsEnglish() {
        use("sv");
        assertEquals("en", L.code());
        assertEquals("Settings", L.t("Configurações"));
        use("pt");
        assertEquals("Configurações", L.t("Configurações"));
    }

    @Test public void theLuckyChannelSearchesInTheLanguage() {
        for (String[] l : L.ALL) {
            use(l[0]);
            for (int hour = 0; hour < 24; hour++) assertNotNull(Luck.pick(hour, new java.util.ArrayList<>(), new Random(hour)));
        }
    }

    @Test public void longStoriesWithoutSpacesAreCut() {
        for (String one : new String[] {"むかしむかし、あるところにおじいさんが住んでいました。", "从前有一座山，山上有一座庙。", "字"}) {
            String all = String.join("", java.util.Collections.nCopies(200, one));
            List<String> pieces = Story.pieces(all, 220);
            assertEquals(all, String.join("", pieces));
            for (String p : pieces) assertTrue("" + p.length(), p.length() <= 220);
        }
    }
}
