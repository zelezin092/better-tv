package io.github.sumyabazar1.weather;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The tables that turn Open-Meteo's numbers into words and colours. */
public class ForecastTest {
    @Test
    public void aqiBandsFollowTheUsScale() {
        assertEquals(0, Forecast.aqiBand(0));
        assertEquals(0, Forecast.aqiBand(50));
        assertEquals(1, Forecast.aqiBand(51));
        assertEquals(1, Forecast.aqiBand(100));
        assertEquals(2, Forecast.aqiBand(150));
        assertEquals(3, Forecast.aqiBand(151));
        assertEquals(4, Forecast.aqiBand(300));
        assertEquals(5, Forecast.aqiBand(500));
    }

    @Test
    public void onlyTheYellowBandGetsDarkText() {
        assertEquals(0xFF1A1A1A, Forecast.aqiTextColour(55));
        assertEquals(0xFFFFFFFF, Forecast.aqiTextColour(20));
        assertEquals(0xFFFFFFFF, Forecast.aqiTextColour(180));
    }

    @Test
    public void skyWordsAreAsFineAsTheCode() {
        assertEquals(R.string.sky_sunny, Forecast.sky(0, true));
        assertEquals(R.string.sky_clear, Forecast.sky(0, false));
        assertEquals(R.string.sky_partly_cloudy, Forecast.sky(2, true));
        assertEquals(R.string.sky_light_snow, Forecast.sky(71, true));
        assertEquals(R.string.sky_heavy_snow, Forecast.sky(75, true));
        assertEquals(R.string.sky_snow_showers, Forecast.sky(86, true));
        assertEquals(R.string.sky_thunderstorm, Forecast.sky(99, true));
        assertEquals(R.string.sky_cloudy, Forecast.sky(42, true));   // a code WMO does not use
    }

    @Test
    public void rainNearFreezingInDryAirIsSnow() {
        // The Ulaanbaatar blizzard: ICON said light rain (61) at 1.1 °C and 86 % humidity.
        assertEquals(71, Forecast.snowIfCold(61, 1.1, 86));
        assertEquals(73, Forecast.snowIfCold(63, 0.5, 80));
        assertEquals(75, Forecast.snowIfCold(82, -1, 90));
        // Warm rain stays rain; freezing rain stays freezing rain; dry codes are untouched.
        assertEquals(61, Forecast.snowIfCold(61, 6, 90));
        assertEquals(66, Forecast.snowIfCold(66, 0, 95));
        assertEquals(3, Forecast.snowIfCold(3, -5, 60));
    }

    @Test
    public void forecastDaysStayBetweenThreeAndSeven() {
        assertEquals(3, Forecast.forecastDays(3));
        assertEquals(7, Forecast.forecastDays(7));
        assertEquals(3, Forecast.forecastDays(0));
        assertEquals(7, Forecast.forecastDays(16));
    }

    @Test
    public void wetBulbMatchesStull() {
        // Stull (2011): 20 °C and 50 % give a wet-bulb of about 13.7 °C.
        assertEquals(13.7, Forecast.wetBulb(20, 50), 0.1);
        assertEquals(true, Forecast.wetBulb(1.1, 86) < 1.0);
    }

    @Test
    public void degreesRoundOnlyOnceInEitherUnit() {
        assertEquals(22, Forecast.degrees(21.6, false));
        assertEquals(71, Forecast.degrees(21.6, true));   // 70.88, not 22 °C rounded first (71.6 -> 72)
        assertEquals(32, Forecast.degrees(0, true));
        assertEquals(-40, Forecast.degrees(-40, true));
        assertEquals(212, Forecast.degrees(100, true));
    }

    @Test
    public void windInMilesPerHour() {
        assertEquals(0, Forecast.mph(0));
        assertEquals(10, Forecast.mph(16));
        assertEquals(62, Forecast.mph(100));
    }

    @Test
    public void rowsCarryTheSkyAtTheirEnd() {
        Object[] row = {"Recife", "", 1L, 2L, 3, "", 20, "28°", "", "agora"};
        Object[] sky = HomeProvider.withSky(row, 61, true, "2026-12-23T05:03", "2026-12-23T17:36", 1_798_100_000_000L);
        assertEquals(15, sky.length);
        assertEquals("agora", sky[9]);
        assertEquals(61, sky[10]);
        assertEquals(1, sky[11]);
        assertEquals("05:03", sky[12]);
        assertEquals("17:36", sky[13]);
        assertEquals(1_798_100_000_000L, sky[14]);
        assertEquals("", HomeProvider.withSky(row, 0, false, "", null, 1)[12]);
        assertEquals("", HomeProvider.hour(null));
    }

    /** The launcher takes the first seven columns by their place and the others by name; the assistant all by name. */
    @Test
    public void aNewColumnGoesAfterTheOnesOthersKnow() {
        assertEquals(java.util.Arrays.asList("top_line", "word", "start_ms", "end_ms", "colour", "calendar", "turn_seconds",
                "headline", "detail", "kind", "code", "is_day", "sunrise", "sunset", "read_ms"), java.util.Arrays.asList(HomeProvider.COLUMNS));
        Object[] notice = HomeProvider.notice("Recife", "", 1L, 2L, 3, "", 20, "Offline", "", "agora");
        assertEquals(15, notice.length);
        assertEquals("agora", notice[9]);
        for (int i = 10; i < 15; i++) assertEquals(null, notice[i]);
    }

    /** The reading of 40 minutes ago, after the clock was put back an hour, is not a new one. */
    @Test
    public void aClockPutBackMakesNoReadingNew() {
        assertEquals(40 * 60_000L, HomeProvider.age(-20 * 60_000L, 40 * 60_000L));
        assertEquals(70 * 60_000L, HomeProvider.age(10 * 60_000L, 70 * 60_000L));
        assertEquals("nor does one put forward", 95 * 60_000L, HomeProvider.age(95 * 60_000L, 35 * 60_000L));
    }

    private static long at(String utc) { return java.time.Instant.parse(utc).toEpochMilli(); }

    @Test
    public void tomorrowIsTodayAfterMidnightAtThePlace() {
        java.time.LocalDate d24 = java.time.LocalDate.of(2026, 12, 24);
        Forecast.Report r = new Forecast.Report(28, 30, 0, true, java.util.Arrays.asList(new Forecast.Day(d24.plusDays(1), 0, 30, 24),
                new Forecast.Day(d24.plusDays(2), 0, 31, 25)), -1, 70, 10);
        r.today = new Forecast.Day(d24, 0, 30, 24);
        r.zone = java.time.ZoneOffset.ofHours(-3);
        assertEquals(false, r.over(at("2026-12-25T02:59:00Z")));
        assertEquals(true, r.over(at("2026-12-25T03:01:00Z")));
        assertEquals(at("2026-12-25T03:00:00Z"), r.midnight(at("2026-12-25T02:50:00Z")));
        assertEquals(2, r.after(r.date(at("2026-12-25T02:59:00Z"))).size());
        assertEquals(d24.plusDays(2), r.after(r.date(at("2026-12-25T03:01:00Z"))).get(0).date);
    }

    @Test
    public void findsTheRightCityAmongNamesakes() {
        Forecast.Place brazil = new Forecast.Place("Recife", "Pernambuco, Brasil", -8.05, -34.88), other = new Forecast.Place("Recife", "Bahia, Brasil", -12.9, -38.4);
        assertEquals(brazil, Forecast.nearest(java.util.Arrays.asList(other, brazil), -8.0009, -34.8687));
        org.junit.Assert.assertNull(Forecast.nearest(java.util.Collections.singletonList(other), -8.0, -34.9));
        org.junit.Assert.assertNull(Forecast.nearest(java.util.Collections.emptyList(), 0, 0));
        // Across the date line, two places can be neighbours.
        Forecast.Place fiji = new Forecast.Place("Taveuni", "Fiji", -16.8, -179.97);
        assertEquals(fiji, Forecast.nearest(java.util.Collections.singletonList(fiji), -16.8, 179.95));
    }
}
