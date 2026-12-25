package br.tv.agente;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Test;

import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The look of the TV changed by voice: the sentences that do it, the ones that only seem to, and what is said of the launcher's answer. */
public class LookTest {
    private static final String APPS = "Netflix = nf\nYouTube = yt\n", LAUNCHER = "../../launcher/app/src/main/";

    private static void use(String language) { L.set(new Locale(language), name -> new FileInputStream("src/main/assets/lingua/" + name)); }

    @After public void back() { use("pt"); }

    /** "acao:cena" for this tool, else the other tool, or IA. */
    private static String on(String said, boolean key) {
        Shortcuts.Command c = Shortcuts.of(said, APPS, List.of(), key);
        if (c == null) return "IA";
        if (!c.tool.equals(Look.TOOL)) return c.tool;
        return c.input.get("cena").equals("-") ? c.input.get("acao") : c.input.get("acao") + ":" + c.input.get("cena");
    }

    /** With a key and without one: what the launcher does needs none. */
    private static void all(String did, String... said) {
        for (String s : said) for (boolean key : new boolean[] {true, false}) assertEquals(L.code() + " " + s, did, on(s, key));
    }

    private static String read(String file) throws Exception { return new String(Files.readAllBytes(new File(file).toPath()), StandardCharsets.UTF_8); }

    @Test public void portuguese() {
        all("cena:aquario", "Proteção de tela aquário", "proteção de tela do aquário", "muda a proteção de tela para aquário", "troca a proteção de tela pro aquário", "Descanso de tela aquário", "protetor de tela aquário");
        all("cena:toquio", "Screensaver Tóquio", "proteção de tela Tóquio", "muda a proteção de tela para Tóquio, por favor", "coloca a proteção de tela de Tóquio");
        all("cena:tokyo", "Screensaver Tokyo", "screen saver Tokyo");
        all("cena:SURPRISE", "proteção de tela surpresa", "muda a proteção de tela para surpresa", "proteção de tela aleatória");
        all("cena:BLACK", "proteção de tela preta");
        all("talvez_cena:NEW_YORK", "coloca Nova Iorque na proteção de tela");
        all("talvez_cena:aurora boreal", "proteção de tela aurora boreal", "coloca a proteção de tela aurora boreal", "bota a aurora boreal como proteção de tela");
        all("cena:sao paulo", "muda a proteção de tela para São Paulo");
        all("fogos", "Solta fogos", "solta os fogos", "solta fogos de artifício", "soltar fogos na TV", "Solte uns fogos agora", "acende os fogos");
        all("peixes", "Dá comida aos peixes", "dar comida pros peixes", "da comida para os peixinhos", "alimenta os peixes", "joga ração pros peixes");
        all("cobrinha", "Joga cobrinha", "jogar cobrinha", "quero jogar cobrinha", "abre o jogo da cobrinha", "jogo da cobrinha", "vamos jogar snake", "joga o jogo da cobrinha");
        all("papel_de_parede", "Próximo papel de parede", "troca o papel de parede", "muda o papel de parede", "outro papel de parede", "passa pro próximo papel de parede", "mostra o próximo papel de parede");
    }

    @Test public void theOtherLanguages() {
        String[][] asked = {
                {"en", "Screensaver Tokyo", "cena:tokyo", "set the screensaver to the aquarium", "cena:aquarium", "Tokyo screensaver", "quem_sabe_cena:tokyo", "screensaver surprise", "cena:SURPRISE",
                        "change the screensaver to New York", "cena:new york", "screensaver northern lights", "talvez_cena:northern lights",
                        "Set off fireworks", "fogos", "Feed the fish", "peixes", "Play snake", "cobrinha", "Next wallpaper", "papel_de_parede"},
                {"es", "Protector de pantalla Tokio", "cena:tokio", "cambia el protector de pantalla al acuario", "cena:acuario", "salvapantallas sorpresa", "cena:SURPRISE", "protector de pantalla al azar", "cena:SURPRISE",
                        "lanza fuegos artificiales", "fogos", "da de comer a los peces", "peixes", "jugar a la serpiente", "cobrinha", "siguiente fondo de pantalla", "papel_de_parede"},
                {"fr", "Écran de veille Tokyo", "cena:tokyo", "mets l'écran de veille sur l'aquarium", "cena:aquarium", "mets l'écran de veille sur Londres", "cena:londres", "mets la neige en écran de veille", "cena:neige",
                        "écran de veille au hasard", "cena:SURPRISE", "lance un feu d'artifice", "fogos", "nourris les poissons", "peixes", "joue au serpent", "cobrinha", "fond d'écran suivant", "papel_de_parede"},
                {"de", "Bildschirmschoner Tokio", "talvez_cena:tokio", "stell den Bildschirmschoner auf Aquarium", "cena:aquarium", "Bildschirmschoner Überraschung", "cena:SURPRISE",
                        "zünde das Feuerwerk", "fogos", "füttere die Fische", "peixes", "spiel Snake", "cobrinha", "nächstes Hintergrundbild", "papel_de_parede"},
                {"it", "Salvaschermo Tokyo", "cena:tokyo", "cambia il salvaschermo in acquario", "cena:acquario", "salvaschermo dell'acquario", "cena:acquario", "salvaschermo a sorpresa", "cena:SURPRISE",
                        "lancia i fuochi d'artificio", "fogos", "dai da mangiare ai pesci", "peixes", "gioca a snake", "cobrinha", "prossimo sfondo", "papel_de_parede"},
                {"ru", "Заставка Токио", "cena:токио", "поставь на заставку аквариум", "cena:аквариум", "смени заставку на снег", "cena:снег", "заставка сюрприз", "cena:SURPRISE",
                        "запусти фейерверк", "fogos", "покорми рыбок", "peixes", "давай сыграем в змейку", "cobrinha", "следующие обои", "papel_de_parede"},
                {"tr", "Ekran koruyucu Tokyo", "talvez_cena:tokyo", "ekran koruyucuyu akvaryum yap", "cena:akvaryum", "Tokyo ekran koruyucusu", "quem_sabe_cena:tokyo", "ekran koruyucu sürpriz", "cena:SURPRISE",
                        "havai fişek at", "fogos", "balıkları besle", "peixes", "yılan oyununu aç", "cobrinha", "sonraki duvar kağıdı", "papel_de_parede"},
                {"ar", "شاشة التوقف طوكيو", "cena:طوكيو", "غيّر شاشة التوقف إلى حوض الأسماك", "cena:حوض الاسماك", "شاشة التوقف مفاجأة", "cena:SURPRISE",
                        "أطلق الألعاب النارية", "fogos", "أطعم الأسماك", "peixes", "العب لعبة الثعبان", "cobrinha", "الخلفية التالية", "papel_de_parede"},
                {"zh", "屏保东京", "talvez_cena:东京", "把屏保换成水族箱", "cena:水族箱", "东京屏保", "quem_sabe_cena:东京", "屏保惊喜", "cena:SURPRISE",
                        "放烟花", "fogos", "喂鱼", "peixes", "玩贪吃蛇", "cobrinha", "下一张壁纸", "papel_de_parede"},
                {"ja", "スクリーンセーバーを東京にして", "cena:東京", "スクリーンセーバー水族館", "talvez_cena:水族館", "スクリーンセーバーをサプライズにして", "cena:SURPRISE",
                        "花火を上げて", "fogos", "魚にえさをあげて", "peixes", "ヘビゲームをして", "cobrinha", "次の壁紙", "papel_de_parede"},
                {"ko", "화면 보호기를 도쿄로 바꿔 줘", "cena:도쿄", "화면 보호기를 수족관으로 바꿔줘", "cena:수족관", "화면 보호기 도쿄", "talvez_cena:도쿄", "화면 보호기를 랜덤으로 해줘", "cena:SURPRISE",
                        "불꽃놀이 시작해 줘", "fogos", "물고기한테 먹이 줘", "peixes", "스네이크 게임 하자", "cobrinha", "다음 배경화면", "papel_de_parede"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i += 2) all(a[i + 1], a[i]);
        }
    }

    /** What only has the same words in it goes on as before. */
    @Test public void theRestIsLeftAlone() {
        String[][] asked = {
                {"pt", "me fala de Tóquio", "Tóquio", "o que é um aquário", "aquário", "picada de cobra o que fazer", "por que soltam fogos no ano novo", "fogos de artifício", "quem inventou os fogos de artifício",
                        "o cachorro tem medo de fogos", "o que os peixes comem", "peixes", "quanta comida dar aos peixes", "dar comida aos peixes todo dia faz mal", "joga cobrinha é bom para crianças", "como jogar cobrinha", "cobrinha",
                        "qual é o melhor papel de parede", "papel de parede", "muda o papel de parede para uma foto da família", "quanto custa um papel de parede", "o que é proteção de tela", "proteção de tela",
                        "muda a proteção de tela", "proteção de tela para iphone 15", "muda a proteção de tela para 10 minutos", "por que a proteção de tela é importante", "como mudar a proteção de tela", "surpresa",
                        "muda a proteção de tela para começar um pouco mais cedo todo dia", "quando solta fogos em Copacabana", "solta fogos no jogo do Sport"},
                {"en", "tell me about Tokyo", "Tokyo", "what is an aquarium", "aquarium", "snake bite what to do", "snake", "play snake jazz", "how do I play snake", "how do fireworks work", "fireworks", "when do they set off fireworks",
                        "how often should I feed the fish", "feed the fish tank filter", "what is wallpaper", "wallpaper", "next wallpaper trends", "the best wallpaper for my phone", "why is the screensaver black", "screensaver",
                        "how do I turn off the screensaver on my TV", "what is a screensaver", "how do I disable the screensaver", "is a screensaver good for the TV", "set the screensaver to 10 minutes", "screensaver iphone 15", "set the screensaver to start a little bit earlier", "surprise"},
                {"es", "háblame de Tokio", "qué es un acuario", "mordedura de serpiente qué hacer", "fuegos artificiales", "por qué lanzan fuegos artificiales", "qué comen los peces", "cómo jugar a la serpiente", "fondo de pantalla",
                        "qué es un protector de pantalla", "protector de pantalla", "cuándo da de comer a los peces"},
                {"fr", "parle-moi de Tokyo", "qu'est-ce qu'un aquarium", "morsure de serpent que faire", "feu d'artifice", "à quelle heure est le feu d'artifice", "que mangent les poissons", "comment jouer au serpent",
                        "qu'est-ce qu'un fond d'écran", "écran de veille", "à quoi sert un écran de veille"},
                {"de", "erzähl mir von Tokio", "was ist ein Aquarium", "Schlangenbiss was tun", "Feuerwerk", "wann ist das Feuerwerk", "was fressen Fische", "wie spielt man Snake", "Hintergrundbild", "Bildschirmschoner",
                        "wozu braucht man einen Bildschirmschoner"},
                {"it", "parlami di Tokyo", "cos'è un acquario", "morso di serpente cosa fare", "fuochi d'artificio", "a che ora sono i fuochi d'artificio", "cosa mangiano i pesci", "come si gioca a snake", "sfondo", "salvaschermo",
                        "a cosa serve il salvaschermo"},
                {"ru", "расскажи про Токио", "что такое аквариум", "укус змеи что делать", "фейерверк", "когда фейерверк", "чем кормить рыбок", "как играть в змейку", "обои", "заставка", "что такое заставка"},
                {"tr", "bana Tokyo'yu anlat", "akvaryum nedir", "yılan ısırığı ne yapmalı", "havai fişek", "havai fişek ne zaman", "balıklar ne yer", "yılan oyunu nasıl oynanır", "duvar kağıdı", "ekran koruyucu", "ekran koruyucu telefonum için neden bu kadar önemli"},
                {"ar", "حدثني عن طوكيو", "ما هو حوض الأسماك", "لدغة ثعبان ماذا أفعل", "ألعاب نارية", "متى الألعاب النارية", "ماذا تأكل الأسماك", "كيف ألعب لعبة الثعبان", "الخلفية", "شاشة التوقف"},
                {"zh", "介绍一下东京", "什么是水族箱", "被蛇咬了怎么办", "烟花", "什么时候放烟花", "鱼吃什么", "贪吃蛇怎么玩", "壁纸", "屏保", "为什么电视的屏保总是在看电影的时候自己出现呢", "屏保总是在看电影的时候自己出现怎么办"},
                {"ja", "東京について教えて", "水族館とは", "蛇に噛まれたらどうする", "花火", "花火はいつ", "魚は何を食べる", "ヘビゲームの遊び方", "壁紙", "スクリーンセーバー"},
                {"ko", "도쿄에 대해 알려 줘", "수족관이 뭐야", "뱀에 물렸을 때 어떻게 해", "불꽃놀이", "불꽃놀이 언제 해", "물고기는 뭘 먹어", "스네이크 게임 방법", "배경화면", "화면 보호기"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) all("IA", a[i]);
        }
    }

    /** What begins or ends with "screensaver" and is not a scene: the launcher knows none of that name, and the sentence goes on as before. */
    @Test public void aSentenceThatWasNoSceneGoesOn() {
        String[][] asked = {{"pt", "proteção de tela não funciona", "coloca o relógio na proteção de tela", "coloca a proteção de tela mais escura"}, {"en", "screensaver not working", "what is a screensaver", "disable screensaver"},
                {"de", "Bildschirmschoner ausschalten"}, {"tr", "ekran koruyucuyu kapat", "ekran koruyucu nedir"}, {"zh", "屏保怎么关", "什么是屏保"}, {"ja", "スクリーンセーバーを消して"}, {"ko", "화면 보호기 꺼 줘"}};
        for (String[] a : asked) {
            use(a[0]);
            String unknown = Look.say(Look.SCENE, "unknown", ""), old = Look.say(Look.SCENE, "refused", ""), silent = Look.say(Look.SCENE, "", "");
            for (int i = 1; i < a.length; i++) {
                Shortcuts.Command c = Shortcuts.of(a[i], APPS);
                if (c == null) continue;   // not even tried
                assertEquals(a[i], Look.TOOL, c.tool);
                assertNotEquals(a[i], Look.SCENE, c.input.get("acao"));
                for (String said : new String[] {unknown, old, silent}) assertTrue(a[i], Look.nothing(c.input, said, true));
                assertFalse("a scene after all", Look.nothing(c.input, Look.say(Look.SCENE, "done", "Tokyo"), true));
            }
        }
        use("en");
        // Without a key there is nothing else to try: the launcher's answer is told, except where the name came first, as in a question.
        String unknown = Look.say(Look.SCENE, "unknown", "");
        assertFalse(Look.nothing(Shortcuts.of("screensaver northern lights", APPS).input, unknown, false));
        assertTrue(Look.nothing(Shortcuts.of("what is screensaver", APPS).input, unknown, false));
        // "Screensaver Berlin" and "set the screensaver to Los Angeles" are scenes there are none of: that is said, key or not.
        for (String said : new String[] {"screensaver Berlin", "set the screensaver to Los Angeles"}) {
            for (boolean key : new boolean[] {true, false}) assertFalse(said, Look.nothing(Shortcuts.of(said, APPS).input, unknown, key));
        }
        assertFalse("nor do the fireworks", Look.nothing(Shortcuts.of("set off fireworks", APPS).input, Look.say(Look.FIREWORKS, "refused", ""), true));
    }

    /** An app of that name still opens. */
    @Test public void anAppComesFirst() {
        use("en");
        assertEquals("abrir_app", Shortcuts.of("open the snake game", "The Snake Game = sn\n").tool);
        assertEquals("abrir_app", Shortcuts.of("start the fireworks", "The Fireworks = fw\n").tool);
        use("pt");
        assertEquals("abrir_app", Shortcuts.of("abre o snake", "Snake = sn\n").tool);
        assertEquals("abrir_app", Shortcuts.of("abre o aquário", "Aquário = aq\n").tool);
    }

    /** Whatever the launcher answers is told as it is, and an older one, which knows none of this, is not taken for a success or a missing scene. */
    @Test public void theAnswerOfTheLauncherIsTold() {
        assertEquals("Proteção de tela: Janela para Tóquio.", Look.say(Look.SCENE, "done", "Janela para Tóquio"));
        assertEquals("Soltando fogos.", Look.say(Look.FIREWORKS, "done", ""));
        assertEquals("Abrindo o aquário. OK dá comida aos peixes.", Look.say(Look.FISH, "done", ""));
        assertEquals("Abrindo o jogo da cobrinha.", Look.say(Look.SNAKE, "done", ""));
        assertEquals("Certo, a tela inicial vai mostrar o próximo papel de parede.", Look.say(Look.WALLPAPER, "done", ""));
        assertEquals("Não conheço essa cena. A lista está nas configurações da tela inicial, em Proteção de tela.", Look.say(Look.SCENE, "unknown", ""));
        assertEquals("Não há outro papel de parede para mostrar agora. Escolha um nas configurações da tela inicial.", Look.say(Look.WALLPAPER, "none", ""));
        for (String[] l : L.ALL) {
            use(l[0]);
            String update = Look.say(Look.SCENE, "refused", ""), silent = Look.say(Look.SCENE, "", "");
            assertNotEquals(l[0], update, silent);
            for (String what : new String[] {Look.SCENE, Look.LOOSE, Look.FIREWORKS, Look.FISH, Look.SNAKE, Look.WALLPAPER}) {
                // The buttons' service off, the timers switched off, and a call it does not know.
                for (String state : new String[] {"off", "disabled", "refused"}) assertEquals(l[0] + " " + what + " " + state, update, Look.say(what, state, ""));
                for (String state : new String[] {"", "late"}) assertEquals(l[0] + " " + what + " " + state, silent, Look.say(what, state, ""));
                for (String state : new String[] {"unknown", "none", "refused", ""}) assertNotEquals(l[0], Look.say(what, "done", ""), Look.say(what, state, ""));
            }
        }
        use("en");
        assertEquals("Update the home screen first: this version can't do that yet.", Look.say(Look.SNAKE, "off", ""));
    }

    /** Every name the launcher shows, said after "screensaver", arrives there whole. */
    @Test public void theNamesOfTheLauncherArriveWhole() throws Exception {
        String[][] bare = {{"pt", "proteção de tela ", "-pt"}, {"en", "screensaver ", ""}, {"es", "protector de pantalla ", "-es"}, {"fr", "écran de veille ", "-fr"}, {"de", "bildschirmschoner ", "-de"},
                {"it", "salvaschermo ", "-it"}, {"ru", "заставка ", "-ru"}, {"tr", "ekran koruyucu ", "-tr"}, {"ar", "شاشة التوقف ", "-ar"}, {"zh", "屏保", "-zh-rCN"}, {"ja", "スクリーンセーバー", "-ja"}, {"ko", "화면 보호기 ", "-ko"}};
        String[] scenes = {"wallpaper", "glow", "black", "stars", "aurora", "fireflies", "snow", "bubbles", "rain", "fireworks", "aquarium", "recife", "window", "surprise"};
        for (String[] l : bare) {
            use(l[0]);
            Map<String, String> texts = new java.util.HashMap<>();
            for (File f : new File(LAUNCHER + "res/values" + l[2]).listFiles()) {
                Matcher m = Pattern.compile("<string name=\"saver_(\\w+)\"[^>]*>(.*?)</string>", Pattern.DOTALL).matcher(read(f.getPath()));
                while (m.find()) texts.put(m.group(1), m.group(2).replace("\\'", "'"));
            }
            for (String scene : scenes) {
                String name = texts.get(scene).replace("%1$s", l[0].equals("zh") ? "东京" : "Tokyo"), plain = l[0].equals("pt") ? Shortcuts.plain(name) : Phrases.plain(name);
                Shortcuts.Command c = Shortcuts.of(l[1] + name, APPS);
                assertNotNull(l[0] + " " + name, c);
                assertEquals(l[0] + " " + name, Look.TOOL, c.tool);
                assertTrue(l[0] + " " + name + " " + c.input, c.input.get("cena").equals(plain) || scene.equals("surprise") && c.input.get("cena").equals(Look.SURPRISE));
            }
        }
    }

    /** The AI can do the same and no more, with the launcher's own words for the scenes. */
    @Test public void theToolOfTheAi() throws Exception {
        List<String> scenes = new ArrayList<>();
        String list = read(LAUNCHER + "java/com/gathin/tvhome/Saver.java");
        Matcher m = Pattern.compile("\\b([A-Z_]+)\\((?:R\\.string|Skyline\\.Town)\\.").matcher(list.substring(list.indexOf("enum Scene {"), list.indexOf("final int label;")));
        while (m.find()) scenes.add(m.group(1));
        assertEquals(18, scenes.size());
        scenes.add(Look.SURPRISE);
        assertEquals(scenes, Look.SCENES);
        Skills.Spec tool = null;
        for (Skills.Spec s : Skills.SPECS) if (s.name.equals(Look.TOOL)) tool = s;
        assertNotNull(tool);
        assertEquals(List.of("cena", "fogos", "peixes", "cobrinha", "papel_de_parede"), tool.fields.get("acao").get("enum"));
        scenes.add("NENHUMA");
        assertEquals(scenes, tool.fields.get("cena").get("enum"));
        assertEquals(2, tool.fields.size());
        assertTrue("what the launcher said is read before it is told", Skills.READS.contains(Look.TOOL));
        try {
            Look.run(null, "configuracoes", "", screen -> fail());
            fail();
        } catch (IllegalArgumentException other) {
            // Nothing else gets through to the launcher.
        }
    }

    /** The two sides use the same words: what is asked here is what the launcher answers. */
    @Test public void bothSidesSpeakTheSame() throws Exception {
        String here = read("src/main/java/br/tv/agente/Look.java"), there = read(LAUNCHER + "java/com/gathin/tvhome/Looks.java");
        List<String> asked = new ArrayList<>(), known = new ArrayList<>();
        Matcher m = Pattern.compile("ask = \"(\\w+)\"").matcher(here);
        while (m.find()) asked.add(m.group(1));
        m = Pattern.compile("(?:SCENE|FIREWORKS|FISH|SNAKE|WALLPAPER) = \"(\\w+)\"").matcher(there);
        while (m.find()) known.add(m.group(1));
        Collections.sort(asked);
        Collections.sort(known);
        assertEquals(5, known.size());
        assertEquals(known, asked);
        assertTrue(there.contains("METHOD = \"look\"") && here.contains("\"look\", ask, in)"));
        assertTrue(there.contains("DONE = \"done\", UNKNOWN = \"unknown\", NONE = \"none\", LATE = \"late\""));
        for (String key : new String[] {"name", "screen"}) assertTrue(key, there.contains("(\"" + key + "\", ") && here.contains("(\"" + key + "\""));
        // A screen is opened from the panel, which is in front.
        assertTrue(read("src/main/java/br/tv/agente/TvTools.java").contains("onScreen(() -> activity.startIntentSender("));
        // The panel leaves when a screen opened, tells the rest, and hands on what was no scene.
        String panel = read("src/main/java/br/tv/agente/VoiceActivity.java");
        assertTrue(panel.contains("if (c.tool.equals(Look.TOOL)) own = timer = !opening;"));
        assertTrue(panel.contains("Look.nothing(c.input, result, KeyVault.has(this))) shown = null;"));
    }
}
