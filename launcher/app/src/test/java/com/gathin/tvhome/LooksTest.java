package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.SharedPreferences;

import org.junit.Test;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The look of the TV changed by voice: which scene a name is, how it is kept, and who may ask. */
public class LooksTest {
    private static final int SURPRISE = Saver.Scene.values().length;
    /** The folder of each language and its names for the cities, as Android has them: São Paulo, New York, Toronto, Paris, London, Tokyo. */
    private static final String[][] LANGUAGES = {
            {"values", "São Paulo", "New York", "Toronto", "Paris", "London", "Tokyo"},
            {"values-pt", "São Paulo", "Nova York", "Toronto", "Paris", "Londres", "Tóquio"},
            {"values-es", "São Paulo", "Nueva York", "Toronto", "París", "Londres", "Tokio"},
            {"values-fr", "São Paulo", "New York", "Toronto", "Paris", "Londres", "Tokyo"},
            {"values-de", "São Paulo", "New York", "Toronto", "Paris", "London", "Tokio"},
            {"values-it", "San Paolo", "New York", "Toronto", "Parigi", "Londra", "Tokyo"},
            {"values-ru", "Сан-Паулу", "Нью-Йорк", "Торонто", "Париж", "Лондон", "Токио"},
            {"values-tr", "Sao Paulo", "New York", "Toronto", "Paris", "Londra", "Tokyo"},
            {"values-ar", "ساو باولو", "نيويورك", "تورونتو", "باريس", "لندن", "طوكيو"},
            {"values-zh-rCN", "圣保罗", "纽约", "多伦多", "巴黎", "伦敦", "东京"},
            {"values-ja", "サンパウロ", "ニューヨーク", "トロント", "パリ", "ロンドン", "東京"},
            {"values-ko", "상파울루", "뉴욕", "토론토", "파리", "런던", "도쿄"}};

    private static String read(String file) throws Exception { return new String(Files.readAllBytes(new File(file).toPath()), StandardCharsets.UTF_8); }

    /** The names as the settings show them in that language, in the order of the list there. */
    private static String[][] names(String[] language) throws Exception {
        Map<String, String> texts = new HashMap<>();
        for (File f : new File("src/main/res/" + language[0]).listFiles()) {
            Matcher m = Pattern.compile("<string name=\"(saver_\\w+)\"[^>]*>(.*?)</string>", Pattern.DOTALL).matcher(read(f.getPath()));
            while (m.find()) texts.put(m.group(1), m.group(2).replace("\\'", "'"));
        }
        String[][] names = new String[SURPRISE + 1][];
        for (Saver.Scene s : Saver.Scene.values()) {
            String town = s.town == null ? null : language[1 + s.town.ordinal()];
            names[s.ordinal()] = new String[] {town == null ? texts.get("saver_" + s.name().toLowerCase()) : String.format(texts.get("saver_window"), town), s.name(), town};
        }
        names[SURPRISE] = new String[] {texts.get("saver_surprise"), Saver.SURPRISE, null};
        return names;
    }

    private static String found(String said, String[][] names) {
        int i = Looks.find(said, names);
        return i < 0 ? "-" : names[i][1];
    }

    @Test public void everySceneIsFoundByTheNameOnTheSettingsPage() throws Exception {
        for (String[] l : LANGUAGES) {
            String[][] names = names(l);
            for (String[] n : names) {
                for (String said : n) {
                    if (said == null) continue;
                    assertEquals(l[0] + " " + said, n[1], found(said, names));
                    assertEquals(l[0] + " " + said, n[1], found(said.toLowerCase(java.util.Locale.ROOT) + ".", names));
                }
            }
            assertEquals(l[0], "TOKYO", found("Tokyo", names));
        }
        // As it is said: without the accents, with the article, or only a piece of it.
        String[][] pt = names(LANGUAGES[1]), en = names(LANGUAGES[0]), ar = names(LANGUAGES[8]), zh = names(LANGUAGES[9]), ja = names(LANGUAGES[10]), ko = names(LANGUAGES[11]);
        assertEquals("AQUARIUM", found("aquario", pt));
        assertEquals("FIREFLIES", found("vagalumes", pt));
        assertEquals("FIREFLIES", found("fire flies", en));
        assertEquals("STARS", found("star field", en));
        assertEquals("AURORA", found("北 极光", zh));
        assertEquals("SAO_PAULO", found("sao paulo", pt));
        assertEquals("FIREWORKS", found("fogos", pt));
        assertEquals(Saver.SURPRISE, found("surpresa", pt));
        assertEquals("RECIFE", found("recife", pt));
        assertEquals("AURORA", found("lights", en));
        assertEquals("AQUARIUM", found("حوض الأسماك", ar));
        assertEquals("FIREWORKS", found("الألعاب النارية", ar));
        assertEquals("RAIN", found("المطر", ar));
        assertEquals("AURORA", found("极光", zh));
        assertEquals("RAIN", found("デジタルの雨", ja));
        assertEquals("a single sign is too little", "-", found("雨", ja));
        assertEquals("RECIFE", found("レシフェ", ja));
        assertEquals("FIREWORKS", found("불꽃", ko));
    }

    @Test public void whatIsNotASceneIsNotGuessed() throws Exception {
        for (String[] l : LANGUAGES) {
            for (String said : new String[] {null, "", " ", "?", "Berlin", "settings", "off", "new", "the", "10", "no aquarium", "aquarium off"}) {
                assertEquals(l[0] + " " + said, "-", found(said, names(l)));
            }
        }
        // The word of seven windows, half the name of a city, and words that would fit anything.
        String[][] asked = {{"0", "window", "window on", "york", "all", "digital", "on", "me"}, {"1", "janela", "nova", "paulo", "tudo", "cada", "tela", "de", "do", "viagem", "brilho", "sem neve", "nao neve"},
                {"2", "ventana", "nueva", "todo", "pantalla", "brillo", "no negro"}, {"3", "fenêtre", "tout", "écran"}, {"4", "Fenster", "ganz", "mich"}, {"5", "finestra", "tutto", "San"},
                {"6", "окно", "меня", "поле"}, {"7", "pencere", "ateş", "kuzey", "beni"}, {"8", "نافذة", "كامل"}, {"9", "之窗", "给我", "数字", "火"}, {"10", "の窓", "窓", "デジタル"}, {"11", "창", "선택"}};
        for (String[] a : asked) {
            String[] l = LANGUAGES[Integer.parseInt(a[0])];
            for (int i = 1; i < a.length; i++) assertEquals(l[0] + " " + a[i], "-", found(a[i], names(l)));
        }
    }

    /** The single words that stand for a scene without being its name, looked over one by one: a new name has to be too. */
    @Test public void thePiecesThatAreEnough() throws Exception {
        String[] pieces = {
                "GLOW=soft AURORA=lights",
                "GLOW=suave BLACK=preto STARS=estrelas AURORA=boreal RAIN=chuva FIREWORKS=artificio,fogos SURPRISE=surpresa",
                "WALLPAPER=fondo GLOW=suave BLACK=negro STARS=cielo,estrellado AURORA=boreal RAIN=lluvia FIREWORKS=artificiales,fuegos",
                "WALLPAPER=fond GLOW=douce,lueur BLACK=noir STARS=ciel,etoile AURORA=aurore,boreale RAIN=pluie FIREWORKS=artifice,feux SURPRISE=surprenez",
                "GLOW=leuchten,sanftes BLACK=schwarz RAIN=regen SURPRISE=uberrasch",
                "GLOW=bagliore,tenue BLACK=nero STARS=cielo,stellato AURORA=boreale RAIN=pioggia FIREWORKS=artificio,fuochi",
                "GLOW=мягкое BLACK=черныи STARS=звездное AURORA=северное RAIN=дождь RECIFE=ресифи SURPRISE=удиви",
                "GLOW=yumusak,ısıltı BLACK=siyah AURORA=ısıkları FIREFLIES=bocekleri RAIN=yagmur FIREWORKS=fisek,havai SURPRISE=sasırt",
                "GLOW=توهج,هادي BLACK=سواد STARS=بالنجوم,سماء,مرصعة AURORA=شفق,قطبي RAIN=مطر FIREWORKS=عاب,نارية AQUARIUM=اسماك,حوض RECIFE=ريسيفي"};
        List<String> all = new java.util.ArrayList<>();
        for (int l = 0; l < pieces.length; l++) {
            String[][] names = names(LANGUAGES[l]);
            Map<Integer, java.util.TreeSet<String>> got = new TreeMap<>();
            for (String[] n : names) {
                for (String word : Looks.plain(n[0]).split(" ")) {
                    boolean whole = false;
                    for (String[] o : names) for (String s : o) whole |= s != null && Looks.plain(s).equals(word);
                    int i = Looks.find(word, names);
                    if (i >= 0 && !whole) got.computeIfAbsent(i, k -> new java.util.TreeSet<>()).add(word);
                }
            }
            StringBuilder out = new StringBuilder();
            got.forEach((i, words) -> out.append(out.length() == 0 ? "" : " ").append(names[i][1]).append('=').append(String.join(",", words)));
            all.add(out.toString());
        }
        assertEquals(String.join("\n", pieces), String.join("\n", all));
    }

    /** As the settings page keeps it, which is the same code: the scene, and the count that tells Home to read it again. */
    @Test public void theSceneIsKeptAsTheSettingsDo() throws Exception {
        Map<Object, Object> saved = new HashMap<>();
        saved.put(Config.LIVE_REVISION_KEY, 41L);
        saved.put(Config.SETTINGS_REVISION_KEY, 7L);
        ClassLoader loader = getClass().getClassLoader();
        SharedPreferences.Editor editor = (SharedPreferences.Editor) Proxy.newProxyInstance(loader, new Class<?>[] {SharedPreferences.Editor.class}, (proxy, method, args) -> {
            if (method.getName().startsWith("put")) saved.put(args[0], args[1]);
            return method.getName().equals("apply") ? null : proxy;
        });
        SharedPreferences choices = (SharedPreferences) Proxy.newProxyInstance(loader, new Class<?>[] {SharedPreferences.class},
                (proxy, method, args) -> method.getName().equals("edit") ? editor : saved.getOrDefault(args[0], args[1]));
        Saver.keep(choices, Saver.Scene.TOKYO);
        Saver now = new Saver(choices, Saver.Scene.GLOW);
        assertEquals(Saver.Scene.TOKYO, now.scene);
        assertFalse(now.surprise);
        assertEquals(42L, saved.get(Config.LIVE_REVISION_KEY));
        Saver.keep(choices, null);
        assertTrue(new Saver(choices, Saver.Scene.GLOW).surprise);
        assertEquals(43L, saved.get(Config.LIVE_REVISION_KEY));
        assertEquals("nothing else is touched, and Home is not rebuilt", 7L, saved.get(Config.SETTINGS_REVISION_KEY));
        assertEquals(3, saved.size());
        assertTrue(read("src/main/java/com/gathin/tvhome/SaverSettingsActivity.java").contains("Saver.keep(choices, "));
    }

    @Test public void theNextWallpaperOnlyWhereTheyRotate() throws Exception {
        List<File> two = Arrays.asList(new File("a.jpg"), new File("b.jpg"));
        assertTrue(WallpaperRotation.another(5, two));
        assertFalse("the rotation is off", WallpaperRotation.another(0, two));
        assertFalse("one picture chosen in the settings, or only one for this hour", WallpaperRotation.another(5, two.subList(0, 1)));
        assertFalse("no wallpaper", WallpaperRotation.another(5, two.subList(0, 0)));
        // What the voice leaves behind makes the turn come at once, whatever the interval, and the picture is another one.
        assertTrue(read("src/main/java/com/gathin/tvhome/WallpaperPlayer.java").contains("putLong(\"changed\", 0)"));
        assertTrue(WallpaperRotation.due(0, 1_000, 1440 * 60_000L));
        assertEquals("b.jpg", WallpaperRotation.pick(two, "a.jpg", WallpaperRotation.ORDER_SHUFFLE, new java.util.Random(1)).getName());
    }

    /** The launchers before this one say one of these to a call they do not know: none may look like an answer of this one. */
    @Test public void theAnswerIsNotThatOfAnOlderLauncher() {
        for (String state : new String[] {Looks.DONE, Looks.UNKNOWN, Looks.NONE, Looks.LATE}) {
            assertFalse(state, Arrays.asList("ok", "off", "disabled", "refused").contains(state));
        }
    }

    /** One way in, behind the signature; the screens stay closed to the other apps, and what the agent gets cannot be changed. */
    @Test public void onlyTheAgentGetsIn() throws Exception {
        String provider = read("src/main/java/com/gathin/tvhome/TimerProvider.java"), looks = read("src/main/java/com/gathin/tvhome/Looks.java"), manifest = read("src/main/AndroidManifest.xml");
        int check = provider.indexOf("throw new SecurityException"), look = provider.indexOf("Looks.answer("), timers = provider.indexOf("if (timers == null) return state(\"off\")");
        assertTrue("after the signature check, before the timers, which may not be there", check > 0 && look > check && timers > look);
        assertEquals("once", look, provider.lastIndexOf("Looks.answer("));
        assertTrue(looks.contains("PendingIntent.FLAG_IMMUTABLE"));
        assertFalse(looks.contains("FLAG_MUTABLE"));
        for (String screen : new String[] {"FireworksActivity", "SnakeActivity", "SaverSettingsActivity"}) {
            Matcher m = Pattern.compile("<activity\\s[^>]*android:name=\"\\." + screen + "\"[^>]*>").matcher(manifest);
            assertTrue(screen, m.find());
            assertTrue(screen, m.group().contains("android:exported=\"false\""));
        }
    }
}
