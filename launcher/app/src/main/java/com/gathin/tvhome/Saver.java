package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Random;

/** Local change: what the owner chose for the screensaver, in SaverSettingsActivity. */
final class Saver {
    static final String SCENE = "saver_scene", COLOUR = "saver_colour", SPEED = "saver_speed", LIGHT = "saver_light",
            CLOCK = "saver_clock", SIZE = "saver_clock_size", WEATHER = "saver_weather", IDLE = "saver_idle_minutes",
            CHANGE = "saver_change_minutes", NIGHT = "saver_night", FACE = "saver_clock_face";
    static final String SURPRISE = "SURPRISE";
    /** Minutes without a key on Home; 0 is never. */
    static final int[] MINUTES = {0, 1, 2, 3, 5, 10, 15, 30};
    /** Minutes until "Surprise me" brings another scene in by itself; 0 is never. */
    static final int[] CHANGES = {0, 5, 10, 20, 30, 60};
    private static final int CHANGE_STARTS = 20;
    /** The night on offer: the hour it begins and the hour it is over. The first is no night at all. */
    static final int[][] NIGHTS = {{0, 0}, {22, 6}, {23, 7}, {0, 8}};
    /** How much of the light the night takes away, at the least. */
    private static final float NIGHT_SHADE = .8f;
    static final int[] LIGHTS = {40, 60, 80, 100};
    static final float[] SPEEDS = {.55f, 1, 1.7f}, SIZES = {.7f, 1, 1.3f};
    /** 0 is the scene's own colours. */
    static final int[] COLOURS = {0, 0xFFFFC27A, 0xFF4D8DFF, 0xFF35D6A0, 0xFFA06BFF, 0xFFFF5C93, 0xFFF6F1EA};

    /** How the time is drawn; the first is the clock of the layout, the others are ClockFace's. Saved by their place. */
    enum Face { CLASSIC, STACKED, ANALOGUE, FLIP }

    enum Scene {
        WALLPAPER(R.string.saver_wallpaper, false), GLOW(R.string.saver_glow, false), BLACK(R.string.saver_black, false),
        STARS(R.string.saver_stars, true), AURORA(R.string.saver_aurora, true), FIREFLIES(R.string.saver_fireflies, true),
        SNOW(R.string.saver_snow, true), BUBBLES(R.string.saver_bubbles, true), RAIN(R.string.saver_rain, true),
        FIREWORKS(R.string.saver_fireworks, true), AQUARIUM(R.string.saver_aquarium, true),
        /** The windows are the last ones, from here on (surprise). */
        RECIFE(R.string.saver_recife, true),
        SAO_PAULO(Skyline.Town.SAO_PAULO), NEW_YORK(Skyline.Town.NEW_YORK), TORONTO(Skyline.Town.TORONTO), PARIS(Skyline.Town.PARIS),
        LONDON(Skyline.Town.LONDON), TOKYO(Skyline.Town.TOKYO);

        final int label;
        /** Drawn frame by frame by SaverView. */
        final boolean moves;
        /** Of the windows on other cities. */
        final Skyline.Town town;

        Scene(int label, boolean moves) {
            this.label = label;
            this.moves = moves;
            town = null;
        }

        Scene(Skyline.Town town) {
            label = R.string.saver_window;
            moves = true;
            this.town = town;
        }

        boolean window() { return town != null || this == RECIFE; }

        String name(Context c) { return town == null ? c.getString(label) : c.getString(label, town.name(c.getResources().getConfiguration().getLocales().get(0))); }
    }

    final boolean surprise, clock, weather;
    final Scene scene;
    final int colour, light;
    final float speed, size;
    /** Minutes, as in CHANGES, and a place in NIGHTS. */
    final int change, night;
    final Face face;

    /** themes: what the theme asks for, until the owner picks a scene. */
    Saver(SharedPreferences p, Scene themes) {
        String name = p.getString(SCENE, "");
        surprise = SURPRISE.equals(name);
        scene = named(name, themes);
        colour = COLOURS[within(p.getInt(COLOUR, 0), COLOURS.length)];
        speed = SPEEDS[within(p.getInt(SPEED, 1), SPEEDS.length)];
        light = LIGHTS[within(p.getInt(LIGHT, LIGHTS.length - 1), LIGHTS.length)];
        clock = p.getBoolean(CLOCK, true);
        size = SIZES[within(p.getInt(SIZE, 1), SIZES.length)];
        weather = p.getBoolean(WEATHER, true);
        change = Math.max(0, p.getInt(CHANGE, CHANGE_STARTS));
        night = within(p.getInt(NIGHT, 0), NIGHTS.length);
        face = Face.values()[within(p.getInt(FACE, 0), Face.values().length)];
    }

    static Scene themes(Config c) { return c.clockWallpaper ? Scene.WALLPAPER : c.clockGlow ? Scene.GLOW : Scene.BLACK; }

    /** The owner's pick, on the settings page or by voice; null is another one each time. Home reads it again on its way back. */
    static void keep(SharedPreferences choices, Scene scene) {
        choices.edit().putString(SCENE, scene == null ? SURPRISE : scene.name())
                .putLong(Config.LIVE_REVISION_KEY, choices.getLong(Config.LIVE_REVISION_KEY, 0) + 1).apply();
    }

    static Scene named(String name, Scene otherwise) {
        for (Scene s : Scene.values()) if (s.name().equals(name)) return s;
        return otherwise;
    }

    /** The scene for this time: the chosen one, or any when the owner likes surprises. The windows together count as one. */
    Scene now(Random random) { return surprise ? surprise(random) : scene; }

    static Scene surprise(Random random) {
        int kinds = Scene.RECIFE.ordinal() + 1, i = random.nextInt(kinds);
        return Scene.values()[i < kinds - 1 ? i : i + random.nextInt(Scene.values().length - i)];
    }

    /** Another surprise, never the one on screen. */
    static Scene next(Random random, Scene now) {
        Scene s;
        do s = surprise(random); while (s == now);
        return s;
    }

    /** Whether this minute of the day is in the night of that choice; most nights go past midnight. */
    static boolean night(int minuteOfDay, int choice) {
        int[] hours = NIGHTS[within(choice, NIGHTS.length)];
        int from = hours[0] * 60, to = hours[1] * 60;
        return from <= to ? minuteOfDay >= from && minuteOfDay < to : minuteOfDay >= from || minuteOfDay < to;
    }

    /**
     * The scene to put in place of the one on screen, or null to leave it: black when the night begins, the owner's when it
     * is over, and another surprise when this one has had its minutes.
     */
    Scene due(Random random, Scene now, boolean wasNight, boolean isNight, int minutes) {
        if (isNight != wasNight) return isNight ? Scene.BLACK : surprise ? next(random, now) : scene;
        return surprise && !isNight && change > 0 && minutes >= change ? next(random, now) : null;
    }

    /** How dark the shade over everything is, from 0 to 1. */
    float shade(boolean isNight) { return Math.max(1 - light / 100f, isNight ? NIGHT_SHADE : 0); }

    static int within(int i, int count) { return Math.max(0, Math.min(count - 1, i)); }

    static int minutes(SharedPreferences p, int themes) { return Math.max(0, p.getInt(IDLE, themes)); }

    /** The place on the slider that is nearest from below. */
    static int minutesAt(int minutes) { return at(MINUTES, minutes); }

    static int at(int[] places, int minutes) {
        int at = 0;
        while (at < places.length - 1 && places[at + 1] <= minutes) at++;
        return at;
    }
}
