package com.gathin.tvhome;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Local change: the line under the clock. What takes a turn there, for how long and how it changes, with a live preview. */
public final class PanelSettingsActivity extends LauncherSettingsActivity {
    private static final String[] TOPICS = {"", "LOCAL", "NATION", "WORLD", "SPORTS", "BUSINESS", "TECHNOLOGY", "ENTERTAINMENT", "SCIENCE", "HEALTH"};

    private int turn;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable next = () -> {
        turn++;
        showTurn(true);
    };
    private final Map<View, String> kinds = new HashMap<>();
    private GameDay source;
    private Panel panel;
    private LinearLayout card, words;
    private TextView top, headline, detail;
    private View bar, time;
    private String focusedKind = "";
    /** Between onStart and onStop. A source may still answer after that, and must not set the turns going again. */
    private boolean onScreen;

    @Override int title() { return R.string.panel_label; }

    @Override void changed() { changedLive(); }

    @Override
    void fill(Config config) {
        source = GameDay.create(this, config.gameDay, main, () -> showTurn(false));
        toggle(R.string.panel_on, R.string.panel_on_help, () -> choices.getBoolean(Panel.ON, true) ? 1 : 0, () -> flip(Panel.ON, true));
        slider(R.string.panel_time, R.string.panel_time_help, Panel.TIMES.length, () -> {
            int now = new Panel(choices).seconds, at = 0;
            while (at < Panel.TIMES.length - 1 && Panel.TIMES[at] < now) at++;
            return at;
        }, i -> choices.edit().putInt(Panel.SECONDS, Panel.TIMES[i]).apply(), () -> {
            int s = new Panel(choices).seconds;
            return s < 60 ? s + " s" : s / 60 + " min";
        });
        int[] effects = {R.string.panel_effect_none, R.string.panel_effect_fade, R.string.panel_effect_slide};
        list(R.string.panel_effect, R.string.panel_effect_help, Panel.EFFECT, 2, effects);
        list(R.string.panel_size, R.string.panel_size_help, Panel.SIZE, 1,
                new int[] {R.string.panel_size_small, R.string.panel_size_normal, R.string.panel_size_large});
        row(R.string.panel_first, 0, R.string.panel_first_help, () -> getString(firstLabel()), this::pickFirst);
        for (Panel.Item i : Panel.Item.values()) {
            Row r;
            if (i == Panel.Item.HEADLINE) {
                r = slider(i.label, i.help, Panel.MOST_HEADLINES + 1, () -> new Panel(choices).headlines,
                        n -> choices.edit().putInt(Panel.HEADLINES, n).apply(), () -> String.valueOf(new Panel(choices).headlines));
                kinds.put(row(R.string.panel_topic, 0, R.string.panel_topic_help, () -> topicName(topicAt()), this::pickTopic), i.kind);
            } else if (i == Panel.Item.NOTE_LINE) {
                r = row(i.label, 0, i.help, () -> {
                    String n = new Panel(choices).note;
                    return n.isEmpty() ? getString(R.string.panel_note_empty) : n;
                }, this::writeNote);
            } else r = toggle(i.label, i.help, () -> Panel.shows(choices, i) ? 1 : 0, () -> flip(Panel.ITEM + i.kind, i.starts));
            kinds.put(r, i.kind);
        }
        row(R.string.panel_reset, 0, R.string.panel_reset_help, null, () -> sheet(R.string.panel_reset, getString(R.string.panel_reset_warning),
                new String[] {getString(android.R.string.cancel), getString(R.string.panel_reset_confirm)}, 0, i -> {
                    if (i == 0) return;
                    android.content.SharedPreferences.Editor e = choices.edit();
                    for (String key : choices.getAll().keySet()) if (key.startsWith("panel_")) e.remove(key);
                    e.apply();
                    changed();
                    refresh();
                }));
    }

    private void flip(String key, boolean starts) { choices.edit().putBoolean(key, !choices.getBoolean(key, starts)).apply(); }

    private void list(int label, int help, String key, int starts, int[] names) {
        row(label, 0, help, () -> getString(names[Math.max(0, Math.min(names.length - 1, choices.getInt(key, starts)))]), () -> {
            String[] n = new String[names.length];
            for (int i = 0; i < n.length; i++) n[i] = getString(names[i]);
            sheet(label, null, n, choices.getInt(key, starts), i -> {
                choices.edit().putInt(key, i).apply();
                changed();
                refresh();
                turn++;
                showTurn(true);
            });
        });
    }

    private int firstLabel() {
        String first = choices.getString(Panel.FIRST, "");
        for (Panel.Item i : Panel.Item.values()) if (i.kind.equals(first) && Panel.shows(choices, i)) return i.label;
        return R.string.panel_first_default;
    }

    private void pickFirst() {
        List<Panel.Item> on = new ArrayList<>();
        for (Panel.Item i : Panel.Item.values()) if (Panel.shows(choices, i)) on.add(i);
        String[] names = new String[on.size() + 1];
        names[0] = getString(R.string.panel_first_default);
        int now = 0;
        for (int i = 0; i < on.size(); i++) {
            names[i + 1] = getString(on.get(i).label);
            if (on.get(i).kind.equals(choices.getString(Panel.FIRST, ""))) now = i + 1;
        }
        sheet(R.string.panel_first, null, names, now, i -> {
            choices.edit().putString(Panel.FIRST, i == 0 ? "" : on.get(i - 1).kind).apply();
            changed();
            refresh();
        });
    }

    private int topicAt() {
        String now = choices.getString(Panel.TOPIC, "");
        for (int i = 0; i < TOPICS.length; i++) if (TOPICS[i].equals(now)) return i;
        return 0;
    }

    private String topicName(int at) { return getResources().getStringArray(R.array.panel_topics)[at]; }

    private void pickTopic() {
        sheet(R.string.panel_topic, null, getResources().getStringArray(R.array.panel_topics), topicAt(), i -> {
            choices.edit().putString(Panel.TOPIC, TOPICS[i]).apply();
            changed();
            refresh();
        });
    }

    private void writeNote() {
        EditText field = new EditText(this);
        field.setText(new Panel(choices).note);
        field.setSelection(field.length());
        field.setTextSize(18);
        field.setTextColor(PAPER);
        field.setHintTextColor(MUTED);
        field.setHint(R.string.panel_note_hint);
        field.setTypeface(getResources().getFont(R.font.outfit_regular));
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setImeOptions(EditorInfo.IME_ACTION_DONE | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(Panel.MOST_NOTE)});
        field.setPaddingRelative(dp(20), dp(12), dp(20), dp(12));
        GradientDrawable box = box(0x1FF6F1EA, 16);
        field.setBackground(box);
        field.setOnFocusChangeListener((v, on) -> box.setStroke(on ? dp(2) : 0, LIGHT));
        // OK on the remote brings the keyboard back after it was closed.
        field.setOnClickListener(v -> getSystemService(InputMethodManager.class).showSoftInput(field, 0));
        sheet(getString(R.string.panel_note), null, new String[] {getString(R.string.panel_note_save), getString(R.string.panel_note_clear)}, -1, i -> {
            choices.edit().putString(Panel.NOTE, i == 0 ? field.getText().toString().trim() : "").apply();
            changed();
            refresh();
        }, field);
        field.requestFocus();
    }

    // --- The preview ------------------------------------------------------------------------------------------

    @Override
    View preview() {
        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(box(0xFF161B26, 18));
        card.setPaddingRelative(dp(18), dp(16), dp(18), dp(14));
        words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        LinearLayout line = new LinearLayout(this);
        line.setGravity(Gravity.CENTER_VERTICAL);
        bar = new View(this);
        line.addView(bar, new LinearLayout.LayoutParams(dp(3), dp(11)));
        top = text(11, MUTED, R.font.outfit_medium);
        top.setLetterSpacing(.14f);
        top.setSingleLine();
        top.setAllCaps(true);
        top.setPaddingRelative(dp(9), 0, 0, 0);
        line.addView(top);
        words.addView(line);
        headline = text(20, PAPER, R.font.outfit_light);
        headline.setMaxLines(3);
        headline.setEllipsize(android.text.TextUtils.TruncateAt.END);
        headline.setPaddingRelative(0, dp(6), 0, 0);
        words.addView(headline);
        detail = text(12, MUTED, R.font.outfit_regular);
        detail.setSingleLine();
        detail.setEllipsize(android.text.TextUtils.TruncateAt.END);
        detail.setPaddingRelative(0, dp(6), 0, 0);
        words.addView(detail);
        card.addView(words, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        // How much of this turn's time is gone.
        time = new View(this);
        time.setBackground(box(LIGHT, 1));
        time.setPivotX(rtl() ? dp(254) : 0);
        card.addView(time, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(2)));
        return card;
    }

    @Override
    void focused(View row) {
        String kind = kinds.containsKey(row) ? kinds.get(row) : "";
        if (kind.equals(focusedKind)) return;
        focusedKind = kind;
        turn = 0;
        showTurn(true);
    }

    @Override
    void refresh() {
        super.refresh();
        panel = new Panel(choices);
        if (source != null) source.reload();
        showTurn(false);
    }

    /** The option in focus shows its own line; anywhere else they take turns as on Home. */
    private void showTurn(boolean move) {
        if (card == null || panel == null || !onScreen) return;
        main.removeCallbacks(next);
        time.animate().cancel();
        List<GameDay.Turn> all = source == null ? new ArrayList<>() : GameDay.merge(source.turns(), null, System.currentTimeMillis());
        all.removeIf(t -> !t.kind.isEmpty() && !panel.kinds.contains(t.kind));
        panel.addNote(all, getString(R.string.panel_note));
        all = Panel.arrange(all, panel.first);
        List<GameDay.Turn> own = new ArrayList<>();
        for (GameDay.Turn t : all) if (t.kind.equals(focusedKind)) own.add(t);
        boolean one = !focusedKind.isEmpty();
        List<GameDay.Turn> shown = one ? own : all;
        card.animate().alpha(panel.on ? 1 : .35f).setDuration(ms(200));
        if (shown.isEmpty()) {
            say("", getString(!panel.on ? R.string.panel_off : one && !panel.kinds.contains(focusedKind)
                    ? focusedKind.equals(Panel.NOTE_KIND) ? R.string.panel_note_off : R.string.panel_item_off
                    : one ? R.string.panel_item_waiting : R.string.panel_empty), "", 0x33F6F1EA, move);
            time.setScaleX(0);
            return;
        }
        GameDay.Turn t = shown.get(Math.floorMod(turn, shown.size()));
        say(t.topLine, t.headline, t.detail, t.colour, move);
        if (!panel.on) {
            time.setScaleX(0);
            return;
        }
        time.setScaleX(0);
        time.animate().scaleX(1).setInterpolator(new LinearInterpolator()).setDuration(panel.seconds * 1000L);
        if (shown.size() > 1) main.postDelayed(next, panel.seconds * 1000L);
    }

    private void say(String a, String b, String c, int colour, boolean move) {
        boolean same = b.contentEquals(headline.getText()) && a.contentEquals(top.getText());
        top.setText(a);
        headline.setText(b);
        headline.setTextSize((Panel.isLong(b) ? 16 : 21) * panel.size);
        detail.setText(c);
        detail.setVisibility(c.isEmpty() ? View.GONE : View.VISIBLE);
        bar.setBackgroundColor(colour);
        if (move && !same) enter(words, panel.effect, ms(1) > 0);
    }

    /** Also Home's own change from one line to the next. */
    static void enter(View words, int effect, boolean animations) {
        words.animate().cancel();
        words.setAlpha(1);
        words.setTranslationX(0);
        if (effect == 0 || !animations) return;
        words.setAlpha(0);
        if (effect == 2) words.setTranslationX(36 * words.getResources().getDisplayMetrics().density);
        words.animate().alpha(1).translationX(0).setDuration(420).setInterpolator(SETTLE);
    }

    @Override
    protected void onStart() {
        super.onStart();
        onScreen = true;
        if (source != null) source.start();
        showTurn(false);
    }

    @Override
    protected void onStop() {
        super.onStop();
        onScreen = false;
        main.removeCallbacks(next);
        if (time != null) time.animate().cancel();
        if (source != null) source.stop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (source != null) source.shutdown();
    }
}
