package br.tv.agente;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * The Google calendar of the account signed in on the TV, which Android already keeps on it. It is only read, and
 * only here: what is in it is never sent to Gemini or anywhere else.
 */
final class Agenda {
    static final String TOOL = "agenda", ON = "agenda", HOME = "agenda_inicio";
    private static final Locale BR = new Locale("pt", "BR");
    private static final int MOST = 6;
    /** The calendar counts days from the year 4713 BC; this is 1 January 1970. */
    private static final long EPOCH = 2_440_588;

    static final class Event {
        final String title;
        final LocalDateTime start, end;
        final LocalDate first, last;
        final boolean allDay;

        Event(String title, LocalDateTime start, LocalDateTime end, LocalDate first, LocalDate last, boolean allDay) {
            this.title = title == null || title.trim().isEmpty() ? L.t("Sem título") : title.trim();
            this.start = start;
            this.end = end;
            this.first = first;
            this.last = last;
            this.allDay = allDay;
        }
    }

    private Agenda() { }

    static boolean allowed(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }

    static boolean on(Context c) {
        return allowed(c) && c.getSharedPreferences("opcoes", Context.MODE_PRIVATE).getBoolean(ON, false);
    }

    /** The Google accounts whose calendars are here. */
    static String accounts(Context c) {
        TreeSet<String> names = new TreeSet<>();
        try (Cursor q = c.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI,
                new String[] {CalendarContract.Calendars.ACCOUNT_NAME}, CalendarContract.Calendars.ACCOUNT_TYPE + "='com.google'", null, null)) {
            while (q != null && q.moveToNext()) names.add(q.getString(0));
        }
        return String.join(", ", names);
    }

    static List<Event> read(Context c, LocalDate from, LocalDate to) {
        List<Event> out = new ArrayList<>();
        ZoneId zone = ZoneId.systemDefault();
        Uri days = CalendarContract.Instances.CONTENT_BY_DAY_URI.buildUpon().appendPath(String.valueOf(from.toEpochDay() + EPOCH))
                .appendPath(String.valueOf(to.toEpochDay() + EPOCH)).build();
        String[] columns = {CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
                CalendarContract.Instances.START_DAY, CalendarContract.Instances.END_DAY, CalendarContract.Instances.ALL_DAY,
                CalendarContract.Instances.STATUS, CalendarContract.Instances.SELF_ATTENDEE_STATUS};
        try (Cursor q = c.getContentResolver().query(days, columns, CalendarContract.Instances.VISIBLE + "=1", null,
                CalendarContract.Instances.START_DAY + "," + CalendarContract.Instances.ALL_DAY + " DESC," + CalendarContract.Instances.BEGIN)) {
            while (q != null && q.moveToNext()) {
                if (!q.isNull(6) && q.getInt(6) == CalendarContract.Instances.STATUS_CANCELED
                        || q.getInt(7) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue;
                out.add(new Event(q.getString(0), LocalDateTime.ofInstant(Instant.ofEpochMilli(q.getLong(1)), zone),
                        LocalDateTime.ofInstant(Instant.ofEpochMilli(q.getLong(2)), zone), LocalDate.ofEpochDay(q.getLong(3) - EPOCH),
                        LocalDate.ofEpochDay(q.getLong(4) - EPOCH), q.getInt(5) == 1));
            }
        }
        return out;
    }

    /** "hoje", "amanha" or "semana" when the person asks about their own agenda, else null. */
    static String asked(String question) {
        String q = " " + Shortcuts.plain(question) + " ", day = "(?: (?:de|do|da|para|pra|no|na))?(?: (?:hoje|amanha|dia|"
                + "(?:essa |esta |nessa |nesta |proxima )?semana|semana que vem|proximos dias))?";
        if (q.split(" ").length > 12 || q.matches(".* (?:marca|marque|marcar|cria|crie|criar|adiciona|adicione|coloca|coloque|"
                + "agende|agendar|apaga|apague|cancela|cancele|muda|mude|lembra|lembre|app|aplicativo) .*")) return null;
        boolean mine = q.matches(" (?:(?:qual|quais|como|o que|que|me|diz|diga|fala|fale|mostra|mostre|ver|veja|le|leia|tem|esta|ta|e|sao|os|a|o|na) )*"
                + "(?:minha agenda|meus? (?:proximos? )?(?:compromissos?|eventos?))(?: marcados?)?" + day + " ")
                || q.matches(" (?:a )?agenda" + day + " ")
                || q.matches(" (?:(?:o que|que|quais) )?(?:e que )?(?:eu )?tenho (?:(?:algo|algum|alguma|coisa|compromissos?|eventos?|reuniao|"
                + "reunioes|marcad[oa]s?|na agenda|(?:para|pra) fazer) )*(?:(?:para|pra) )?(?:hoje|amanha|(?:essa|esta|nessa|nesta|na) semana|(?:na )?(?:proxima semana|semana que vem)|na agenda) ");
        if (!mine) return null;
        if (q.contains(" proxima semana ") || q.contains(" semana que vem ")) return NEXT;
        return q.contains(" amanha ") ? "amanha" : q.contains(" semana ") || q.contains(" proxim") ? "semana" : "hoje";
    }

    /** Monday to Sunday of the week after this one. */
    static final String NEXT = "proxima";

    static LocalDate nextMonday(LocalDate today) { return today.with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)); }

    static String answer(Context c, String when) {
        if (!on(c)) return L.t("A agenda está desligada. Ligue em Configurações, na opção Agenda do Google.");
        LocalDate today = LocalDate.now(), from = when.equals("amanha") ? today.plusDays(1) : when.equals(NEXT) ? nextMonday(today) : today;
        LocalDate to = when.equals("semana") || when.equals(NEXT) ? from.plusDays(6) : from;
        return say(when, read(c, from, to), today);
    }

    static String say(String when, List<Event> events, LocalDate today) {
        String place = L.t(when.equals("amanha") ? "Amanhã" : when.equals("semana") ? "Nos próximos 7 dias" : when.equals(NEXT) ? "Na próxima semana" : "Hoje");
        LocalDate start = when.equals(NEXT) ? nextMonday(today) : today;
        if (events.isEmpty()) return L.pt() ? place + " não há nada na sua agenda." : place + ": " + L.t("nada na sua agenda") + ".";
        StringBuilder out = new StringBuilder(!L.pt() ? place + ": " : place + " você tem " + (events.size() == 1 ? "1 compromisso: " : events.size() + " compromissos: "));
        int shown = Math.min(MOST, events.size());
        for (int i = 0; i < shown; i++) {
            Event e = events.get(i);
            if (i > 0) out.append("; ");
            if (when.equals("semana") || when.equals(NEXT)) out.append(day(e.first.isBefore(start) ? start : e.first, today)).append(", ");
            out.append(e.title).append(e.allDay ? ", " + L.t("o dia todo") : ", " + time(e.start));
        }
        if (events.size() > shown) out.append(L.t("; e mais %1$d", events.size() - shown));
        return out.append('.').toString();
    }

    static String day(LocalDate d, LocalDate today) {
        return d.equals(today) ? L.t("hoje") : d.equals(today.plusDays(1)) ? L.t("amanhã") : d.format(DateTimeFormatter.ofPattern("EEEE", L.locale()));
    }

    static String time(LocalDateTime t) {
        if (!L.pt()) return L.time(t);
        return (t.getHour() == 1 ? "à " : "às ") + t.getHour() + "h" + (t.getMinute() == 0 ? "" : String.format(BR, "%02d", t.getMinute()));
    }
}
