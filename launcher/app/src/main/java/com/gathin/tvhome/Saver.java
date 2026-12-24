package com.gathin.tvhome;

import android.content.SharedPreferences;

import java.util.Random;

/** Local change: what the owner chose for the screensaver, in SaverSettingsActivity. */
final class Saver {
    static final String SCENE = "saver_scene", COLOUR = "saver_colour", SPEED = "saver_speed", LIGHT = "saver_light",
            CLOCK = "saver_clock", SIZE = "saver_clock_size", WEATHER = "saver_weather", IDLE = "saver_idle_minutes";
    static final String SURPRISE = "SURPRISE";
    /** Minutes without a key on Home; 0 is never. */
    static final int[] MINUTES = {0, 1, 2, 3, 5, 10, 15, 30};
    static final int[] LIGHTS = {40, 60, 80, 100};
    static final float[] SPEEDS = {.55f, 1, 1.7f}, SIZES = {.7f, 1, 1.3f};
    /** 0 is the scene's own colours. */
    static final int[] COLOURS = {0, 0xFFFFC27A, 0xFF4D8DFF, 0xFF35D6A0, 0xFFA06BFF, 0xFFFF5C93, 0xFFF6F1EA};

    enum Scene {
        WALLPAPER(R.string.saver_wallpaper, false), GLOW(R.string.saver_glow, false), BLACK(R.string.saver_black, false),
        STARS(R.string.saver_stars, true), AURORA(R.string.saver_aurora, true), FIREFLIES(R.string.saver_fireflies, true),
        SNOW(R.string.saver_snow, true), BUBBLES(R.string.saver_bubbles, true), RAIN(R.string.saver_rain, true),
        FIREWORKS(R.string.saver_fireworks, true), RECIFE(R.string.saver_recife, true);

        final int label;
        /** Drawn frame by frame by SaverView. */
        final boolean moves;

        Scene(int label, boolean moves) {
            this.label = label;
            this.moves = moves;
        }
    }

    final boolean surprise, clock, weather;
    final Scene scene;
    final int colour, light;
    final float speed, size;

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
    }

    static Scene themes(Config c) { return c.clockWallpaper ? Scene.WALLPAPER : c.clockGlow ? Scene.GLOW : Scene.BLACK; }

    static Scene named(String name, Scene otherwise) {
        for (Scene s : Scene.values()) if (s.name().equals(name)) return s;
        return otherwise;
    }

    /** The scene for this time: the chosen one, or any when the owner likes surprises. */
    Scene now(Random random) { return surprise ? Scene.values()[random.nextInt(Scene.values().length)] : scene; }

    static int within(int i, int count) { return Math.max(0, Math.min(count - 1, i)); }

    static int minutes(SharedPreferences p, int themes) { return Math.max(0, p.getInt(IDLE, themes)); }

    /** The place on the slider that is nearest from below. */
    static int minutesAt(int minutes) {
        int at = 0;
        while (at < MINUTES.length - 1 && MINUTES[at + 1] <= minutes) at++;
        return at;
    }
}
