package br.tv.agente;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Lines for the place under the clock on Home. The launcher names the ones it wants in "itens"; the agenda also
 * needs the owner's yes in the agent. Only the launcher may ask.
 */
public final class AgendaProvider extends ContentProvider {
    private static final String LAUNCHER = "com.gathin.tvhome";
    static final Uri CHANGED = Uri.parse("content://br.tv.agente.agenda/turns");
    private static final long REFRESH_MS = 15 * 60_000L;

    @Override public boolean onCreate() { return true; }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        // The signature too: without the launcher installed, another app could take its name.
        if (!LAUNCHER.equals(getCallingPackage()) || getContext().getPackageManager().checkSignatures(getContext().getPackageName(), LAUNCHER)
                != android.content.pm.PackageManager.SIGNATURE_MATCH) throw new SecurityException("only for Home");
        MatrixCursor out = new MatrixCursor(new String[] {"top_line", "word", "start_ms", "end_ms", "colour", "calendar", "turn_seconds",
                "headline", "detail", "kind"});
        Context c = getContext();
        long id = android.os.Binder.clearCallingIdentity();
        try {
            L.load(c);
            String items = "," + (uri.getQueryParameter("itens") == null ? Agenda.TOOL : uri.getQueryParameter("itens")) + ",";
            City city = items.contains(",feriado,") || items.contains(",dolar,") || items.contains(",noticias,") ? City.of(c) : null;
            String country = City.country(city, android.content.res.Resources.getSystem().getConfiguration().getLocales().get(0));
            String[] update = Updates.line(c);
            if (update != null) add(out, L.t("Atualização"), 0xFF7CC4FF, update, "versao");
            if (items.contains(",feriado,")) for (String[] r : Painel.holidays(country, LocalDate.now())) add(out, L.t("Próximo feriado"), 0xFFBA8CFF, r, "feriado");
            if (items.contains(",dolar,")) for (String[] r : Painel.money(country)) add(out, L.t("Cotação"), 0xFF7BD88F, r, "dolar");
            if (items.contains(",noticias,")) {
                int most = 3;
                try {
                    most = Integer.parseInt(uri.getQueryParameter("manchetes"));
                } catch (NumberFormatException e) {
                    // Not said: three.
                }
                String topic = uri.getQueryParameter("assunto");
                String top = city == null || !Painel.LOCAL.equals(topic) ? L.t("Notícias") : L.t("Notícias") + " · " + city.name;
                for (String[] r : Painel.news(topic, most, city)) add(out, top, 0xFFFF6B6B, r, "noticias");
            }
            if (items.contains(",bilhetes,")) {
                java.util.List<String> notes = Notes.load(c);
                if (!notes.isEmpty()) {
                    // The newest in full, the others in the small line.
                    java.util.Collections.reverse(notes);
                    add(out, notes.size() == 1 ? L.t("Bilhete") : L.t("Bilhetes") + " · " + notes.size(), 0xFFFFD166,
                            new String[] {notes.get(0), String.join("  ·  ", notes.subList(1, notes.size()))}, "bilhetes");
                }
            }
            if (!items.contains(",agenda,") || !Agenda.on(c) || !c.getSharedPreferences("opcoes", Context.MODE_PRIVATE).getBoolean(Agenda.HOME, false)) return out;
            LocalDate today = LocalDate.now();
            LocalDateTime now = LocalDateTime.now();
            long ms = System.currentTimeMillis();
            int n = 0;
            for (Agenda.Event e : Agenda.read(c, today, today.plusDays(1))) {
                if (n == 2 || !e.allDay && !e.end.isAfter(now)) continue;
                // Never past midnight, when "amanhã" becomes today.
                long until = Math.min(ms + REFRESH_MS, today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli());
                if (!e.allDay) until = Math.min(until, e.end.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
                LocalDate d = e.first.isBefore(today) ? today : e.first;
                out.addRow(new Object[] {L.t("Agenda") + " · " + Agenda.day(d, today), "", ms - 500 + n++, Math.max(ms + 1000, until), 0xFFFF8A5C, "", 20,
                        e.title, e.allDay ? L.t("o dia todo") : Agenda.time(e.start), "agenda"});
            }
        } finally {
            android.os.Binder.restoreCallingIdentity(id);
        }
        return out;
    }

    private static void add(MatrixCursor out, String top, int colour, String[] row, String kind) {
        long ms = System.currentTimeMillis();
        out.addRow(new Object[] {top, "", ms - 400 + out.getCount(), ms + REFRESH_MS, colour, "", 20, row[0], row[1], kind});
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] args) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] args) { return 0; }
}
