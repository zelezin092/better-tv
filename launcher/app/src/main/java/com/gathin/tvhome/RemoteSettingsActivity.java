package com.gathin.tvhome;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Local change: what each button of the remote does. Pressing a button here goes to its row, and adds it when it is new. */
public final class RemoteSettingsActivity extends LauncherSettingsActivity {
    private final Map<String, Row> buttons = new LinkedHashMap<>();
    private RemoteView drawing;

    @Override int title() { return R.string.remote_label; }

    @Override
    void fill(Config config) {
        row(R.string.remote_switch, 0, R.string.remote_switch_help,
                () -> getString(RemoteService.running != null ? R.string.on : R.string.remote_switch_off),
                () -> open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)));
        for (String id : RemoteButtons.known(choices.getString(RemoteButtons.SEEN, ""))) add(id);
        row(R.string.remote_reset, 0, R.string.remote_reset_help, null, () -> {
            SharedPreferences.Editor e = choices.edit();
            for (String key : choices.getAll().keySet()) if (key.startsWith(RemoteButtons.MAP)) e.remove(key);
            e.apply();
            refresh();
        });
    }

    private Row add(String id) {
        int label = RemoteButtons.label(id);
        String name = label != 0 ? getString(label) : getString(R.string.button_other, RemoteButtons.number(id));
        int at = 1 + buttons.size();
        Row r = row(name, 0, RemoteButtons.keepsOnHold(id) ? R.string.button_hold_help
                : id.equals(RemoteButtons.NETFLIX) || id.equals(RemoteButtons.PRIME) ? R.string.button_app_help : R.string.button_help,
                () -> jobName(choices.getString(RemoteButtons.MAP + id, "")), () -> pick(id, name), at);
        buttons.put(id, r);
        return r;
    }

    private String jobName(String job) {
        if (job.startsWith(RemoteButtons.APP)) {
            String pkg = job.substring(RemoteButtons.APP.length());
            try {
                PackageManager pm = getPackageManager();
                return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
            } catch (PackageManager.NameNotFoundException e) {
                return pkg;
            }
        }
        return getString(RemoteButtons.LABELS[Math.max(0, Arrays.asList(RemoteButtons.ACTIONS).indexOf(job))]);
    }

    private void pick(String id, String name) {
        String now = choices.getString(RemoteButtons.MAP + id, "");
        // The apps come second, as they are what most people want on a button.
        String[] names = new String[RemoteButtons.ACTIONS.length + 1];
        for (int i = 0; i < names.length; i++) {
            names[i] = i == 1 ? getString(R.string.key_app) : getString(RemoteButtons.LABELS[i > 1 ? i - 1 : i]);
        }
        int at = Arrays.asList(RemoteButtons.ACTIONS).indexOf(now);
        sheet(name, names, now.startsWith(RemoteButtons.APP) ? 1 : at > 0 ? at + 1 : 0, i -> {
            if (i == 1) pickApp(id, name);
            else save(id, RemoteButtons.ACTIONS[i > 1 ? i - 1 : i]);
        });
    }

    private void pickApp(String id, String name) {
        PackageManager pm = getPackageManager();
        List<String[]> apps = new ArrayList<>();
        for (ResolveInfo r : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)) {
            String pkg = r.activityInfo.packageName;
            boolean seen = pkg.equals(getPackageName());
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[] {r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String now = choices.getString(RemoteButtons.MAP + id, "");
        String[] names = new String[apps.size()];
        int at = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = apps.get(i)[0];
            if (now.equals(RemoteButtons.APP + apps.get(i)[1])) at = i;
        }
        sheet(name, names, at, i -> save(id, RemoteButtons.APP + apps.get(i)[1]));
    }

    private void save(String id, String job) {
        SharedPreferences.Editor e = choices.edit();
        if (job.isEmpty()) e.remove(RemoteButtons.MAP + id);
        else e.putString(RemoteButtons.MAP + id, job);
        e.apply();
        refresh();
    }

    /** From RemoteService, or from this window for the buttons Android already hands to apps. */
    private void pressed(String id) {
        if (sheetOpen()) return;
        Row r = buttons.get(id);
        if (r == null) {
            String seen = choices.getString(RemoteButtons.SEEN, "");
            choices.edit().putString(RemoteButtons.SEEN, seen.isEmpty() ? id : seen + "," + id).apply();
            r = add(id);
            refresh();
        }
        Row to = r;
        to.post(to::requestFocus);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        String id = RemoteButtons.id(e.getKeyCode(), e.getScanCode());
        boolean typing = e.getKeyCode() == KeyEvent.KEYCODE_UNKNOWN && e.getScanCode() == 0;
        if (typing || RemoteButtons.fixed(e.getKeyCode()) || RemoteButtons.keepsOnHold(id)) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) pressed(id);
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        RemoteService.learner = this::pressed;
        refresh();
    }

    @Override
    protected void onPause() {
        super.onPause();
        RemoteService.learner = null;
    }

    // --- The drawing ------------------------------------------------------------------------------------------

    @Override
    View preview() {
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        drawing = new RemoteView(this);
        line.addView(drawing, new LinearLayout.LayoutParams(dp(62), ViewGroup.LayoutParams.MATCH_PARENT));
        TextView note = text(14, MUTED, R.font.outfit_regular);
        note.setText(R.string.remote_fixed);
        note.setLineSpacing(0, 1.15f);
        note.setPadding(dp(20), 0, 0, 0);
        line.addView(note);
        return line;
    }

    @Override
    void focused(View row) {
        String id = "";
        for (Map.Entry<String, Row> e : buttons.entrySet()) if (e.getValue() == row) id = e.getKey();
        drawing.show(id, RemoteButtons.load(choices));
    }

    @Override
    void refresh() {
        super.refresh();
        if (drawing != null) drawing.show(drawing.focus, RemoteButtons.load(choices));
    }

    /** The remote: grey for what never changes, orange for a changed button, a ring for the one in focus. */
    private static final class RemoteView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Map<String, String> jobs = Collections.emptyMap();
        String focus = "";

        RemoteView(Context c) { super(c); }

        void show(String focus, Map<String, String> jobs) {
            this.focus = focus;
            this.jobs = jobs;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight(), u = h / 100;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF161B26);
            c.drawRoundRect(0, 0, w, h, 9 * u, 9 * u, paint);
            float x = w / 2, l = w * .27f, r = w * .73f;
            fixed(c, l, 9 * u, 3.4f * u);
            button(c, r, 9 * u, 3.4f * u, RemoteButtons.ASSIST);
            paint.setColor(0x33F6F1EA);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5 * u);
            c.drawCircle(x, 32 * u, 12 * u, paint);
            paint.setStyle(Paint.Style.FILL);
            fixed(c, x, 32 * u, 5 * u);
            button(c, l, 54 * u, 3.8f * u, RemoteButtons.BACK);
            button(c, r, 54 * u, 3.8f * u, RemoteButtons.HOME);
            // The app buttons differ from remote to remote: they light up together.
            boolean other = !focus.isEmpty() && !focus.equals(RemoteButtons.HOME) && !focus.equals(RemoteButtons.BACK)
                    && !focus.equals(RemoteButtons.ASSIST), set = false;
            for (String id : jobs.keySet()) {
                set |= !id.equals(RemoteButtons.HOME) && !id.equals(RemoteButtons.BACK) && !id.equals(RemoteButtons.ASSIST);
            }
            for (float at : new float[] {l, r}) {
                paint.setColor(other ? PAPER : set ? LIGHT : 0x99F6F1EA);
                c.drawRoundRect(at - 5 * u, 64 * u, at + 5 * u, 69 * u, 2.5f * u, 2.5f * u, paint);
            }
            paint.setColor(0x33F6F1EA);
            c.drawRoundRect(x - 4 * u, 76 * u, x + 4 * u, 94 * u, 4 * u, 4 * u, paint);
        }

        private void fixed(Canvas c, float x, float y, float r) {
            paint.setColor(0x33F6F1EA);
            c.drawCircle(x, y, r, paint);
        }

        private void button(Canvas c, float x, float y, float r, String id) {
            boolean on = id.equals(focus);
            paint.setColor(jobs.containsKey(id) ? LIGHT : on ? PAPER : 0x99F6F1EA);
            c.drawCircle(x, y, r, paint);
            if (!on) return;
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(r * .3f);
            c.drawCircle(x, y, r * 1.6f, paint);
            paint.setStyle(Paint.Style.FILL);
        }
    }
}
