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
            case "scene": return Look.TOOL + " {acao=" + Look.SCENE + ",";
            case "saver": return Look.TOOL + " {acao=";
            case "fireworks": return Look.TOOL + " {acao=" + Look.FIREWORKS;
            case "fish": return Look.TOOL + " {acao=" + Look.FISH;
            case "snake": return Look.TOOL + " {acao=" + Look.SNAKE;
            case "wallpaper": return Look.TOOL + " {acao=" + Look.WALLPAPER;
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
                    String got = c.input.getOrDefault("busca", c.input.getOrDefault("tema", c.input.getOrDefault("cena", c.input.get("texto"))));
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

    /** Plainly something to do, with no time: kept here as "write down" is, and the AI company never sees it. */
    private static final String[][] PLAIN = {
            {"pt", "me lembra de limpar o quarto", "limpar o quarto"},
            {"pt", "me lembra de comprar uma pizza para a Ana", "comprar uma pizza para a Ana"},
            {"en", "can you remind me to buy a cake", "buy a cake"},
            {"de", "erinnere mich daran, ein Brot zu kaufen", "ein Brot zu kaufen"},
            {"ru", "напомни позвонить семье", "позвонить семье"},
            {"ko", "열쇠 사라고 알려 줘", "열쇠 사라고"},
            {"it", "puoi ricordarmi di comprare un litro d'olio", "comprare un litro d'olio"},
            {"fr", "rappelle-moi d'acheter du jus d'orange", "acheter du jus d'orange"},
            {"fr", "rappelez-moi de presser un jus d'orange", "presser un jus d'orange"},
            {"fr", "tu peux me rappeler d’appeler Zoé", "appeler Zoé"},
            {"pt", "me lembra de comprar leite", "comprar leite"},
            {"pt", "Me lembre de pagar a conta de luz.", "pagar a conta de luz"},
            {"pt", "me lembra para ligar para a mãe", "ligar para a mãe"},
            {"pt", "por favor, me lembra de comprar pão", "comprar pão"},
            {"pt", "você pode me lembrar de comprar leite?", "comprar leite"},
            {"pt", "não me deixa esquecer de comprar leite", "comprar leite"},
            {"pt", "me lembra que eu preciso comprar leite", "comprar leite"},
            {"pt", "lembra-me de comprar leite", "comprar leite"},
            {"en", "please remind me to buy milk", "buy milk"},
            {"en", "can you remind me to buy milk?", "buy milk"},
            {"en", "could you please remind me to call mom", "call mom"},
            {"en", "don't let me forget to buy milk", "buy milk"},
            {"en", "remind me that I need to buy milk", "buy milk"},
            {"es", "recuérdeme comprar leche", "comprar leche"},
            {"es", "por favor recuérdame comprar leche", "comprar leche"},
            {"es", "¿puedes recordarme comprar leche?", "comprar leche"},
            {"es", "no me dejes olvidar comprar leche", "comprar leche"},
            {"fr", "rappelle-moi d'acheter du lait", "acheter du lait"},
            {"fr", "tu peux me rappeler d'acheter du lait ?", "acheter du lait"},
            {"fr", "rappelez-moi de payer la facture", "payer la facture"},
            {"fr", "ne me laisse pas oublier d'acheter du lait", "acheter du lait"},
            {"fr", "fais-moi penser à acheter du lait", "acheter du lait"},
            {"de", "erinnere mich daran, Milch zu kaufen", "Milch zu kaufen"},
            {"de", "kannst du mich daran erinnern, Milch zu kaufen", "Milch zu kaufen"},
            {"it", "puoi ricordarmi di comprare il latte?", "comprare il latte"},
            {"it", "per favore ricordami di comprare il latte", "comprare il latte"},
            {"it", "non farmi dimenticare di comprare il latte", "comprare il latte"},
            {"ru", "напомни купить молоко", "купить молоко"},
            {"ru", "напомните мне купить молоко", "купить молоко"},
            {"ru", "можешь напомнить мне купить молоко?", "купить молоко"},
            {"ru", "не дай мне забыть купить молоко", "купить молоко"},
            {"tr", "süt almayı hatırlat", "süt almayı"},
            {"tr", "bana süt almamı hatırlat", "süt almamı"},
            {"tr", "süt almayı unutturma", "süt almayı"},
            {"ar", "ذكرني بأن أشتري الحليب", "أشتري الحليب"},
            {"ar", "لا تدعني أنسى أن أشتري الحليب", "أشتري الحليب"},
            {"zh", "提醒我买牛奶", "买牛奶"},
            {"zh", "请提醒我买牛奶", "买牛奶"},
            {"zh", "别让我忘了买牛奶", "买牛奶"},
            {"ja", "牛乳を買うことをリマインドして", "牛乳を買う"},
            {"ja", "牛乳を買うようにリマインドして", "牛乳を買う"},
            {"ja", "牛乳を買うのを忘れないようにして", "牛乳を買う"},
            {"ko", "우유 사는 거 잊지 않게 해 줘", "우유 사는 거"},
            {"ko", "우유 사라고 알려 줘", "우유 사라고"},
            {"ko", "우유 사기 리마인드해 줘", "우유 사기"},
            {"pt", "me lembra de não esquecer a chave", "não esquecer a chave"},
            {"pt", "me lembra de levar o lixo para fora", "levar o lixo para fora"},
            {"en", "please remind me to take the keys", "take the keys"},
            {"fr", "rappelle-moi d'appeler Anne", "appeler Anne"},
            {"fr", "peux-tu me rappeler de ne pas oublier les clés", "ne pas oublier les clés"},
            {"de", "erinnere mich daran, die Schlüssel mitzunehmen", "die Schlüssel mitzunehmen"},
            {"it", "puoi ricordarmi di chiamare Anna", "chiamare Anna"},
            {"ru", "напомни позвонить Анне", "позвонить Анне"},
            {"tr", "annemi aramamı hatırlat", "annemi aramamı"},
            {"ar", "ذكرني بأن أتصل بأمي", "أتصل بأمي"},
            {"zh", "提醒我给妈妈打电话", "给妈妈打电话"},
            {"ja", "母に電話することをリマインドして", "母に電話する"},
            {"ko", "엄마한테 전화하라고 알려 줘", "엄마한테 전화하라고"},
            {"fr", "rappelle-moi d'appeler Zoé", "appeler Zoé"}};

    /** With a time (the AI sets the timer), a question, or something to be told and not to do: as before, for the AI. */
    private static final String[][] NOT_PLAIN = {
            {"pt", "me lembra de ligar para a Ana às dezoito"},
            {"pt", "me lembra de ligar para a Ana às vinte"},
            {"pt", "me lembra de ligar para a Ana pras 8"},
            {"pt", "me lembra de ligar para a Ana lá pras oito"},
            {"pt", "me lembra de ligar para a Ana por volta das 8"},
            {"pt", "me lembra de ligar para a Ana perto das 8"},
            {"pt", "me lembra de ligar para a Ana quinze pras nove"},
            {"pt", "me lembra de olhar o forno em quarenta"},
            {"pt", "me lembra de ligar para a Ana após o jogo"},
            {"pt", "me lembra de ligar para a Ana às ٨"},
            {"pt", "me lembra de Neymar gols"},
            {"pt", "me lembra de neymar gols"},
            {"pt", "me lembra de Omar Sy filmes"},
            {"pt", "me lembra de Altair em campo"},
            {"en", "can you remind me to check the oven in 20"},
            {"en", "can you remind me to check the oven in 45"},
            {"en", "can you remind me to check the oven in 90 seconds"},
            {"en", "can you remind me to call mom at quarter to nine"},
            {"en", "can you remind me to call mom at seventeen"},
            {"en", "can you remind me to call mom at kickoff"},
            {"en", "can you remind me to call mom shortly"},
            {"en", "can you remind me to call mom at ٨"},
            {"es", "puedes recordarme llamar a Ana sobre las 8"},
            {"es", "puedes recordarme llamar a Ana para las 8"},
            {"es", "puedes recordarme llamar a Ana a eso de las diez"},
            {"es", "puedes recordarme mirar el horno en 30 segundos"},
            {"es", "puedes recordarme llamar a Ana ahorita"},
            {"es", "puedes recordarme llamar a Ana el quince"},
            {"es", "recuérdeme Javier Bardem películas"},
            {"es", "recuérdeme javier bardem películas"},
            {"es", "recuérdeme Baltasar Garzón"},
            {"es", "recuérdeme Almodóvar películas"},
            {"es", "recuérdeme Aitor películas"},
            {"fr", "rappelle-moi d'appeler Anne vers huit"},
            {"fr", "rappelle-moi d'éteindre le four dans 20"},
            {"fr", "rappelle-moi d'éteindre le four dans 30 secondes"},
            {"fr", "rappelle-moi d'appeler Anne à la pause"},
            {"fr", "rappelle-moi d'hier"},
            {"fr", "fais-moi penser à la mer"},
            {"de", "erinnere mich daran, gegen 8 Oma anzurufen"},
            {"de", "erinnere mich daran, in 45 den Ofen auszumachen"},
            {"de", "erinnere mich daran, in 30 Sekunden den Ofen auszumachen"},
            {"de", "erinnere mich daran, in der Pause Oma anzurufen"},
            {"it", "puoi ricordarmi di chiamare Anna verso le 8"},
            {"it", "puoi ricordarmi di chiamare Anna per le 20"},
            {"it", "puoi ricordarmi di chiamare Anna dopodomani"},
            {"it", "puoi ricordarmi di chiamare Anna nel weekend"},
            {"ru", "напомни позвонить Анне около 8"},
            {"ru", "напомни позвонить Анне в полвосьмого"},
            {"ru", "напомни позвонить Анне в тринадцать"},
            {"ru", "напомни позвонить Анне на выходных"},
            {"ru", "напомни позвонить Анне в марте"},
            {"ru", "напомни новости"},
            {"ru", "напомни стоимость"},
            {"tr", "8 gibi annemi aramamı hatırlat"},
            {"tr", "film bittiğinde annemi aramamı hatırlat"},
            {"ar", "ذكرني بأن أتصل بأمي في الثامنة"},
            {"ar", "ذكرني بأن أتصل بأمي بكرة"},
            {"ar", "ذكرني بأن أطفئ الفرن في 30 ثانية"},
            {"ar", "ذكرني بأن أتصل بأمي في ٨"},
            {"ja", "八じに母に電話することをリマインドして"},
            {"ja", "食事のあとに薬を飲むことをリマインドして"},
            {"ja", "８じに母に電話することをリマインドして"},
            {"ko", "여덟시 반에 엄마한테 전화하라고 알려 줘"},
            {"ko", "조금 있다가 엄마한테 전화하라고 알려 줘"},
            {"ko", "곧 엄마한테 전화하라고 알려 줘"},
            {"zh", "提醒我关火一刻钟内"},
            {"zh", "请提醒我打电话给妈妈一刻钟内"},
            {"zh", "提醒我取款密码"}, {"zh", "提醒我做红烧肉的做法"}, {"zh", "提醒我吃药的剂量"}, {"ru", "напомни должность"}, {"ru", "напомни честь"},
            {"zh", "提醒我做蛋糕的步骤"},
            {"zh", "提醒我交通规则"},
            {"zh", "提醒我写作业的方法"},
            {"zh", "提醒我做蛋糕的方式"},
            {"zh", "提醒我打比赛的球队"},
            {"pt", "me lembra de tirar o bolo em 10 minutos"},
            {"pt", "me lembra em 10 minutos de tirar o bolo"},
            {"pt", "me lembra amanhã de pagar a conta"},
            {"pt", "me lembra de pagar a conta amanhã"},
            {"pt", "me lembra de tomar o remédio às 8"},
            {"pt", "me lembra de ligar para a Ana quando o jogo acabar"},
            {"pt", "me lembra quem ganhou o jogo"},
            {"pt", "me lembra que horas é o jogo"},
            {"pt", "me lembra de quem é essa música"},
            {"pt", "me lembra quando é o jogo"},
            {"pt", "me lembra o que é um buraco negro"},
            {"pt", "me lembra do dentista"},
            {"pt", "me lembra da história do Brasil"},
            {"pt", "me lembra que o aluguel venceu"},
            {"en", "remind me to take out the cake in 10 minutes"},
            {"en", "can you remind me to take out the cake in 10 minutes"},
            {"en", "remind me in 10 minutes to take out the cake"},
            {"en", "please remind me to buy milk tomorrow"},
            {"en", "can you remind me to take my pill at 8"},
            {"en", "remind me tomorrow to buy milk"},
            {"en", "don't let me forget to call mom when the game ends"},
            {"en", "remind me what the capital of France is"},
            {"en", "remind me when the game starts"},
            {"en", "can you remind me who won the game"},
            {"en", "can you remind me how to cook rice"},
            {"en", "remind me about the dentist"},
            {"en", "remind me that the rent is due"},
            {"es", "recuérdame sacar el pastel en 10 minutos"},
            {"es", "¿puedes recordarme sacar el pastel en 10 minutos?"},
            {"es", "puedes recordarme pagar la luz mañana"},
            {"es", "recuérdeme tomar la pastilla a las 8"},
            {"es", "puedes recordarme quién ganó el partido"},
            {"es", "puedes recordarme cuándo es el partido"},
            {"es", "puedes recordarme la letra de la canción"},
            {"es", "recuérdeme el dentista"},
            {"fr", "rappelle-moi de sortir le gâteau dans 10 minutes"},
            {"fr", "rappelle-moi d'éteindre le four dans 10 minutes"},
            {"fr", "rappelle-moi demain d'acheter du lait"},
            {"fr", "rappelle-moi d'acheter du lait demain"},
            {"fr", "tu peux me rappeler de prendre le médicament à 8h"},
            {"fr", "rappelle-moi qui a gagné le match"},
            {"fr", "rappelle-moi d'où vient cette chanson"},
            {"fr", "rappelle-moi quand commence le match"},
            {"fr", "rappelle-moi le dentiste"},
            {"fr", "rappelle-moi que le loyer est dû"},
            {"de", "erinnere mich an den Kuchen in 10 Minuten"},
            {"de", "erinnere mich daran, in 10 Minuten den Kuchen rauszuholen"},
            {"de", "erinnere mich morgen an die Rechnung"},
            {"de", "erinnere mich daran, morgen Milch zu kaufen"},
            {"de", "erinnere mich daran, um 8 die Tablette zu nehmen"},
            {"de", "erinnere mich, wer das Spiel gewonnen hat"},
            {"de", "erinnere mich daran, wer gewonnen hat"},
            {"de", "erinnere mich, wann das Spiel ist"},
            {"de", "kannst du mich an den Namen des Schauspielers erinnern"},
            {"de", "kannst du mich an die Rechnung erinnern"},
            {"it", "ricordami di togliere la torta tra 10 minuti"},
            {"it", "puoi ricordarmi di togliere la torta tra 10 minuti"},
            {"it", "ricordami domani di comprare il latte"},
            {"it", "puoi ricordarmi di comprare il latte domani"},
            {"it", "puoi ricordarmi di prendere la pillola alle 8"},
            {"it", "ricordami chi ha vinto la partita"},
            {"it", "ricordami quando inizia la partita"},
            {"it", "ricordami il dentista"},
            {"ru", "напомни мне выключить духовку через 10 минут"},
            {"ru", "напомни выключить духовку через 10 минут"},
            {"ru", "напомни купить молоко завтра"},
            {"ru", "напомни завтра купить молоко"},
            {"ru", "напомни принять таблетку в 8"},
            {"ru", "напомни кто выиграл матч"},
            {"ru", "напомни когда начинается матч"},
            {"ru", "напомни сюжет фильма"},
            {"ru", "напомни про стоматолога"},
            {"tr", "10 dakika sonra keki çıkarmamı hatırlat"},
            {"tr", "yarın süt almamı hatırlat"},
            {"tr", "saat 8'de ilacımı almamı hatırlat"},
            {"tr", "maçı kimin kazandığını hatırlat"},
            {"tr", "hatırlat bana kim kazandı"},
            {"tr", "maçın ne zaman olduğunu hatırlat"},
            {"tr", "filmin adını hatırlat"},
            {"tr", "faturayı hatırlat"},
            {"ar", "ذكرني أن أخرج الكعكة بعد 10 دقائق"},
            {"ar", "ذكرني بأن أخرج الكعكة بعد 10 دقائق"},
            {"ar", "ذكرني غدا أن أشتري الحليب"},
            {"ar", "ذكرني بأن أشتري الحليب غدا"},
            {"ar", "ذكرني من فاز في المباراة"},
            {"ar", "ذكرني متى تبدأ المباراة"},
            {"ar", "ذكرني بشراء الحليب"},
            {"ar", "ذكرني باسم الممثل"},
            {"zh", "提醒我10分钟后关火"},
            {"zh", "10分钟后提醒我关火"},
            {"zh", "明天提醒我买牛奶"},
            {"zh", "提醒我明天买牛奶"},
            {"zh", "提醒我八点吃药"},
            {"zh", "提醒我谁赢了比赛"},
            {"zh", "提醒我比赛什么时候开始"},
            {"zh", "提醒我那个演员的名字"},
            {"ja", "10分後に火を止めることをリマインドして"},
            {"ja", "明日牛乳を買うことをリマインドして"},
            {"ja", "8時に薬を飲むことをリマインドして"},
            {"ja", "誰が勝ったかリマインドして"},
            {"ja", "試合がいつ始まるか思い出させて"},
            {"ja", "俳優の名前を思い出させて"},
            {"ja", "試合の結果をリマインドして"},
            {"ko", "10분 후에 불 끄라고 알려 줘"},
            {"ko", "내일 우유 사라고 알려 줘"},
            {"ko", "8시에 약 먹으라고 알려 줘"},
            {"ko", "누가 이겼는지 상기시켜 줘"},
            {"ko", "경기 언제 시작하는지 알려 줘"},
            {"ko", "배우 이름 상기시켜 줘"},
            {"ko", "경기 결과 리마인드해 줘"},
            {"pt", "me lembra de fazer o bolo no Natal"},
            {"pt", "me lembra de tomar o remédio às oito e meia"},
            {"pt", "me lembra de tomar o remédio daqui a pouco"},
            {"pt", "me lembra de tirar o bolo em meia hora"},
            {"pt", "me lembra de ligar para a Ana no dia 5"},
            {"pt", "me lembra de ligar para a Ana na segunda"},
            {"pt", "me lembra de ligar para a Ana no fim do jogo"},
            {"pt", "me lembra de ligar para a Ana ao chegar em casa"},
            {"pt", "me lembra de ligar para a Ana às 20h30"},
            {"pt", "me lembra de como fazer bolo"},
            {"pt", "me lembra de qualquer filme do Tom Hanks"},
            {"pt", "me lembra de um filme de terror"},
            {"pt", "me lembra de olhar o forno em cinco"},
            {"en", "can you remind me to call mom at Christmas"},
            {"en", "can you remind me to call mom at half past eight"},
            {"en", "can you remind me to call mom in five"},
            {"en", "can you remind me to call mom at halftime"},
            {"en", "can you remind me to call mom on my birthday"},
            {"en", "can you remind me to call mom at 8:30"},
            {"en", "don't let me forget to check the oven in a bit"},
            {"en", "don't let me forget to call mom at dinner"},
            {"es", "puedes recordarme llamar a Ana en media hora"},
            {"es", "puedes recordarme llamar a Ana en Navidad"},
            {"es", "puedes recordarme llamar a Ana en un rato"},
            {"es", "puedes recordarme el lugar del partido"},
            {"es", "puedes recordarme llamar a Ana al llegar a casa"},
            {"fr", "rappelle-moi d'autres films de cet acteur"},
            {"fr", "fais-moi penser à Paul"},
            {"fr", "tu peux me rappeler de notre rendez-vous"},
            {"fr", "rappelle-moi d'appeler Anne à Noël"},
            {"fr", "rappelle-moi d'appeler Anne dans une demi-heure"},
            {"fr", "rappelle-moi d'appeler Anne à huit heures"},
            {"de", "erinnere mich daran, an Weihnachten Oma anzurufen"},
            {"de", "erinnere mich daran, in einer halben Stunde Oma anzurufen"},
            {"de", "erinnere mich daran, zu Hause Oma anzurufen"},
            {"de", "erinnere mich daran, dass die Miete fällig ist"},
            {"it", "mi ricordi di quella canzone"},
            {"it", "mi ricordi di chiamare Anna a Natale"},
            {"it", "puoi ricordarmi di chiamare Anna tra mezz'ora"},
            {"it", "puoi ricordarmi di chiamare Anna quando arrivo"},
            {"ru", "напомни позвонить Анне на Новый год"},
            {"ru", "напомни позвонить Анне через полчаса"},
            {"ru", "напомни позвонить Анне в пять"},
            {"ru", "напомни мать Пушкина"},
            {"ru", "напомни часть первую"},
            {"tr", "yarım saat sonra annemi aramamı hatırlat"},
            {"tr", "eve gelince annemi aramamı hatırlat"},
            {"tr", "bayramda annemi aramamı hatırlat"},
            {"tr", "saat sekizde annemi aramamı hatırlat"},
            {"ar", "ذكرني بأن الإيجار مستحق"},
            {"ar", "ذكرني بأن أتصل بأمي في العيد"},
            {"ar", "ذكرني بأن أتصل بأمي الساعة الثامنة"},
            {"ar", "ذكرني بأن أتصل بأمي بعد نصف ساعة"},
            {"zh", "提醒我圣诞节给妈妈打电话"},
            {"zh", "提醒我半小时后关火"},
            {"zh", "提醒我关于会议的事"},
            {"zh", "提醒我吃过的餐厅"},
            {"ja", "クリスマスに母に電話することをリマインドして"},
            {"ja", "帰ったら母に電話することをリマインドして"},
            {"ja", "三十分後に母に電話することをリマインドして"},
            {"ja", "彼が映画に出ていることを思い出させて"},
            {"ko", "크리스마스에 엄마한테 전화하라고 알려 줘"},
            {"ko", "삼십 분 뒤에 엄마한테 전화하라고 알려 줘"},
            {"ko", "집에 가면 엄마한테 전화하라고 알려 줘"},
            {"ko", "경기가 끝나면 전화하라고 알려 줘"},
            {"ko", "여덟 시에 엄마한테 전화하라고 알려 줘"},
            {"de", "erinner mich an die Rechnung"},
            // The clock alone tells the time.
            {"en", "please remind me to call mom 8pm"}, {"fr", "rappelle-moi d'appeler Anne vers 8h"},
            {"de", "erinner mich an den Namen des Schauspielers"},
            {"it", "ricordami che devo comprare il latte"}};

    @Test public void aReminderWithoutATimeStaysOnThisTv() {
        Set<String> all = new HashSet<>();
        for (String[] a : PLAIN) {
            use(a[0]);
            all.add(a[0]);
            for (boolean key : new boolean[] {true, false}) {
                Shortcuts.Command c = Shortcuts.of(a[1], APPS, List.of(), key);
                assertNotNull(a[0] + " " + a[1], c);
                assertEquals(a[1], Notes.TOOL + " {acao=anotar, texto=" + a[2] + "}", c.tool + " " + new java.util.TreeMap<>(c.input));
            }
            assertTrue(a[1], Notes.own(a[1]));
            assertFalse(a[1], Search.fresh(a[1]) || Search.local(a[1]));
        }
        assertEquals("every language", L.ALL.length, all.size());
    }

    /** No list of times is ever complete: a reminder kept as a note always says that the TV will not warn. */
    @Test public void aReminderKeptAsANoteSaysThatTheTvWillNotWarn() {
        List<String[]> asked = new java.util.ArrayList<>(java.util.Arrays.asList(PLAIN));
        // The forms from before, which take any time but the minutes and hours.
        for (String[] a : new String[][] {{"en", "remind me to call mom at 8"}, {"es", "recuérdame llamar a mamá mañana"}, {"fr", "rappelle-moi de payer demain"}, {"de", "erinnere mich an den Zahnarzt morgen"},
                {"it", "ricordami di pagare domani"}, {"ru", "напомни мне позвонить маме завтра"}, {"ar", "ذكرني أن أتصل بأمي غدا"}, {"zh", "提醒我要明天买牛奶"}, {"pt", "lembrete: pagar a conta amanhã"}, {"pt", "cria um lembrete para pagar a conta"}}) asked.add(a);
        for (String[] a : asked) {
            use(a[0]);
            String warning = L.t("A TV não vai avisar: isso só fica escrito na tela inicial.");
            for (boolean key : new boolean[] {true, false}) {
                Shortcuts.Command c = Shortcuts.of(a[1], APPS, List.of(), key);
                assertNotNull(a[1], c);
                String text = c.input.get("texto"), noted = Notes.apply(new java.util.ArrayList<>(), Notes.ADD, text);
                assertEquals(a[1], noted + " " + warning, Notes.answer(noted, a[1], text, key ? null : "KEY"));
                String again = Notes.apply(new java.util.ArrayList<>(List.of(text)), Notes.ADD, text);
                assertEquals(a[1], again + " " + warning, Notes.answer(again, a[1], text, key ? null : "KEY"));
            }
        }
        // Not kept, nothing to say; and the missing key only where it is why there is no timer.
        use("en");
        String warning = L.t("A TV não vai avisar: isso só fica escrito na tela inicial."), timed = "remind me to take out the cake in 10 minutes", cake = "take out the cake in 10 minutes";
        assertEquals("full", Notes.answer("full", "remind me to buy milk", "buy milk", null));
        assertEquals(L.t("Anotado: %1$s.", cake) + " " + warning + " KEY", Notes.answer(L.t("Anotado: %1$s.", cake), timed, cake, "KEY"));
    }

    /** "Write down" with a reminder inside, and what the AI kept before it went silent. */
    @Test public void aReminderInOtherWordsStillSaysThatNothingWarns() {
        for (String[] a : new String[][] {{"pt", "anota um lembrete: comprar pão"}, {"pt", "deixa um bilhete me lembra de comprar pão"}, {"en", "write down remind me to buy milk"},
                {"en", "make a note to remind me about the rent"}}) {
            use(a[0]);
            Shortcuts.Command c = Shortcuts.of(a[1], APPS, List.of(), true);
            assertNotNull(a[1], c);
            String text = c.input.get("texto"), noted = Notes.apply(new java.util.ArrayList<>(), Notes.ADD, text), warning = L.t("A TV não vai avisar: isso só fica escrito na tela inicial.");
            assertEquals(a[1], noted + " " + warning, Notes.answer(noted, a[1], text, null));
            assertEquals(a[1], noted + " " + warning, Notes.alone(noted, Notes.kept(noted, text)));
            assertEquals("something else", Notes.alone("something else", Notes.kept("something else", text)));
        }
    }

    @Test public void aReminderThatIsWrittenDownSaysItToo() {
        Set<String> all = new HashSet<>();
        for (String[] a : new String[][] {
                {"en", "note a reminder to buy milk"},
                {"en", "write down a reminder to buy milk"},
                {"es", "anota un recordatorio comprar pan"},
                {"fr", "note un rappel acheter du lait"},
                {"de", "notiere eine Erinnerung Milch kaufen"},
                {"it", "annota un promemoria comprare il latte"},
                {"ru", "запиши напоминание купить молоко"},
                {"tr", "not al hatırlatıcı süt al"},
                {"ar", "اكتب ملاحظة تذكير بشراء الحليب"},
                {"zh", "记下提醒买牛奶"},
                {"ja", "牛乳を買うリマインダーをメモして"},
                {"ko", "우유 사기 알림 메모해 줘"},
                {"pt", "anota para eu me lembrar de comprar pão"},
                {"pt", "anota não me deixa esquecer de comprar pão"},
                {"pt", "anota outro lembrete comprar pão"},
                {"pt", "anota e me lembra de comprar pão"},
                {"pt", "anota me avisa de comprar pão"},
                {"pt", "anota pra eu não esquecer de comprar pão"},
                {"pt", "anota pra mim lembrar de comprar pão"},
                {"pt", "anota não me deixes esquecer de comprar pão"},
                {"pt", "anota pra não esquecer de comprar pão"},
                {"pt", "anota para não me esquecer de comprar pão"},
                {"pt", "anota pra lembrar de comprar pão"},
                {"pt", "anota pra gente não esquecer de comprar pão"},
                {"pt", "anota comprar pão pra eu não esquecer"}}) {
            use(a[0]);
            all.add(a[0]);
            Shortcuts.Command c = Shortcuts.of(a[1], APPS, List.of(), true);
            assertNotNull(a[1], c);
            assertEquals(a[1], Notes.ADD, c.input.get("acao"));
            String noted = Notes.apply(new java.util.ArrayList<>(), Notes.ADD, c.input.get("texto"));
            assertEquals(a[1], noted + " " + L.t("A TV não vai avisar: isso só fica escrito na tela inicial."), Notes.answer(noted, a[1], c.input.get("texto"), null));
        }
        assertEquals("every language", L.ALL.length, all.size());
    }

    /** "Reminder" alone makes nothing private: a question about it is searched as any other. */
    @Test public void aQuestionAboutRemindersIsStillSearched() {
        for (String[] a : new String[][] {
                {"en", "what is the best reminder app price today"},
                {"es", "cuál es el precio de la app recordatorio hoy"},
                {"fr", "quel est le prix du rappel de vaccin aujourd'hui"},
                {"de", "was kostet die Erinnerung App heute"},
                {"it", "qual è il prezzo della app promemoria oggi"},
                {"ru", "сколько стоит приложение напоминания сегодня"},
                {"ar", "كم سعر تطبيق تذكير اليوم"},
                {"zh", "今天提醒应用的价格是多少"},
                {"ja", "今日のリマインダーアプリの価格は"},
                {"ko", "오늘 알림 앱 가격이 얼마야"}}) {
            use(a[0]);
            assertFalse(a[1], Notes.own(a[1]));
            assertTrue(a[1], Search.fresh(a[1]));
        }
    }

    @Test public void whatIsOnlyWrittenDownSaysNothingOfWarning() throws Exception {
        for (String[] a : new String[][] {{"pt", "anota comprar pão"}, {"pt", "anota que o Zé me lembra de tudo"}, {"pt", "anota pra mim comprar pão"}, {"pt", "anota não esquecer a chave"}, {"pt", "anota que a Ana me avisa de tudo"}, {"pt", "anota não esquecer a chave"}, {"en", "write down buy milk"}, {"es", "anota comprar leche"}, {"fr", "note acheter du lait"},
                {"de", "notiere Milch kaufen"}, {"it", "annota comprare il latte"}, {"ru", "запиши купить молоко"}, {"tr", "not al süt al"}, {"ar", "اكتب ملاحظة شراء الحليب"}, {"zh", "记下买牛奶"}, {"ja", "牛乳を買うとメモして"}, {"ko", "우유 사기 메모해 줘"}}) {
            use(a[0]);
            Shortcuts.Command c = Shortcuts.of(a[1], APPS, List.of(), true);
            assertNotNull(a[1], c);
            String noted = Notes.apply(new java.util.ArrayList<>(), Notes.ADD, c.input.get("texto"));
            assertEquals(a[1], noted, Notes.answer(noted, a[1], c.input.get("texto"), null));
        }
        String panel = new String(Files.readAllBytes(java.nio.file.Paths.get("src/main/java/br/tv/agente/VoiceActivity.java")), StandardCharsets.UTF_8);
        assertTrue("the panel says it", panel.contains("shown = Notes.answer(shown, question, c.input.get(\"texto\"), KeyVault.has(this) ? null : noKey());"));
    }

    @Test public void aReminderThatIsAQuestionOrHasATimeIsNotANote() {
        Set<String> all = new HashSet<>();
        for (String[] a : NOT_PLAIN) {
            use(a[0]);
            all.add(a[0]);
            assertNull(a[0] + " " + a[1], Shortcuts.of(a[1], APPS, List.of(), true));
            assertFalse(a[1], Search.fresh(a[1]) || Search.local(a[1]));
        }
        assertEquals("every language", L.ALL.length, all.size());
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
