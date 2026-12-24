package com.gathin.tvhome;

/**
 * Local change: the sky of the "Window on ..." scenes. Pure maths, no Android types and no clock of its own. The
 * colours hang on the real sunrise and sunset, so a December evening and a June one each darken at their hour.
 */
final class RiverSky {
    /** Recife's usual hours, for when the weather did not say. */
    static final int SUNRISE = 5 * 60 + 15, SUNSET = 17 * 60 + 30;
    private static final double MONTH = 29.530588853;
    /** A new moon: 2000-01-06 18:14 UTC. */
    private static final long NEW_MOON_MS = 947182440000L;

    private static final int[] NIGHT = {0xFF04060F, 0xFF081026, 0xFF14203C}, DAWN = {0xFF1A2148, 0xFF6B4470, 0xFFD9805F},
            MORNING = {0xFF2A5C93, 0xFF7C9DB8, 0xFFE3B98A}, DAY = {0xFF1B4F86, 0xFF3474A8, 0xFF6FA3BF},
            GOLD = {0xFF2C4675, 0xFF9A6B78, 0xFFE8974E}, DUSK = {0xFF171B40, 0xFF4F3563, 0xFFB65E55};
    private static final int GREY = 0xFF59636E;

    /** Top, middle and horizon. */
    final int[] colours = new int[3];
    /** 0 by day, 1 at night. */
    final float dark;
    /** Share of the windows with their light on. */
    final float lit;
    /** Where the sun is in its day, 0 rising and 1 setting; outside that it is under the horizon. */
    final float sun;
    /** 0 for a clear sky, 1 for a closed one. */
    final float cloud;
    /** Lines of rain, 0 to 60. */
    final int rain;

    RiverSky(int minute, int sunrise, int sunset, int code) {
        if (sunrise < 0 || sunset < 0 || sunrise + 180 > sunset) {
            sunrise = SUNRISE;
            sunset = SUNSET;
        }
        int[] at = {sunrise - 75, sunrise - 25, sunrise + 15, sunrise + 90, sunset - 90, sunset - 12, sunset + 22, sunset + 70};
        int[][] skies = {NIGHT, DAWN, MORNING, DAY, DAY, GOLD, DUSK, NIGHT};
        cloud = cloud(code);
        rain = rain(code);
        for (int i = 0; i < 3; i++) {
            int c = skies[0][i];
            for (int k = 0; k < at.length - 1; k++) if (minute >= at[k]) c = Sky.lerpColor(skies[k][i], skies[k + 1][i], share(minute, at[k], at[k + 1]));
            // Clouds take the colour away, but not the darkness of the night.
            colours[i] = Sky.lerpColor(c, Sky.lerpColor(GREY, NIGHT[i], night(minute, sunrise, sunset) * .85f), cloud * .6f);
        }
        dark = night(minute, sunrise, sunset);
        float late = minute >= 22 * 60 ? 1 - .6f * share(minute, 22 * 60, 24 * 60) : minute < sunrise ? .4f : 1;
        lit = Math.max(1 - share(minute, sunrise - 40, sunrise + 5), share(minute, sunset - 25, sunset + 30)) * .75f * late;
        sun = (minute - sunrise) / (float) (sunset - sunrise);
    }

    /** Whether what stands under this sky looks just as it did under that one. */
    boolean paintsLike(RiverSky o) {
        return o != null && dark == o.dark && lit == o.lit && cloud == o.cloud && java.util.Arrays.equals(colours, o.colours);
    }

    private static float share(int minute, int from, int to) { return Math.max(0, Math.min(1, (minute - from) / (float) (to - from))); }

    private static float night(int minute, int sunrise, int sunset) {
        return Math.max(1 - share(minute, sunrise - 50, sunrise + 30), share(minute, sunset - 30, sunset + 50));
    }

    /** Open-Meteo's WMO codes; an unknown one is a clear sky. */
    static float cloud(int code) {
        if (code < 1 || code > 99) return 0;
        return code == 1 ? .15f : code == 2 ? .4f : code < 50 ? .8f : 1;
    }

    static int rain(int code) {
        if (code >= 51 && code <= 57) return 24;                 // drizzle
        if (code == 61 || code == 66 || code == 80) return 34;
        if (code == 63 || code == 81) return 46;
        return code == 65 || code == 67 || code == 82 || code >= 95 && code <= 99 ? 60 : 0;
    }

    /** 0 is a new moon, a half a full one. */
    static float moon(long epochMs) {
        double months = (epochMs - NEW_MOON_MS) / 86_400_000.0 / MONTH;
        return (float) (months - Math.floor(months));
    }

    /** Where the moon is on its way over the sky, 0 rising and 1 setting; outside that it is not up. A new moon goes with the sun. */
    static float moonPath(int minute, int sunrise, int sunset, float phase) {
        double turn = (minute - (sunrise + sunset) / 2.0) / 1440 - phase + .25;
        return (float) ((turn - Math.floor(turn)) * 2);
    }
}
