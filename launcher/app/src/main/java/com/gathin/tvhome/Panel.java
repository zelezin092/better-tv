package com.gathin.tvhome;

import android.content.SharedPreferences;
import android.net.Uri;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Local change: what the owner chose for the line under the clock (weather, agenda and the rest), in PanelSettingsActivity. */
final class Panel {
    static final String ON = "panel_on", SECONDS = "panel_seconds", EFFECT = "panel_effect", SIZE = "panel_size", FIRST = "panel_first",
            HEADLINES = "panel_headlines", TOPIC = "panel_topic", NOTE = "panel_note", ITEM = "panel_item_";
    static final String NEWS = "noticias", NOTE_KIND = "recado";
    static final int[] TIMES = {5, 8, 10, 15, 20, 30, 45, 60, 120};
    static final float[] SIZES = {.85f, 1, 1.15f};
    static final int WEATHER = 0, AGENT = 1, HERE = 2;
    static final int MOST_HEADLINES = 5, MOST_NOTE = 100;

    /** One kind of line: the name its rows carry, who answers for it, and whether it starts on. */
    enum Item {
        NOW("agora", WEATHER, true, R.string.panel_now, R.string.panel_now_help),
        TOMORROW("amanha", WEATHER, true, R.string.panel_tomorrow, R.string.panel_tomorrow_help),
        DAYS("dias", WEATHER, false, R.string.panel_days, R.string.panel_days_help),
        RAIN("chuva", WEATHER, false, R.string.panel_rain, R.string.panel_rain_help),
        SUN("sol", WEATHER, false, R.string.panel_sun, R.string.panel_sun_help),
        AIR("ar", WEATHER, false, R.string.panel_air, R.string.panel_air_help),
        TIDE("mare", WEATHER, false, R.string.panel_tide, R.string.panel_tide_help),
        AGENDA("agenda", AGENT, true, R.string.panel_agenda, R.string.panel_agenda_help),
        /** On from the start: it shows nothing until the owner asks the agent to write one. */
        NOTES("bilhetes", AGENT, true, R.string.panel_notes, R.string.panel_notes_help),
        HOLIDAY("feriado", AGENT, false, R.string.panel_holiday, R.string.panel_holiday_help),
        MONEY("dolar", AGENT, false, R.string.panel_money, R.string.panel_money_help),
        HEADLINE(NEWS, AGENT, false, R.string.panel_news, R.string.panel_news_help),
        NOTE_LINE(NOTE_KIND, HERE, false, R.string.panel_note, R.string.panel_note_help);

        final String kind;
        final int source, label, help;
        final boolean starts;

        Item(String kind, int source, boolean starts, int label, int help) {
            this.kind = kind;
            this.source = source;
            this.starts = starts;
            this.label = label;
            this.help = help;
        }
    }

    final boolean on;
    final int seconds, effect, headlines;
    final float size;
    final String first, topic, note;
    final List<String> kinds = new ArrayList<>();

    Panel(SharedPreferences p) { this(p, false); }

    Panel(SharedPreferences p, boolean weatherOnly) {
        on = weatherOnly || p.getBoolean(ON, true);
        seconds = Math.max(TIMES[0], Math.min(TIMES[TIMES.length - 1], p.getInt(SECONDS, 20)));
        effect = p.getInt(EFFECT, 2);
        size = SIZES[Math.max(0, Math.min(SIZES.length - 1, p.getInt(SIZE, 1)))];
        first = p.getString(FIRST, "");
        topic = p.getString(TOPIC, "");
        note = p.getString(NOTE, "").trim();
        headlines = Math.max(0, Math.min(MOST_HEADLINES, p.getInt(HEADLINES, 0)));
        for (Item i : Item.values()) if (weatherOnly ? i == Item.NOW : shows(p, i)) kinds.add(i.kind);
    }

    static boolean shows(SharedPreferences p, Item i) {
        if (i == Item.HEADLINE) return p.getInt(HEADLINES, 0) > 0;
        if (i == Item.NOTE_LINE) return !p.getString(NOTE, "").trim().isEmpty();
        return p.getBoolean(ITEM + i.kind, i.starts);
    }

    /** The lines wanted from one source, or "" when there is nothing to ask it. */
    String wanted(int source) {
        StringBuilder out = new StringBuilder();
        for (Item i : Item.values()) {
            if (i.source == source && kinds.contains(i.kind)) out.append(out.length() > 0 ? "," : "").append(i.kind);
        }
        return out.toString();
    }

    Uri ask(Uri from, int source) {
        Uri.Builder u = from.buildUpon().appendQueryParameter("itens", wanted(source));
        if (source == AGENT) u.appendQueryParameter("manchetes", String.valueOf(headlines)).appendQueryParameter("assunto", topic);
        return u.build();
    }

    /** The chosen kind first, then the order of the settings; rows without a kind (another add-on, F1) keep the front. */
    static List<GameDay.Turn> arrange(List<GameDay.Turn> turns, String first) {
        List<GameDay.Turn> out = new ArrayList<>(turns);
        Collections.sort(out, Comparator.comparingInt(t -> rank(t.kind, first)));
        return out;
    }

    private static int rank(String kind, String first) {
        if (kind.isEmpty()) return -1;
        if (kind.equals(first)) return -2;
        for (Item i : Item.values()) if (i.kind.equals(kind)) return i.ordinal();
        return Item.values().length;
    }

    /** The owner's own note, which needs nobody's answer. */
    void addNote(List<GameDay.Turn> turns, String top) {
        if (note.isEmpty()) return;
        GameDay.Turn t = new GameDay.Turn(top, "", 0, Long.MAX_VALUE, 0xFFFFC27A);
        t.headline = note;
        t.kind = NOTE_KIND;
        turns.add(t);
    }

    /** What does not fit in one large line is written smaller, in two. */
    static boolean isLong(String headline) { return headline.length() > 32; }
}
