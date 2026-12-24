package com.gathin.tvhome;

import android.content.ContentResolver;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * game_day (config.xml or a theme): each team's next game in the race panel's place, from an add-on such as
 * Game Day, rotating with the theme's F1 weekend. The launcher only reads what the add-on publishes and stays
 * offline. Contract: docs/modules.md.
 */
final class GameDay {
    static final String META = "com.gathin.tvhome.games";
    static final int TURN_DEFAULT = 30;
    private static final String AGENT = "br.tv.agente", AGENDA = "br.tv.agente.agenda";
    private static final String[] COLUMNS = {"top_line", "word", "start_ms", "end_ms", "colour", "calendar", "turn_seconds",
            "headline", "detail", "kind", "code", "is_day", "sunrise", "sunset"};
    /** Local change: the reading on the way back to Home waits for the first frames, and is skipped when this fresh. */
    private static final long SETTLE_MS = 1000, FRESH_MS = 60_000;

    private final Context ctx;
    private final Uri uri;
    /** Local change: the agent's agenda, one more source for the same place. Null when it is not installed. */
    private Uri agenda;
    private final Handler main;
    private final Runnable onChange;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ContentObserver observer;
    private boolean watching;
    /** Local change: on screen; a source changed while it was not; a reading is about to start. */
    private boolean visible, changed, waiting;
    private final Runnable later = this::read;
    private List<Turn> turns = Collections.emptyList();
    /** Local change: what the owner chose to see, and the last answer of each source. */
    private volatile Panel panel;
    private List<Object[]> weatherRows = new ArrayList<>(), agentRows = new ArrayList<>();
    private long lastRead;
    /** Local change: only the weather now, for the screensaver, whatever the panel shows. */
    private boolean weatherOnly;

    private GameDay(Context ctx, Uri uri, Handler main, Runnable onChange) {
        this.ctx = ctx;
        this.uri = uri;
        this.main = main;
        this.onChange = onChange;
        panel = load();
        observer = new ContentObserver(main) {
            @Override
            public void onChange(boolean selfChange) {
                if (visible) read();
                else changed = true;
            }
        };
    }

    /**
     * Null when the key is empty, the package is not installed, or it names no provider of its own in a
     * {@value #META} meta-data. Naming the package is the owner's opt-in.
     */
    static GameDay create(Context ctx, String pkg, Handler main, Runnable onChange) {
        if (pkg == null || pkg.trim().isEmpty()) return null;
        try {
            PackageManager pm = ctx.getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(pkg.trim(), PackageManager.GET_META_DATA);
            String authority = info.metaData == null ? null : info.metaData.getString(META);
            if (authority == null || authority.trim().isEmpty()) return null;
            // The provider must be the named package's own, not another app's that claims the authority.
            ProviderInfo provider = pm.resolveContentProvider(authority.trim(), 0);
            if (provider == null || !pkg.trim().equals(provider.packageName)) return null;
            Uri uri = new Uri.Builder().scheme(ContentResolver.SCHEME_CONTENT).authority(authority.trim()).appendPath("turns").build();
            GameDay day = new GameDay(ctx, uri, main, onChange);
            ProviderInfo agent = pm.resolveContentProvider(AGENDA, 0);
            if (agent != null && AGENT.equals(agent.packageName)) day.agenda = Uri.parse("content://" + AGENDA + "/turns");
            return day;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    static GameDay weather(Context ctx, String pkg, Handler main, Runnable onChange) {
        GameDay day = create(ctx, pkg, main, onChange);
        if (day == null) return null;
        day.weatherOnly = true;
        day.panel = day.load();
        return day;
    }

    private Panel load() { return new Panel(ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE), weatherOnly); }

    Panel panel() { return panel; }

    /** The choices changed. */
    void reload() {
        panel = load();
        if (visible) read();
        else changed = true;
    }

    /** News and prices grow old without a row ending; the sources keep their own copies, so asking is cheap. */
    boolean old() { return android.os.SystemClock.elapsedRealtime() - lastRead > 10 * 60_000L; }

    /** Home is on screen: read, the first time at once, and watch for changes. */
    void start() {
        visible = true;
        if (!watching) {
            try {
                ctx.getContentResolver().registerContentObserver(uri, false, observer);
                watching = true;
                if (agenda != null) ctx.getContentResolver().registerContentObserver(agenda, false, observer);
            } catch (SecurityException e) {
                // The add-on's provider went away; the panel keeps what it had.
            }
        }
        if (lastRead == 0) read();
        else if (changed || android.os.SystemClock.elapsedRealtime() - lastRead > FRESH_MS) {
            waiting = true;
            main.removeCallbacks(later);
            main.postDelayed(later, SETTLE_MS);
        }
    }

    /** Home is off screen: nothing is read until it is back, only a change is noted. */
    void stop() {
        visible = false;
        waiting = false;
        main.removeCallbacks(later);
    }

    /** Reads now, unless a reading is about to start. */
    void ask() { if (!waiting) read(); }

    void shutdown() {
        stop();
        if (watching) ctx.getContentResolver().unregisterContentObserver(observer);
        watching = false;
        io.shutdownNow();
    }

    /** One query off the main thread (the provider lives in the add-on's process), then onChange on the main thread. */
    void read() {
        main.removeCallbacks(later);
        waiting = changed = false;
        lastRead = android.os.SystemClock.elapsedRealtime();
        try {
            io.execute(() -> {
                Panel p = panel;
                // The weather goes on screen without waiting for the news.
                weatherRows = ask(p, uri, Panel.WEATHER, weatherRows);
                publish();
                agentRows = ask(p, agenda, Panel.AGENT, agentRows);
                publish();
            });
        } catch (RejectedExecutionException shutDown) {
            // Home is being destroyed.
        }
    }

    /** A source that is gone or crashed mid-query keeps what is on screen. */
    private List<Object[]> ask(Panel p, Uri from, int source, List<Object[]> before) {
        List<Object[]> rows = new ArrayList<>();
        if (from == null || !p.on || p.wanted(source).isEmpty()) return rows;
        try {
            query(p.ask(from, source), rows);
            return rows;
        } catch (RuntimeException gone) {
            return before;
        }
    }

    private void publish() {
        List<Object[]> rows = new ArrayList<>(weatherRows);
        rows.addAll(agentRows);
        List<Turn> parsed = fromRows(rows);
        main.post(() -> {
            turns = parsed;
            onChange.run();
        });
    }

    private void query(Uri from, List<Object[]> rows) {
        try (Cursor c = ctx.getContentResolver().query(from, COLUMNS, null, null, null)) {
            while (c != null && c.moveToNext()) {
                rows.add(new Object[] {c.getString(0), c.getString(1), c.getLong(2), c.getLong(3), c.getInt(4),
                        c.getString(5), c.getInt(6), text(c, "headline"), text(c, "detail"), text(c, "kind"),
                        number(c, "code"), number(c, "is_day"), text(c, "sunrise"), text(c, "sunset")});
            }
        }
    }

    /** Optional columns (local change, for the weather): empty when the add-on does not send them. */
    private static String text(Cursor c, String column) {
        int i = c.getColumnIndex(column);
        return i < 0 ? "" : c.getString(i);
    }

    /** The same for a number: null when it is not sent. */
    private static Integer number(Cursor c, String column) {
        int i = c.getColumnIndex(column);
        return i < 0 || c.isNull(i) ? null : c.getInt(i);
    }

    /** "05:03" as minutes of the day, -1 for anything else. */
    static int minutes(Object hour) {
        if (!(hour instanceof String) || !((String) hour).matches("([01]\\d|2[0-3]):[0-5]\\d")) return -1;
        String s = (String) hour;
        return Integer.parseInt(s.substring(0, 2)) * 60 + Integer.parseInt(s.substring(3));
    }

    List<Turn> turns() {
        return turns;
    }

    int turnSeconds() {
        return panel.seconds;
    }

    /** The add-on's rows as turns; a row without a top line or with impossible times is skipped. */
    static List<Turn> fromRows(List<Object[]> rows) {
        List<Turn> out = new ArrayList<>();
        for (Object[] r : rows) {
            if (!(r[0] instanceof String) || ((String) r[0]).isEmpty()) continue;
            long start = r[2] instanceof Number ? ((Number) r[2]).longValue() : -1;
            long end = r[3] instanceof Number ? ((Number) r[3]).longValue() : -1;
            if (start < 0 || end <= start) continue;
            String word = r[1] instanceof String ? (String) r[1] : "";
            int colour = r[4] instanceof Number ? ((Number) r[4]).intValue() : 0xFFFFFFFF;
            Turn turn = new Turn((String) r[0], word, start, end, colour);
            if (r.length > 8) {
                turn.headline = r[7] instanceof String ? (String) r[7] : "";
                turn.detail = r[8] instanceof String ? (String) r[8] : "";
                turn.kind = r.length > 9 && r[9] instanceof String ? (String) r[9] : "";
            }
            if (r.length > 13) {
                turn.code = r[10] instanceof Number ? ((Number) r[10]).intValue() : -1;
                turn.day = r[11] instanceof Number ? ((Number) r[11]).intValue() : -1;
                turn.sunrise = minutes(r[12]);
                turn.sunset = minutes(r[13]);
            }
            out.add(turn);
        }
        return out;
    }

    /** 10 to 120 seconds per turn, as the add-on's settings allow; anything else is the default. */
    static int turnSeconds(List<Object[]> rows) {
        if (rows.isEmpty() || !(rows.get(0)[6] instanceof Number)) return TURN_DEFAULT;
        int s = ((Number) rows.get(0)[6]).intValue();
        return s >= 10 && s <= 120 ? s : TURN_DEFAULT;
    }

    /** One turn in the rotation: a game from the add-on, or the theme's F1 weekend ({@link #f1}). */
    static final class Turn {
        final String topLine;
        /** "Puck drop": the countdown reads "Puck drop in 2h 18m". */
        final String word;
        /** For the F1 turn: when its next session starts, or now while one is live (the sort key). */
        final long startMs;
        final long endMs;
        /** ARGB, for the short bar. */
        final int colour;
        final boolean f1;
        /** Local change: shown as written instead of a countdown, with detail under it. */
        String headline = "";
        String detail = "";
        /** Which of {@link Panel.Item} it is; empty for another add-on's row. */
        String kind = "";
        /** Local change, for the screensaver: the WMO weather code, 1 by day, and the sun's minutes; -1 when not sent. */
        int code = -1, day = -1, sunrise = -1, sunset = -1;

        Turn(String topLine, String word, long startMs, long endMs, int colour) {
            this(topLine, word, startMs, endMs, colour, false);
        }

        private Turn(String topLine, String word, long startMs, long endMs, int colour, boolean f1) {
            this.topLine = topLine;
            this.word = word;
            this.startMs = startMs;
            this.endMs = endMs;
            this.colour = colour;
            this.f1 = f1;
        }
    }

    /**
     * The turns to rotate through, soonest first: the games that have not ended, and the F1 weekend as one turn
     * while the race panel would show it (sorted by its next session, or now while a session is live).
     */
    static List<Turn> merge(List<Turn> games, RaceWeekend.State f1, long nowMs) {
        List<Turn> out = new ArrayList<>();
        for (Turn t : games) {
            // A written line stays for its next reading instead of leaving a gap.
            if (t.endMs > nowMs || !t.headline.isEmpty() && t.endMs > nowMs - 120_000L) out.add(t);
        }
        if (f1 != null) {
            long key = f1.live == null && f1.next != null ? f1.next.start.toEpochMilli() : nowMs;
            out.add(new Turn("", "", key, Long.MAX_VALUE, 0, true));
        }
        Collections.sort(out, Comparator.comparingLong(t -> t.startMs));
        return out;
    }

    /** Which turn is on screen, {@code sinceMs} after the rotation started. */
    static int current(int count, long sinceMs, int turnSeconds) {
        if (count <= 0) return 0;
        return (int) ((Math.max(0, sinceMs) / (turnSeconds * 1000L)) % count);
    }

    /** Milliseconds until the next turn, {@code sinceMs} after the rotation started. */
    static long delayToNextTurn(long sinceMs, int turnSeconds) {
        long turnMs = turnSeconds * 1000L;
        return turnMs - Math.floorMod(sinceMs, turnMs);
    }

    static boolean live(Turn t, long nowMs) {
        return nowMs >= t.startMs && nowMs < t.endMs;
    }

    static Duration until(Turn t, long nowMs) {
        return Duration.ofMillis(t.startMs - nowMs);
    }

    /**
     * When a game starts, under its top line: "TUE 27 OCT · 7:00 PM". The date is the clock's own
     * {@code date_format} with the day and month names shortened, so it reads in the same order in every
     * language; the time follows the clock's 12 or 24 hours, as the F1 session times do.
     */
    static String when(long startMs, String datePattern, boolean is24, Locale locale, ZoneId zone) {
        String time = is24 ? "HH:mm" : "h:mm a";
        String date = datePattern.replace("EEEE", "EEE").replace("MMMM", "MMM").replace("LLLL", "LLL")
                .replaceAll(" {2,}", " ").trim();
        DateTimeFormatter f;
        try {
            f = DateTimeFormatter.ofPattern(date + " '·' " + time, locale);
        } catch (IllegalArgumentException badPattern) {
            f = DateTimeFormatter.ofPattern("EEE d MMM '·' " + time, locale);
        }
        return f.withZone(zone).format(Instant.ofEpochMilli(startMs)).toUpperCase(locale);
    }
}
