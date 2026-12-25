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
        all("cena:NEW_YORK", "coloca Nova Iorque na proteção de tela");
        all("cena:aurora boreal", "proteção de tela aurora boreal", "coloca a proteção de tela aurora boreal", "bota a aurora boreal como proteção de tela");
        all("cena:sao paulo", "muda a proteção de tela para São Paulo");
        all("fogos", "Solta fogos", "solta os fogos", "solta fogos de artifício", "soltar fogos na TV", "Solte uns fogos agora", "acende os fogos");
        all("peixes", "Dá comida aos peixes", "dar comida pros peixes", "da comida para os peixinhos", "alimenta os peixes", "joga ração pros peixes");
        all("cobrinha", "Joga cobrinha", "jogar cobrinha", "quero jogar cobrinha", "abre o jogo da cobrinha", "jogo da cobrinha", "vamos jogar snake", "joga o jogo da cobrinha");
        all("papel_de_parede", "Próximo papel de parede", "troca o papel de parede", "muda o papel de parede", "outro papel de parede", "passa pro próximo papel de parede", "mostra o próximo papel de parede");
    }

    @Test public void theOtherLanguages() {
        String[][] asked = {
                {"en", "Screensaver Tokyo", "cena:tokyo", "set the screensaver to the aquarium", "cena:aquarium", "Tokyo screensaver", "cena:tokyo", "screensaver surprise", "cena:SURPRISE",
                        "change the screensaver to New York", "cena:new york", "screensaver northern lights", "cena:northern lights",
                        "Set off fireworks", "fogos", "Feed the fish", "peixes", "Play snake", "cobrinha", "Next wallpaper", "papel_de_parede"},
                {"es", "Protector de pantalla Tokio", "cena:tokio", "cambia el protector de pantalla al acuario", "cena:acuario", "salvapantallas sorpresa", "cena:SURPRISE", "protector de pantalla al azar", "cena:SURPRISE",
                        "lanza fuegos artificiales", "fogos", "da de comer a los peces", "peixes", "jugar a la serpiente", "cobrinha", "siguiente fondo de pantalla", "papel_de_parede"},
                {"fr", "Écran de veille Tokyo", "cena:tokyo", "mets l'écran de veille sur l'aquarium", "cena:aquarium", "mets l'écran de veille sur Londres", "cena:londres", "mets la neige en écran de veille", "cena:neige",
                        "écran de veille au hasard", "cena:SURPRISE", "lance un feu d'artifice", "fogos", "nourris les poissons", "peixes", "joue au serpent", "cobrinha", "fond d'écran suivant", "papel_de_parede"},
                {"de", "Bildschirmschoner Tokio", "cena:tokio", "stell den Bildschirmschoner auf Aquarium", "cena:aquarium", "Bildschirmschoner Überraschung", "cena:SURPRISE",
                        "zünde das Feuerwerk", "fogos", "füttere die Fische", "peixes", "spiel Snake", "cobrinha", "nächstes Hintergrundbild", "papel_de_parede"},
                {"it", "Salvaschermo Tokyo", "cena:tokyo", "cambia il salvaschermo in acquario", "cena:acquario", "salvaschermo dell'acquario", "cena:acquario", "salvaschermo a sorpresa", "cena:SURPRISE",
                        "lancia i fuochi d'artificio", "fogos", "dai da mangiare ai pesci", "peixes", "gioca a snake", "cobrinha", "prossimo sfondo", "papel_de_parede"},
                {"ru", "Заставка Токио", "cena:токио", "поставь на заставку аквариум", "cena:аквариум", "смени заставку на снег", "cena:снег", "заставка сюрприз", "cena:SURPRISE",
                        "запусти фейерверк", "fogos", "покорми рыбок", "peixes", "давай сыграем в змейку", "cobrinha", "следующие обои", "papel_de_parede"},
                {"tr", "Ekran koruyucu Tokyo", "cena:tokyo", "ekran koruyucuyu akvaryum yap", "cena:akvaryum", "Tokyo ekran koruyucusu", "cena:tokyo", "ekran koruyucu sürpriz", "cena:SURPRISE",
                        "havai fişek at", "fogos", "balıkları besle", "peixes", "yılan oyununu aç", "cobrinha", "sonraki duvar kağıdı", "papel_de_parede"},
                {"ar", "شاشة التوقف طوكيو", "cena:طوكيو", "غيّر شاشة التوقف إلى حوض الأسماك", "cena:حوض الاسماك", "شاشة التوقف مفاجأة", "cena:SURPRISE",
                        "أطلق الألعاب النارية", "fogos", "أطعم الأسماك", "peixes", "العب لعبة الثعبان", "cobrinha", "الخلفية التالية", "papel_de_parede"},
                {"zh", "屏保东京", "cena:东京", "把屏保换成水族箱", "cena:水族箱", "东京屏保", "cena:东京", "屏保惊喜", "cena:SURPRISE",
                        "放烟花", "fogos", "喂鱼", "peixes", "玩贪吃蛇", "cobrinha", "下一张壁纸", "papel_de_parede"},
                {"ja", "スクリーンセーバーを東京にして", "cena:東京", "スクリーンセーバー水族館", "cena:水族館", "スクリーンセーバーをサプライズにして", "cena:SURPRISE",
                        "花火を上げて", "fogos", "魚にえさをあげて", "peixes", "ヘビゲームをして", "cobrinha", "次の壁紙", "papel_de_parede"},
                {"ko", "화면 보호기를 도쿄로 바꿔 줘", "cena:도쿄", "화면 보호기를 수족관으로 바꿔줘", "cena:수족관", "화면 보호기 도쿄", "cena:도쿄", "화면 보호기를 랜덤으로 해줘", "cena:SURPRISE",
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
        String[][] asked = {{"pt", "proteção de tela não funciona", "coloca o relógio na proteção de tela", "coloca a proteção de tela mais escura", "proteção de tela travou", "muda a proteção de tela para cinco minutos",
                        "bota brilho na proteção de tela"}, {"en", "screensaver not working", "what is a screensaver", "disable screensaver", "screensaver settings", "screensaver Berlin", "set the screensaver to Los Angeles"},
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
        String unknown = Look.say(Look.SCENE, "unknown", ""), old = Look.say(Look.SCENE, "off", ""), late = Look.say(Look.SCENE, "late", "");
        for (String said : new String[] {"screensaver Berlin", "set the screensaver to Los Angeles", "screensaver settings"}) {
            for (String answer : new String[] {unknown, old, late}) assertFalse(said, Look.nothing(Shortcuts.of(said, APPS).input, answer, false));
        }
        for (String answer : new String[] {unknown, old, late}) assertTrue(Look.nothing(Shortcuts.of("what is screensaver", APPS).input, answer, false));
        assertFalse("nor do the fireworks", Look.nothing(Shortcuts.of("set off fireworks", APPS).input, Look.say(Look.FIREWORKS, "refused", ""), true));
    }

    /** A name the launcher is known to show is a scene for sure, and what went wrong with the launcher is told: the AI could not do it either. */
    @Test public void anOldLauncherIsToldToWhoNamedAScene() {
        String[][] asked = {{"pt", "proteção de tela Tóquio", "proteção de tela aurora boreal", "muda a proteção de tela para fogos", "coloca neve na proteção de tela", "proteção de tela vagalumes", "proteção de tela preta", "proteção de tela surpresa"},
                {"en", "screensaver Tokyo", "Tokyo screensaver", "screensaver northern lights", "put on the snow screensaver", "random screensaver"}, {"es", "protector de pantalla cielo estrellado"}, {"fr", "écran de veille feux d'artifice"},
                {"de", "Bildschirmschoner Tokio", "Glühwürmchen Bildschirmschoner"}, {"it", "salvaschermo aurora boreale"}, {"ru", "заставка северное сияние"}, {"tr", "ekran koruyucu kuzey ışıkları", "Tokyo ekran koruyucusu"},
                {"ar", "شاشة التوقف حوض الأسماك"}, {"zh", "屏保东京", "水族箱屏保"}, {"ja", "スクリーンセーバー東京"}, {"ko", "화면 보호기 도쿄"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i++) {
                Map<String, String> in = Shortcuts.of(a[i], APPS).input;
                for (boolean key : new boolean[] {true, false}) {
                    for (String state : new String[] {"off", "disabled", "refused", "late", ""}) assertFalse(a[i] + " " + state, Look.nothing(in, Look.say(Look.SCENE, state, ""), key));
                }
                assertTrue("but a scene it does not have is for the AI: " + a[i], Look.nothing(in, Look.say(Look.SCENE, "unknown", ""), true));
            }
        }
    }

    /** "No", "without" and "from" stay in the name, and then it is none: the opposite of what was asked must not be kept. */
    @Test public void aSceneThatIsNotWantedIsNotChosen() {
        String[][] asked = {{"en", "set the screensaver to no snow", "no snow", "screensaver without snow", "without snow", "screensaver not the aquarium", "not the aquarium", "screensaver no snow", "no snow"},
                {"es", "protector de pantalla no negro", "no negro", "protector de pantalla sin nieve", "sin nieve"}, {"fr", "écran de veille sans neige", "sans neige", "écran de veille pas la neige", "pas la neige"},
                {"de", "Bildschirmschoner kein Schnee", "kein schnee", "Bildschirmschoner ohne Schnee", "ohne schnee"}, {"it", "salvaschermo no neve", "no neve", "salvaschermo senza neve", "senza neve", "salvaschermo non la neve", "non la neve"},
                {"ru", "заставка не снег", "не снег", "заставка без снега", "без снега"}, {"tr", "ekran koruyucu kar değil", "kar degil"}, {"ar", "شاشة التوقف بدون ثلج", "بدون ثلج", "شاشة التوقف لا ثلج", "لا ثلج", "شاشة التوقف من الثلج", "من الثلج"},
                {"zh", "屏保不要雪", "不要雪"}, {"ko", "화면 보호기 눈 말고", "눈 말고"}, {"pt", "proteção de tela sem neve", "sem neve", "proteção de tela não neve", "nao neve"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i += 2) assertEquals(a[i], a[i + 1], Shortcuts.of(a[i], APPS).input.get("cena"));
        }
        // The snow that is there now, which is to go.
        use("pt");
        all("IA", "troca a proteção de tela de neve", "muda a proteção de tela da neve", "troca o protetor de tela do meu celular");
        all("cena:neve", "coloca a proteção de tela de neve");
    }

    /** "Please" and "now", and the small words before the name, are no part of it. */
    @Test public void politeAndWithSmallWords() {
        String[][] asked = {
                {"pt", "muda a proteção de tela por neve", "cena:neve", "troca a proteção de tela pela neve", "cena:neve", "troca a proteção de tela pelo aquário", "cena:aquario", "coloca a proteção de tela numa aurora boreal", "cena:aurora boreal",
                        "proteção de tela janela de Tóquio", "cena:toquio", "muda a proteção de tela para a janela do Recife", "cena:recife", "proteção de tela Janela para Paris", "cena:paris", "proteção de tela Tóquio agora, por favor", "cena:toquio",
                        "por favor proteção de tela neve obrigado", "cena:neve", "ativa a proteção de tela Tóquio", "cena:toquio", "liga a proteção de tela do aquário", "cena:aquario", "mostra a proteção de tela neve", "cena:neve",
                        "quero a proteção de tela Tóquio", "cena:toquio", "quero uma proteção de tela de neve", "cena:neve", "muda minha proteção de tela para neve", "cena:neve", "proteção de tela vagalumes", "cena:vagalumes",
                        "põe outro papel de parede", "papel_de_parede", "coloca um outro papel de parede", "papel_de_parede", "muda meu papel de parede", "papel_de_parede", "jogo da cobra", "cobrinha", "joga o jogo da cobra", "cobrinha",
                        "abre o jogo da cobra", "cobrinha", "solta fogos por favor", "fogos"},
                {"en", "set the screensaver to Paris please", "cena:paris", "please set the screensaver to Paris", "cena:paris", "can you change the screensaver to Paris now, thank you", "cena:paris", "screensaver window on Tokyo", "cena:tokyo",
                        "put on the Tokyo screensaver", "cena:tokyo", "put the snow screensaver on", "cena:snow", "set my screensaver to Tokyo", "cena:tokyo", "change my screensaver to snow", "cena:snow", "set the screensaver to my wallpaper", "cena:wallpaper",
                        "change my wallpaper", "papel_de_parede", "feed the fish please", "peixes", "please feed the fish", "peixes", "set off fireworks now", "fogos", "can you play snake", "cobrinha"},
                {"es", "cambia el protector de pantalla a París por favor", "cena:paris", "por favor pon el protector de pantalla de nieve", "cena:nieve", "protector de pantalla ventana de Tokio", "cena:tokio", "activa el protector de pantalla acuario", "cena:acuario",
                        "cambia mi protector de pantalla a Tokio", "cena:tokio", "cambia mi fondo de pantalla", "papel_de_parede", "da de comer a los peces por favor", "peixes", "cambia el protector de pantalla por favor", "IA"},
                {"fr", "mets l'écran de veille sur Paris s'il te plaît", "cena:paris", "écran de veille fenêtre de Paris", "cena:paris", "active l'écran de veille neige", "cena:neige", "change mon écran de veille pour Tokyo", "cena:tokyo",
                        "change mon fond d'écran", "papel_de_parede", "nourris les poissons s'il vous plaît", "peixes"},
                {"de", "stell den Bildschirmschoner auf Paris bitte", "cena:paris", "Bitte Fische füttern", "peixes", "Bildschirmschoner Fenster von Tokio", "cena:tokio", "zeig den Bildschirmschoner Schnee", "cena:schnee",
                        "stell meinen Bildschirmschoner auf Tokio", "cena:tokio", "wechsle mein Hintergrundbild", "papel_de_parede"},
                {"it", "cambia il salvaschermo in Parigi per favore", "cena:parigi", "salvaschermo finestra di Tokyo", "cena:tokyo", "attiva il salvaschermo neve", "cena:neve", "cambia il mio sfondo", "papel_de_parede", "dai da mangiare ai pesci per favore", "peixes"},
                {"ru", "смени заставку на Париж пожалуйста", "cena:париж", "пожалуиста покорми рыбок", "peixes", "покажи заставку снег", "cena:снег", "заставка окно в Токио", "cena:токио", "поставь другие обои", "papel_de_parede"},
                {"tr", "ekran koruyucuyu Paris yap lütfen", "cena:paris", "lütfen balıkları besle", "peixes", "Tokyo ekran koruyucusunu göster", "cena:tokyo", "duvar kağıdımı değiştir", "papel_de_parede"},
                {"ar", "شاشة التوقف باريس من فضلك", "cena:باريس", "أطعم الأسماك من فضلك", "peixes", "شغل شاشة التوقف طوكيو", "cena:طوكيو", "شاشة التوقف نافذة على طوكيو", "cena:طوكيو"},
                {"zh", "请把屏保换成巴黎", "cena:巴黎", "请喂鱼", "peixes", "放烟花吧", "fogos", "显示东京屏保", "cena:东京"},
                {"ja", "スクリーンセーバーをパリにしてください", "cena:パリ", "花火を上げてください", "fogos", "東京のスクリーンセーバーを表示して", "cena:東京", "別の壁紙を表示して", "papel_de_parede"},
                {"ko", "화면 보호기를 파리로 바꿔 주세요", "cena:파리", "물고기 먹이 주세요", "peixes", "도쿄 화면 보호기 보여 줘", "cena:도쿄", "내 배경화면 바꿔 줘", "papel_de_parede"}};
        for (String[] a : asked) {
            use(a[0]);
            for (int i = 1; i < a.length; i += 2) all(a[i + 1], a[i]);
        }
    }

    /** An installed app comes first when the sentence says to open it, however it is worded, and only then. */
    @Test public void anAppComesFirst() {
        String[][] installed = {{"pt", "Cobrinha", "abre a cobrinha", "abre o jogo da cobrinha", "abrir cobrinha por favor"}, {"pt", "Jogo da Cobrinha", "abre o jogo da cobrinha", "abre a cobrinha"}, {"pt", "Cobrinha Clássica", "abre a cobrinha"},
                {"pt", "Jogo da Cobra", "abre o jogo da cobra"}, {"en", "Snake Game", "open the snake game", "start the snake game", "please open the snake game"}, {"en", "Snake", "open the snake game"}, {"en", "Snake Game Classic", "open the snake game"},
                {"en", "Fireworks", "start the fireworks", "launch fireworks"}, {"es", "Juego de la Serpiente", "abre el juego de la serpiente"}, {"es", "La Serpiente", "abre el juego de la serpiente"},
                {"fr", "Jeu du serpent", "ouvre le jeu du serpent", "lance le jeu du serpent"}, {"de", "Schlangenspiel", "öffne das schlangenspiel", "schlangenspiel starten", "starte das schlangenspiel"},
                {"it", "Gioco del Serpente", "apri il gioco del serpente", "avvia il gioco del serpente"}, {"ru", "Змейка", "открой змейку", "запусти змейку", "включи змейку"}, {"tr", "Yılan Oyunu", "yılan oyununu aç", "yılan oyununu başlat", "yılan oyunu aç"},
                {"ar", "لعبة الثعبان", "افتح لعبة الثعبان", "شغل لعبة الثعبان", "ابدأ لعبة الثعبان"}, {"zh", "贪吃蛇", "打开贪吃蛇", "开始贪吃蛇"}, {"ja", "ヘビゲーム", "ヘビゲームを開いて", "ヘビゲームを始めて"},
                {"ko", "스네이크 게임", "스네이크 게임 켜 줘", "스네이크 게임 시작해 줘", "스네이크 게임 시작", "스네이크 게임 켜 주세요"}};
        for (String[] a : installed) {
            use(a[0]);
            for (int i = 2; i < a.length; i++) {
                Shortcuts.Command c = Shortcuts.of(a[i], APPS + a[1] + " = jogo\n");
                assertEquals(a[1] + ": " + a[i], "abrir_app {pacote=jogo}", c.tool + " " + c.input);
                assertNotEquals("without it: " + a[i], "abrir_app", on(a[i], true));
            }
        }
        // To play is not to open, and an app called only "Game" is another one.
        String[][] ours = {{"pt", "Cobrinha", "joga cobrinha"}, {"pt", "Fogos", "lance os fogos"}, {"pt", "Fogos", "solta os fogos"}, {"en", "Snake", "play snake"}, {"en", "Game", "open the snake game"}, {"en", "START", "start the fireworks"}, {"en", "Start", "start the snake game"}, {"en", "Launch", "launch fireworks"}, {"en", "Open", "open the snake game"}, {"tr", "Hava", "havai fişekleri başlat"}, {"pt", "Jogo", "abre o jogo da cobrinha"}, {"zh", "蛇", "打开贪吃蛇"}, {"en", "Tank", "feed the fish"}};
        for (String[] a : ours) {
            use(a[0]);
            assertEquals(a[1] + ": " + a[2], Look.TOOL, Shortcuts.of(a[2], APPS + a[1] + " = jogo\n").tool);
        }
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
                String name = texts.get(scene).replace("%1$s", l[0].equals("zh") ? "东京" : l[0].equals("ja") ? "東京" : l[0].equals("ko") ? "도쿄" : "Tokyo"), plain = l[0].equals("pt") ? Shortcuts.plain(name) : Phrases.plain(name);
                Shortcuts.Command c = Shortcuts.of(l[1] + name, APPS);
                assertNotNull(l[0] + " " + name, c);
                assertEquals(l[0] + " " + name, Look.TOOL, c.tool);
                assertEquals("certain: " + l[0] + " " + name, Look.SCENE, c.input.get("acao"));
                assertTrue(l[0] + " " + name + " " + c.input, c.input.get("cena").equals(plain) || scene.equals("surprise") && c.input.get("cena").equals(Look.SURPRISE)
                        || scene.equals("window") && c.input.get("cena").equals("tokyo") || scene.equals("recife") && c.input.get("cena").equals(l[0].equals("ar") ? "ريسيفي" : l[0].equals("ru") ? "ресифи" : "recife"));
            }
        }
    }

    /** What the recogniser heard as well, best first: only a known scene takes the place of one that is not known. */
    @Test public void aSceneThatWasMisheard() {
        assertEquals("proteção de tela Tokyo", meant("proteção de tela toque", "proteção de tela Tokyo", "proteção de tela Paris"));
        assertEquals("proteção de tela Tóquio", meant("proteção de tela toque", null, "", "proteção de tela toques", " proteção de tela Tóquio "));
        assertNull("no other", meant("proteção de tela toque"));
        assertNull("none is known", meant("proteção de tela toque", "proteção de tela troque"));
        assertNull("what was heard is known already", meant("proteção de tela Paris", "proteção de tela Tóquio"));
        for (String no : new String[] {"proteção de tela sem neve", "proteção de tela menos neve"}) assertNull(no, meant(no, "proteção de tela neve"));
        assertNull("nothing but scenes", meant("proteção de tela toque", "solta fogos", "abre o YouTube", "aumenta o volume", "me lembra de comprar leite"));
        for (String other : new String[] {"toque", "abre a Netflix", "quem descobriu o Brasil", "me lembra de comprar pão"}) {
            assertNull(other, meant(other, "proteção de tela Tóquio"));
        }
        use("en");
        assertEquals("screensaver Tokyo", meant("screensaver talk you", "screensaver Tokyo"));
        assertNull(meant("screensaver without snow", "screensaver snow"));
    }

    private static String meant(String first, String... others) {
        List<String> all = new ArrayList<>(List.of(first));
        Collections.addAll(all, others);
        return Look.meant(Shortcuts.of(first, APPS), all);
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
        // The sound stays with the panel until the launcher answered: what is told is told in silence.
        int kept = panel.indexOf("|| c.tool.equals(Look.TOOL);"), back = panel.indexOf("if (!own) audio.abandonAudioFocusRequest(focus);"), told = panel.indexOf("own = timer = !opening;");
        assertTrue(kept > 0 && back > kept && told > back);
        // Another question began meanwhile: nothing opens over it, whether the sentence or the AI asked.
        assertTrue(panel.contains("new TvTools(this, () -> mine == turn, "));
        assertTrue(panel.contains("new TvTools(this, () -> asking == turn, ") && panel.contains("asking = mine;"));
        String tools = read("src/main/java/br/tv/agente/TvTools.java");
        int wanted = tools.indexOf("if (!wanted.getAsBoolean()) throw"), start = tools.indexOf("start.run();");
        assertTrue(wanted > tools.indexOf("activity.runOnUiThread(") && start > wanted);
        assertTrue(panel.contains("Look.nothing(c.input, result, KeyVault.has(this))) shown = null;"));
    }
}
