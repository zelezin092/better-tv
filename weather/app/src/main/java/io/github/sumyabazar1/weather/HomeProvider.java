package io.github.sumyabazar1.weather;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/**
 * The line the launcher shows under the clock. The launcher asks from a background thread while Home is on
 * screen; the forecast is fetched only then, and at most every 30 minutes. A row's end_ms is when the launcher
 * should ask again.
 */
public final class HomeProvider extends ContentProvider {
    static final String[] COLUMNS = {"top_line", "word", "start_ms", "end_ms", "colour", "calendar",
            "turn_seconds", "headline", "detail", "kind", "code", "is_day", "sunrise", "sunset", "read_ms"};
    /**
     * Where the launcher's screensaver scenes find the sky, four columns that are the same in every row, and after them
     * when the weather was read, for the assistant. Others know the first columns by their place: a new one goes to the end.
     */
    private static final int SKY = 10, READ = 14;
    private static final String TURNS = "content://br.tv.clima.painel/turns";
    private static final long MINUTE = 60_000L;
    private static final long STALE_LIMIT = 3 * 60 * MINUTE;

    private Forecast.Report report;
    /** The tide, asked for at most once for each reading of the weather, and only when Home wants its line. */
    private Forecast.Sea sea;
    private Forecast.Report seaOf;
    private long fetchedAt;
    /** The same moment on the clock that nobody sets, which only counts. */
    private long fetchedReal;
    private long lastTry;
    private final Look look = new Look();
    private String placeKey = "";

    static synchronized void keep(SharedPreferences place, Forecast.Place p) {
        place.edit().putString("name", p.name).putString("detail", p.detail).putString("country", p.country)
                .putLong("lat", Double.doubleToRawLongBits(p.latitude))
                .putLong("lon", Double.doubleToRawLongBits(p.longitude)).apply();
    }

    /** The city the connection seems to be in. One picked in the app meanwhile stays. */
    static synchronized void keepFirst(SharedPreferences place, Forecast.Place p) {
        if (!place.contains("name")) keep(place, p);
    }

    /** Before anyone picks a city, the one the connection seems to be in. */
    static final class Look {
        interface Finder { Forecast.Place find() throws java.io.IOException, org.json.JSONException; }

        private long last, wait;
        private int failures;

        /** Whether there is a city now. Who asks while another is looking waits for that answer, and does not look again. */
        synchronized boolean placed(SharedPreferences place, Finder finder, java.util.function.LongSupplier clock) {
            if (place.contains("name")) return true;
            if (Math.abs(clock.getAsLong() - last) < wait) return false;
            int before = failures;
            failures = 0;
            try {
                Forecast.Place p = finder.find();
                if (p != null) keepFirst(place, p);
            } catch (java.io.FileNotFoundException refused) {
                // Android's name for any answer of 400 and up, "too many requests" too: insisting would make it worse.
            } catch (java.io.IOException noAnswer) {
                failures = before + 1;
            } catch (org.json.JSONException | RuntimeException noCity) {
                // It answered: asking again soon would not help.
            }
            // Counted from the end: without a network this can take longer than the wait itself.
            last = clock.getAsLong();
            wait = wait(failures);
            return place.contains("name");
        }

        /** A TV can start before its Wi-Fi: a minute after each of the first five failures in a row, then one more each time, up to the ten of an answer. */
        static long wait(int failures) { return failures == 0 ? 10 * MINUTE : Math.min(10, Math.max(1, failures - 4)) * MINUTE; }
    }

    /** "city": the name and, when known, the region, the country and its two letters, of the chosen place, for the assistant and its local news. */
    @Override
    public android.os.Bundle call(String method, String arg, android.os.Bundle extras) {
        if (!"city".equals(method)) return null;
        SharedPreferences place = getContext().getSharedPreferences("place", Context.MODE_PRIVATE);
        android.os.Bundle out = new android.os.Bundle();
        out.putString("name", place.getString("name", ""));
        out.putString("detail", place.getString("detail", ""));
        out.putString("country", place.getString("country", ""));
        return out;
    }

    /** The city or the weather changed in the app: a launcher on screen asks again, one off screen asks when it is back. */
    static void changed(Context ctx) { ctx.getContentResolver().notifyChange(Uri.parse(TURNS), null); }

    /** A row that only says why there is no weather: the sky and the time of the reading stay null. */
    static Object[] notice(Object... row) { return java.util.Arrays.copyOf(row, COLUMNS.length); }

    /** A row with the sky after it: the WMO code, 1 by day, and the hours of the sun as "05:03", empty when unknown; then when it was read. */
    static Object[] withSky(Object[] row, int code, boolean day, String sunrise, String sunset, long read) {
        Object[] out = java.util.Arrays.copyOf(row, COLUMNS.length);
        out[SKY] = code;
        out[SKY + 1] = day ? 1 : 0;
        out[SKY + 2] = hour(sunrise);
        out[SKY + 3] = hour(sunset);
        out[READ] = read;
        return out;
    }

    /** "2026-12-23T05:03" as "05:03". */
    static String hour(String iso) { return iso == null || iso.length() < 16 ? "" : iso.substring(11, 16); }

    private long age(long now) { return age(now - fetchedAt, android.os.SystemClock.elapsedRealtime() - fetchedReal); }

    /** How old the reading is: with the TV's clock put back it would look newer than it is. */
    static long age(long byTheClock, long real) { return Math.max(byTheClock, real); }

    private void add(MatrixCursor out, long read, Object... row) {
        out.addRow(withSky(row, report.code, report.day, report.sunrise, report.sunset, read));
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public synchronized Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        Context ctx = Language.wrap(getContext());
        SharedPreferences place = ctx.getSharedPreferences("place", Context.MODE_PRIVATE);
        if (!look.placed(place, Forecast::locate, System::currentTimeMillis)) {
            long ms = System.currentTimeMillis();
            MatrixCursor none = new MatrixCursor(COLUMNS);
            none.addRow(notice(ctx.getString(R.string.app_name), "", ms - 1000, ms + MINUTE, 0xFF90A4AE, "", 20,
                    ctx.getString(R.string.pick_first), "", "agora"));
            return none;
        }
        double lat = Double.longBitsToDouble(place.getLong("lat", 0));
        double lon = Double.longBitsToDouble(place.getLong("lon", 0));
        String name = place.getString("name", "");
        String key = lat + "," + lon;
        long now = System.currentTimeMillis();
        if (!key.equals(placeKey)) {
            placeKey = key;
            report = null;
            sea = null;
            lastTry = 0;
        }
        boolean stale = report == null || age(now) >= Forecast.REFRESH_MS || now < fetchedAt || report.over(now);
        if (stale && Math.abs(now - lastTry) >= 30_000) {
            lastTry = now;
            try {
                report = Forecast.fetch(lat, lon, 1);
                fetchedAt = System.currentTimeMillis();
                fetchedReal = android.os.SystemClock.elapsedRealtime();
                stale = false;
            } catch (Exception offline) {
                // Keeps the last reading for up to three hours; asked again below.
            }
        }
        now = System.currentTimeMillis();
        if (report != null && age(now) > STALE_LIMIT) report = null;
        // The launcher names the lines it wants; without that, the weather now and tomorrow.
        String asked = uri.getQueryParameter("itens"), items = "," + (asked == null ? "agora,amanha" : asked) + ",";
        MatrixCursor out = new MatrixCursor(COLUMNS);
        long start = now - 1000;
        if (report == null) {
            out.addRow(notice(name, "", start, now + MINUTE, 0xFF90A4AE, "", 20,
                    ctx.getString(R.string.home_offline), "", "agora"));
            return out;
        }
        // Asked again at midnight, and without internet then, only the days still to come are named.
        // On the clock of now, which may have been put back since the reading.
        long read = now - age(now);
        long end = Math.min(stale ? now + 5 * MINUTE : read + Forecast.REFRESH_MS, report.midnight(now));
        java.util.List<Forecast.Day> ahead = report.after(report.date(now));
        java.time.LocalDate tomorrow = report.date(now).plusDays(1);
        String sky = ctx.getString(Forecast.sky(report.code, report.day));
        if (items.contains(",agora,")) add(out, read, ctx.getString(R.string.home_now, name), "", start, end, 0xFF4FC3F7, "", 20,
                Forecast.degrees(report.tempC, false) + "°  " + sky,
                ctx.getString(R.string.home_detail, Forecast.degrees(report.today.maxC, false),
                        Forecast.degrees(report.today.minC, false), report.humidity), "agora");
        if (!ahead.isEmpty() && ahead.get(0).date.equals(tomorrow) && items.contains(",amanha,")) {
            Forecast.Day d = ahead.get(0);
            add(out, read, ctx.getString(R.string.home_tomorrow, name), "", start + 1, end, 0xFFFFB74D, "", 20,
                    Forecast.degrees(d.maxC, false) + "° / " + Forecast.degrees(d.minC, false) + "°",
                    ctx.getString(Forecast.sky(d.code, true)), "amanha");
        }
        if (!ahead.isEmpty() && items.contains(",dias,")) {
            StringBuilder high = new StringBuilder(), low = new StringBuilder();
            for (Forecast.Day d : ahead.subList(0, Math.min(3, ahead.size()))) {
                String day = d.date.format(java.time.format.DateTimeFormatter.ofPattern("EEE", java.util.Locale.getDefault())).replace(".", "");
                high.append(high.length() > 0 ? "  ·  " : "").append(day).append(' ').append(Forecast.degrees(d.maxC, false)).append('°');
                low.append(low.length() > 0 ? " · " : "").append(Forecast.degrees(d.minC, false)).append('°');
            }
            add(out, read, ctx.getString(R.string.home_days, name), "", start + 2, end, 0xFFFFB74D, "", 20,
                    high.toString(), ctx.getString(R.string.home_lows, low), "dias");
        }
        if (report.rainToday >= 0 && !report.over(now) && items.contains(",chuva,")) {
            add(out, read, ctx.getString(R.string.home_rain_top, name), "", start + 3, end, 0xFF64B5F6, "", 20,
                    ctx.getString(R.string.home_rain, report.rainToday),
                    report.rainTomorrow < 0 ? "" : ctx.getString(R.string.home_rain_tomorrow, report.rainTomorrow), "chuva");
        }
        if (report.sunrise.length() >= 16 && report.sunset.length() >= 16 && items.contains(",sol,")) {
            java.time.LocalTime up = java.time.LocalTime.parse(report.sunrise.substring(11, 16));
            java.time.LocalTime down = java.time.LocalTime.parse(report.sunset.substring(11, 16));
            int light = (int) Math.max(0, java.time.Duration.between(up, down).toMinutes());
            add(out, read, ctx.getString(R.string.home_sun_top, name), "", start + 4, end, 0xFFFFD54F, "", 20,
                    ctx.getString(R.string.home_sun, up.toString(), down.toString()),
                    ctx.getString(R.string.home_light, light / 60, light % 60), "sol");
        }
        if (items.contains(",ar,")) {
            String air = report.aqi < 0 ? "" : " · " + ctx.getString(R.string.aqi_line, report.aqi, ctx.getString(Forecast.aqiLabel(report.aqi)));
            add(out, read, ctx.getString(R.string.home_feels_top, name), "", start + 5, end, 0xFF80CBC4, "", 20,
                    ctx.getString(R.string.home_feels, Forecast.degrees(report.feelsC, false)),
                    ctx.getString(R.string.home_wind, report.windKmh) + air, "ar");
        }
        if (items.contains(",mare,")) tide(ctx, out, read, lat, lon, name, start + 6, end);
        return out;
    }

    /** Nothing at all for a place without sea, or when the tide could not be read. */
    private void tide(Context ctx, MatrixCursor out, long read, double lat, double lon, String name, long start, long end) {
        if (seaOf != report) {
            seaOf = report;
            try {
                sea = Forecast.sea(lat, lon);
            } catch (java.io.IOException | org.json.JSONException | RuntimeException unknown) {
                // The last one still holds: it goes to the end of tomorrow.
            }
        }
        if (sea == null) return;
        java.time.LocalDateTime now = java.time.LocalDateTime.now(sea.zone);
        java.util.List<Tide.Turn> next = Tide.after(sea.turns, now);
        if (next.isEmpty()) return;
        boolean pt = ctx.getResources().getConfiguration().getLocales().get(0).getLanguage().equals("pt");
        Tide.Turn t = next.get(0);
        String then = "";
        if (next.size() > 1) {
            Tide.Turn n = next.get(1);
            boolean tomorrow = n.when.toLocalDate().isAfter(now.toLocalDate());
            then = ctx.getString(n.high ? tomorrow ? R.string.tide_then_high_tomorrow : R.string.tide_then_high
                    : tomorrow ? R.string.tide_then_low_tomorrow : R.string.tide_then_low, Tide.hour(n.when, pt)) + " · ";
        }
        // Asked again when it turns, for the next one.
        long turns = t.when.toInstant(sea.zone).toEpochMilli();
        add(out, read, ctx.getString(R.string.tide_top, name), "", start, Math.max(start + 2000, Math.min(end, turns)), 0xFF4DD0E1, "", 20,
                ctx.getString(t.high ? R.string.tide_high : R.string.tide_low, Tide.hour(t.when, pt)),
                then + ctx.getString(R.string.tide_estimate), "mare");
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] args) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { return 0; }
}
