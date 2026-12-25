package com.gathin.tvhome;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Remote-friendly settings owned by the launcher; system settings stay one row away. Local change: drawn like the
 * agent's settings. The left side explains the option in focus and shows a small Home with the choices made.
 */
public class LauncherSettingsActivity extends Activity {
    static final String EXTRA_REORDER = "com.gathin.tvhome.extra.REORDER_FROM_SETTINGS";
    static final int INK = 0xFF0B0E14, PAPER = 0xFFF6F1EA, MUTED = 0xA6F6F1EA, LIGHT = 0xFFFFC27A;
    private static final int FILL = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int ROW_DP = 54;
    static final Interpolator SETTLE = new PathInterpolator(.16f, 1, .3f, 1);
    private static final int[] DOCK_OPACITIES = {30, 50, 70, 100};
    private static final String[] CLOCK_FORMATS = {"system", "12", "24"};

    private final List<Row> all = new ArrayList<>();
    SharedPreferences choices;
    private FrameLayout root;
    private LinearLayout rows;
    private View glide, sheet, beforeSheet;
    private TextView help;
    private MiniHome mini;
    private int columns, rowsBelowDock, dockOpacity;
    private String clockFormat;
    private boolean animations, advancedEffects;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        overridePendingTransition(R.anim.entra, R.anim.fica);
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        Config config = load();
        build();
        fill(config);
        refresh();
        all.get(state == null ? 0 : Math.max(0, Math.min(all.size() - 1, state.getInt("at")))).requestFocus();
        for (int i = 0; i < all.size(); i++) {
            View v = all.get(i);
            v.setAlpha(0);
            v.setTranslationX(away(36));
            v.animate().alpha(1).translationX(0).setStartDelay(ms(60 + i * 35)).setDuration(ms(420)).setInterpolator(SETTLE);
        }
    }

    /** Another language makes the screen again: on the option it was on. */
    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("at", all.indexOf(getCurrentFocus()));
    }

    int title() { return R.string.launcher_settings; }

    private String language() {
        String tag = choices.getString(Config.LANGUAGE_KEY, "");
        return tag.isEmpty() ? getString(R.string.language_tv) : LauncherLocale.name(tag);
    }

    private void showLanguages() {
        String[] tags = LauncherLocale.OFFERED, names = new String[tags.length];
        for (int i = 0; i < tags.length; i++) names[i] = tags[i].isEmpty() ? getString(R.string.language_tv) : LauncherLocale.name(tags[i]);
        int now = Arrays.asList(tags).indexOf(choices.getString(Config.LANGUAGE_KEY, ""));
        sheet(R.string.language_label, null, names, Math.max(0, now), i -> {
            if (tags[i].equals(choices.getString(Config.LANGUAGE_KEY, ""))) return;
            choices.edit().putString(Config.LANGUAGE_KEY, tags[i]).commit();
            changed();
            recreate();
        });
    }

    /** The options, top to bottom. */
    void fill(Config config) {
        if (config.launcherSettingsButton) row(R.string.reorder, 0, R.string.reorder_hint, null, () -> {
            setResult(RESULT_OK, new Intent().putExtra(EXTRA_REORDER, true));
            finish();
        });
        // "Language" too, for whoever chose one they cannot read.
        String word = getString(R.string.language_label);
        row(word.equals("Language") ? word : word + " · Language", 0, R.string.language_help, this::language, this::showLanguages, all.size());
        slider(R.string.columns_label, R.string.columns_help, 4, () -> columns - 4, i -> {
            columns = i + 4;
            choices.edit().putInt("columns", columns).apply();
        }, () -> String.valueOf(columns));
        slider(R.string.rows_below_dock_label, R.string.rows_below_dock_help, 4, () -> rowsBelowDock, i -> {
            rowsBelowDock = i;
            choices.edit().putInt(Config.ROWS_BELOW_DOCK_KEY, i).apply();
        }, () -> String.valueOf(rowsBelowDock));
        slider(R.string.dock_opacity_label, R.string.dock_opacity_help, DOCK_OPACITIES.length, () -> {
            int at = Arrays.binarySearch(DOCK_OPACITIES, dockOpacity);
            return at < 0 ? Math.min(DOCK_OPACITIES.length - 1, -at - 1) : at;
        }, i -> {
            dockOpacity = DOCK_OPACITIES[i];
            choices.edit().putInt(Config.DOCK_OPACITY_KEY, dockOpacity).apply();
        }, () -> dockOpacity + "%");
        row(R.string.wallpaper_label, 0, Photos.any(this) ? R.string.wallpaper_photos_help : R.string.wallpaper_help, this::wallpaperLabel, this::showWallpaperPicker);
        if (!config.gameDay.isEmpty()) {
            row(R.string.panel_label, 0, R.string.panel_label_help,
                    () -> getString(choices.getBoolean(Panel.ON, true) ? R.string.panel_customize : R.string.off),
                    () -> open(new Intent(this, PanelSettingsActivity.class)));
        }
        row(R.string.saver_label, 0, R.string.saver_label_help, () -> {
            Saver s = new Saver(choices, Saver.themes(config));
            return s.surprise ? getString(R.string.saver_surprise) : s.scene.name(this);
        }, () -> open(new Intent(this, SaverSettingsActivity.class)));
        row(R.string.remote_label, 0, R.string.remote_label_help,
                () -> getString(RemoteService.running != null ? R.string.on : R.string.off),
                () -> open(new Intent(this, RemoteSettingsActivity.class)));
        row(R.string.timers_label, 0, R.string.timers_help, () -> getString(choices.getBoolean(Timers.ON, true) ? R.string.on : R.string.off), () -> {
            // Nothing of Home depends on it: no rebuild.
            choices.edit().putBoolean(Timers.ON, !choices.getBoolean(Timers.ON, true)).apply();
            refresh();
        });
        row(R.string.snake_label, 0, R.string.snake_help, null, () -> open(new Intent(this, SnakeActivity.class)));
        row(R.string.dream_name, 0, R.string.clock_help, () -> clockLabel(clockFormat), () -> {
            String[] names = new String[CLOCK_FORMATS.length];
            for (int i = 0; i < names.length; i++) names[i] = clockLabel(CLOCK_FORMATS[i]);
            sheet(R.string.dream_name, null, names, Math.max(0, Arrays.asList(CLOCK_FORMATS).indexOf(clockFormat)), i -> {
                clockFormat = CLOCK_FORMATS[i];
                choices.edit().putString(Config.CLOCK_FORMAT_KEY, clockFormat).apply();
                changed();
                refresh();
            });
        });
        toggle(R.string.animations_label, R.string.animations_help, () -> animations ? 1 : 0, () -> {
            animations = !animations;
            if (!animations) advancedEffects = false;
            saveMotion();
        });
        toggle(R.string.advanced_effects, R.string.advanced_effects_warning, () -> advancedEffects ? 1 : 0, () -> {
            advancedEffects = !advancedEffects;
            if (advancedEffects) animations = true;
            saveMotion();
        });
        if (config.openOnStartChoice) {
            row(R.string.open_on_start_label, 0, R.string.open_on_start_help, this::openOnStartLabel, this::showOpenOnStartPicker);
        }
        row(R.string.follow_theme_label, 0, R.string.follow_theme_hint,
                () -> hasOnTvChoices() ? "" : getString(R.string.in_use), () -> {
            if (!hasOnTvChoices()) return;
            sheet(R.string.follow_theme_label, getString(R.string.follow_theme_warning),
                    new String[] {getString(android.R.string.cancel), getString(R.string.follow_theme_confirm)}, 0, i -> {
                        if (i == 1) followTheme();
                    });
        });
        row(R.string.tv_settings, 0, R.string.tv_settings_help, null,
                () -> open(SystemSettings.intent(this, Settings.ACTION_SETTINGS)));
        row(R.string.home_settings, 0, R.string.home_settings_help, null,
                () -> open(new Intent(this, HomeSettingsActivity.class)));
    }

    private Config load() {
        Config c = Config.load(this);
        columns = c.columns;
        rowsBelowDock = c.rowsBelowDock;
        dockOpacity = c.dockOpacity;
        clockFormat = c.clockFormat;
        animations = c.animations;
        advancedEffects = c.animations && c.advancedEffects;
        return c;
    }

    // --- The screen -------------------------------------------------------------------------------------------

    private void build() {
        root = new FrameLayout(this);
        root.setBackgroundColor(INK);
        root.setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPaddingRelative(dp(56), dp(56), 0, 0);
        TextView title = text(34, PAPER, R.font.outfit_light);
        title.setText(title());
        fit(title, dp(300));
        side.addView(title);
        help = text(16, MUTED, R.font.outfit_regular);
        help.setLineSpacing(0, 1.15f);
        help.setPaddingRelative(0, dp(12), 0, 0);
        side.addView(help);
        root.addView(side, new FrameLayout.LayoutParams(dp(356), FILL));
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(dp(290), dp(158), Gravity.BOTTOM | Gravity.START);
        low.setMarginStart(dp(56));
        low.bottomMargin = dp(40);
        root.addView(preview(), low);

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setClipToPadding(false);
        // Fades the ends and keeps the option in focus away from the edge.
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(dp(44));
        FrameLayout stage = new FrameLayout(this);
        stage.setPaddingRelative(0, dp(48), 0, dp(48));
        glide = new View(this);
        glide.setBackground(box(PAPER, 18));
        glide.setAlpha(0);
        stage.addView(glide, new FrameLayout.LayoutParams(FILL, dp(ROW_DP)));
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        stage.addView(rows);
        scroll.addView(stage);
        FrameLayout.LayoutParams right = new FrameLayout.LayoutParams(FILL, FILL);
        right.setMarginStart(dp(410));
        right.setMarginEnd(dp(56));
        root.addView(scroll, right);
        setContentView(root);
    }

    /** The picture under the explanation. */
    View preview() {
        mini = new MiniHome(this);
        return mini;
    }

    void focused(View row) { }

    @Override
    protected void onRestart() {
        super.onRestart();
        refresh();
    }

    interface Words { String get(); }

    /** One option: its name and, on the right, what it is set to. */
    final class Row extends LinearLayout {
        final TextView value;
        final Track track;
        Words words;
        IntSupplier place;
        int places = 2;
        private final TextView name;
        /** The widest value of a slider so far, so that its bar stays where it is while it is moved. */
        private int widest;

        /** kind: 0 a value or nothing, 1 a switch, 2 a slider. */
        Row(CharSequence label, int kind, int about) {
            super(LauncherSettingsActivity.this);
            setGravity(Gravity.CENTER_VERTICAL);
            setPaddingRelative(dp(24), 0, dp(24), 0);
            setFocusable(true);
            setClickable(true);
            setDefaultFocusHighlight(this);
            name = text(18, PAPER, R.font.outfit_regular);
            name.setText(label);
            name.setSingleLine();
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            addView(name, new LayoutParams(0, WRAP, 1));
            value = text(16, MUTED, R.font.outfit_regular);
            value.setGravity(Gravity.END);
            value.setSingleLine();
            value.setEllipsize(android.text.TextUtils.TruncateAt.END);
            track = kind == 0 ? null : new Track(getContext(), kind == 2);
            if (kind == 2) {
                addView(track, new LayoutParams(dp(130), dp(28)));
                addView(value, new LayoutParams(dp(58), WRAP));
            } else if (kind == 1) addView(track, new LayoutParams(dp(48), dp(28)));
            else addView(value);
            setOnFocusChangeListener((v, on) -> {
                name.setTextColor(on ? INK : PAPER);
                value.setTextColor(on ? 0xCC0B0E14 : MUTED);
                if (track != null) track.focused(on);
                if (!on) return;
                glideTo(this);
                explain(getString(about));
                focused(this);
            });
        }

        /** Room from the start for a value that a slider will only have later. */
        Row room(int longest) {
            widest = Math.max(widest, wide(value, getString(longest)));
            return this;
        }

        private int wide(TextView t, CharSequence words) { return (int) Math.ceil(android.text.Layout.getDesiredWidth(words, t.getPaint())) + 2; }

        @Override
        protected void onMeasure(int w, int h) {
            if (value.getParent() == this) {
                boolean slider = track != null;
                int inner = MeasureSpec.getSize(w) - getPaddingStart() - getPaddingEnd(), named = wide(name, name.getText()) + (slider ? 0 : dp(12));
                int wanted = wide(value, value.getText());
                if (slider) wanted = widest = Math.max(dp(58), Math.max(widest, wanted));
                int given = RowFit.value(inner, named, wanted, slider ? dp(70) : 0, slider ? dp(110) : dp(230));
                value.getLayoutParams().width = given;
                if (slider) track.getLayoutParams().width = RowFit.bar(inner, named, given, dp(70), dp(130));
            }
            super.onMeasure(w, h);
        }

        /** A screen reader says "on" or "off" by itself: the switch is only a drawing. */
        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            if (track == null || track.slider || place == null) return;
            info.setClassName(android.widget.Switch.class.getName());
            info.setCheckable(true);
            info.setChecked(place.getAsInt() > 0);
        }

        void show(boolean animate) {
            if (words != null) {
                String now = words.get();
                if (!now.contentEquals(value.getText())) {
                    value.setText(now);
                    requestLayout();   // its width is set in onMeasure, so new words alone would not ask for it
                }
            }
            if (track != null) track.to(place.getAsInt() / (float) (places - 1), animate && ms(1) > 0);
        }
    }

    private static void setDefaultFocusHighlight(View v) {
        v.setDefaultFocusHighlightEnabled(false);
    }

    Row row(int label, int kind, int about, Words words, Runnable click) {
        return row(getString(label), kind, about, words, click, all.size());
    }

    Row row(CharSequence label, int kind, int about, Words words, Runnable click, int at) {
        Row r = new Row(label, kind, about);
        r.words = words;
        r.setOnClickListener(v -> click.run());
        rows.addView(r, at, new LinearLayout.LayoutParams(FILL, dp(ROW_DP)));
        all.add(at, r);
        return r;
    }

    Row toggle(int label, int about, IntSupplier place, Runnable flip) {
        Row r = row(label, 1, about, null, () -> {
            flip.run();
            changed();
            refresh();
        });
        r.place = place;
        return r;
    }

    /** Left and Right move along the places; OK goes to the next one and starts over after the last. */
    Row slider(int label, int about, int places, IntSupplier place, IntConsumer set, Words words) {
        IntConsumer go = i -> {
            if (i < 0 || i >= places || i == place.getAsInt()) return;
            set.accept(i);
            changed();
            refresh();
        };
        Row r = row(label, 2, about, words, () -> go.accept((place.getAsInt() + 1) % places));
        r.place = place;
        r.places = places;
        r.setOnKeyListener((v, key, e) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            if (e.getAction() == KeyEvent.ACTION_DOWN) go.accept(place.getAsInt() + step(key));
            return true;
        });
        return r;
    }

    /** The highlight is one shape that travels between the options. */
    private void glideTo(View row) {
        Runnable go = () -> {
            float y = row.getTop();
            if (glide.getAlpha() == 0) {
                glide.setTranslationY(y);
                glide.animate().alpha(1).setDuration(ms(260));
            } else glide.animate().alpha(1).translationY(y).setDuration(ms(300)).setInterpolator(SETTLE);
        };
        if (row.isLaidOut()) go.run();
        else row.post(go);
    }

    private void explain(String next) {
        if (next.contentEquals(help.getText())) return;
        help.animate().cancel();
        Runnable enter = () -> {
            help.setText(next);
            help.setAlpha(0);
            help.setTranslationY(dp(14));
            help.animate().alpha(1).translationY(0).setDuration(ms(380)).setInterpolator(SETTLE).withEndAction(null);
        };
        if (help.length() == 0) enter.run();
        else help.animate().alpha(0).translationY(-dp(8)).setDuration(ms(110)).withEndAction(enter);
    }

    /** A list of choices that slides in from the right, over the options. */
    void sheet(int title, String about, String[] names, int now, IntConsumer pick) { sheet(getString(title), about, names, now, pick, null); }

    void sheet(CharSequence title, String[] names, int now, IntConsumer pick) { sheet(title, null, names, now, pick, null); }

    boolean sheetOpen() { return sheet != null; }

    /** field: something to fill in above the choices, or null. */
    void sheet(CharSequence title, String about, String[] names, int now, IntConsumer pick, View field) {
        if (sheet != null) return;
        beforeSheet = getCurrentFocus();
        FrameLayout cover = new FrameLayout(this);
        cover.setBackgroundColor(0xB3000000);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF161B26);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setFillViewport(true);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setClipToPadding(false);
        panel.setPaddingRelative(dp(36), dp(40), dp(36), dp(40));
        TextView head = text(27, PAPER, R.font.outfit_light);
        head.setText(title);
        head.setPaddingRelative(dp(20), 0, 0, dp(12));
        panel.addView(head);
        if (about != null) {
            TextView t = text(16, MUTED, R.font.outfit_regular);
            t.setText(about);
            t.setPaddingRelative(dp(20), 0, 0, dp(18));
            panel.addView(t);
        }
        if (field != null) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(FILL, WRAP);
            lp.bottomMargin = dp(14);
            panel.addView(field, lp);
        }
        View first = null;
        for (int i = 0; i < names.length; i++) {
            int which = i, plain = i == now && about == null ? LIGHT : PAPER;
            TextView item = text(18, plain, R.font.outfit_regular);
            item.setText(names[i]);
            item.setSelected(plain == LIGHT);   // said by a screen reader; the colour is all there is to see
            item.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);   // "English" in an Arabic list too
            item.setSingleLine();
            item.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            item.setPaddingRelative(dp(20), 0, dp(20), 0);
            item.setFocusable(true);
            item.setClickable(true);
            setDefaultFocusHighlight(item);
            item.setOnFocusChangeListener((v, on) -> {
                v.setBackground(on ? box(PAPER, 16) : null);
                item.setTextColor(on ? INK : plain);
                v.animate().scaleX(on ? 1.03f : 1).scaleY(on ? 1.03f : 1).setDuration(ms(260)).setInterpolator(SETTLE);
            });
            item.setOnClickListener(v -> {
                closeSheet();
                pick.accept(which);
            });
            panel.addView(item, new LinearLayout.LayoutParams(FILL, dp(50)));
            if (i == Math.max(0, now)) first = item;
        }
        scroll.addView(panel);
        cover.addView(scroll, new FrameLayout.LayoutParams(dp(400), FILL, Gravity.END));
        rows.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        root.addView(cover, new FrameLayout.LayoutParams(FILL, FILL));
        sheet = cover;
        if (first != null) first.requestFocus();
        cover.setAlpha(0);
        cover.animate().alpha(1).setDuration(ms(200));
        scroll.setTranslationX(away(140));
        scroll.animate().translationX(0).setDuration(ms(420)).setInterpolator(SETTLE);
    }

    private void closeSheet() {
        View old = sheet;
        if (old == null) return;
        sheet = null;
        rows.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        if (beforeSheet != null) beforeSheet.requestFocus();
        old.animate().alpha(0).setDuration(ms(170)).withEndAction(() -> root.removeView(old));
    }

    @Override
    public void onBackPressed() {
        if (sheet != null) closeSheet();
        else super.onBackPressed();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.fica, R.anim.sai);
    }

    /** No movement here either when the owner turned animations off. */
    int ms(int wanted) { return animations ? wanted : 0; }

    /** Where things come in from: the end of the line, which in Arabic is the left. */
    private int away(float v) { return rtl() ? -dp(v) : dp(v); }

    boolean rtl() { return root.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL; }

    /** One more or one less for Left and Right, as the slider is drawn. */
    int step(int key) { return (key == KeyEvent.KEYCODE_DPAD_RIGHT) != rtl() ? 1 : -1; }

    int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    GradientDrawable box(int colour, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(colour);
        d.setCornerRadius(dp(radius));
        return d;
    }

    TextView text(float size, int colour, int font) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setTextColor(colour);
        t.setTypeface(getResources().getFont(font));
        t.setGravity(Gravity.START);
        return t;
    }

    /** Smaller letters when a single word is wider than its place: German ones are long. */
    static void fit(TextView t, int width) {
        float widest = 0;
        for (String word : t.getText().toString().split(" ")) widest = Math.max(widest, t.getPaint().measureText(word));
        if (widest > width) t.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, t.getTextSize() * width / widest * .99f);
    }

    /** A switch, or a bar with a knob, whose knob slides to its new place. */
    private static final class Track extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean slider;
        private float at;
        private boolean focused;
        private ValueAnimator move;

        Track(Context c, boolean slider) {
            super(c);
            this.slider = slider;
        }

        void focused(boolean on) {
            focused = on;
            invalidate();
        }

        void to(float place, boolean animate) {
            if (move != null) move.cancel();
            if (!animate) {
                at = place;
                invalidate();
                return;
            }
            move = ValueAnimator.ofFloat(at, place).setDuration(260);
            move.setInterpolator(SETTLE);
            move.addUpdateListener(a -> {
                at = (float) a.getAnimatedValue();
                invalidate();
            });
            move.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) c.scale(-1, 1, getWidth() / 2f, 0);
            float h = getHeight(), w = getWidth(), r = h * (slider ? .32f : .34f), pad = h / 2;
            float x = pad + (w - 2 * pad) * at, half = slider ? h * .07f : h / 2;
            int on = focused ? 0xFFC2571F : LIGHT, off = focused ? 0x330B0E14 : 0x33F6F1EA;
            paint.setColor(off);
            c.drawRoundRect(slider ? pad : 0, h / 2 - half, slider ? w - pad : w, h / 2 + half, half, half, paint);
            paint.setColor(on);
            if (slider) c.drawRoundRect(pad, h / 2 - half, x, h / 2 + half, half, half, paint);
            else {
                paint.setAlpha(Math.round(255 * Math.max(0, Math.min(1, at))));
                c.drawRoundRect(0, 0, w, h, half, half, paint);
                paint.setColor(focused || at < .5f ? PAPER : INK);
            }
            c.drawCircle(x, h / 2, r, paint);
        }
    }

    /** A small drawing of Home: the clock, the dock and the rows under it, moving to each new choice. */
    private static final class MiniHome extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float columns = 7, rows = 1, dock = 1;
        private ValueAnimator move;

        MiniHome(Context c) { super(c); }

        void to(int columns, int rows, int opacity, boolean animate) {
            float c0 = this.columns, r0 = this.rows, d0 = dock, d1 = opacity / 100f;
            if (c0 == columns && r0 == rows && d0 == d1) return;
            if (move != null) move.cancel();
            move = ValueAnimator.ofFloat(0, 1).setDuration(animate ? 420 : 0);
            move.setInterpolator(SETTLE);
            move.addUpdateListener(a -> {
                float t = (float) a.getAnimatedValue();
                this.columns = c0 + (columns - c0) * t;
                this.rows = r0 + (rows - r0) * t;
                dock = d0 + (d1 - d0) * t;
                invalidate();
            });
            move.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) c.scale(-1, 1, getWidth() / 2f, 0);
            float w = getWidth(), h = getHeight(), u = w / 100, r = 2.4f * u;
            paint.setColor(0xFF161B26);
            c.drawRoundRect(0, 0, w, h, 4 * u, 4 * u, paint);
            c.save();
            c.clipRect(0, 0, w, h - 2 * u);
            paint.setColor(0xB3F6F1EA);
            c.drawRoundRect(7 * u, 6 * u, 21 * u, 10 * u, u, u, paint);
            paint.setColor(0x40F6F1EA);
            c.drawRoundRect(7 * u, 13 * u, 32 * u, 15 * u, u, u, paint);
            // The tiles are as wide as the columns leave them, and the dock rises to make room for its rows.
            float left = 8 * u, gap = 1.6f * u, tile = (w - 2 * left - gap * (columns - 1)) / columns, high = tile * .56f;
            float step = high + 2.4f * u, top = h - 5 * u - high - rows * step;
            top = Math.max(18 * u, top);
            paint.setColor(LIGHT);
            paint.setAlpha(Math.round(70 * dock));
            c.drawRoundRect(5 * u, top - 2 * u, w - 5 * u, top + high + 2 * u, r + u, r + u, paint);
            for (int y = 0; y < (int) Math.ceil(rows - .01f) + 1; y++) {
                float seen = y == 0 ? 1 : Math.max(0, Math.min(1, rows - y + 1));
                float t = top + y * step + (y > 0 ? 1.4f * u : 0);
                for (int x = 0; x < Math.ceil(columns - .01f); x++) {
                    float l = left + x * (tile + gap);
                    paint.setColor(y == 0 && x == 0 ? LIGHT : PAPER);
                    paint.setAlpha(Math.round(seen * (y == 0 ? x == 0 ? 255 : 170 : 90)));
                    c.drawRoundRect(l, t, Math.min(l + tile, w - left), t + high, r * .6f, r * .6f, paint);
                }
            }
            c.restore();
        }
    }

    // --- The choices ------------------------------------------------------------------------------------------

    private void saveMotion() {
        choices.edit().putBoolean("animations", animations).putBoolean("advanced_effects", advancedEffects).apply();
    }

    private void followTheme() {
        choices.edit().remove("columns").remove(Config.ROWS_BELOW_DOCK_KEY).remove("animations")
                .remove("advanced_effects").remove(Config.WALLPAPER_CHOICE_KEY)
                .remove(Config.DOCK_OPACITY_KEY).remove(Config.CLOCK_FORMAT_KEY).remove(OpenOnStart.KEY).commit();
        load();
        changed();
        refresh();
    }

    private String clockLabel(String format) {
        return getString("12".equals(format) ? R.string.clock_format_12 : "24".equals(format) ? R.string.clock_format_24
                : R.string.clock_format_system);
    }

    private String wallpaperLabel() {
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        return current == null ? getString(R.string.wallpaper_theme_default)
                : "none".equals(current) ? getString(R.string.wallpaper_none)
                : Photos.CHOICE.equals(current) ? getString(Photos.any(this) ? R.string.my_photos : R.string.wallpaper_theme_default) : shownName(current);
    }

    /** "04-aurora.jpg" reads "Aurora". */
    static String pictureName(String file) {
        int dot = file.lastIndexOf('.'), from = 0;
        String s = (dot > 0 ? file.substring(0, dot) : file).replace('-', ' ').replace('_', ' ').trim();
        while (from < s.length() && (Character.isDigit(s.charAt(from)) || s.charAt(from) == ' ')) from++;
        if (from < s.length()) s = s.substring(from);
        return s.isEmpty() ? file : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** The theme's own pictures have English file names; wallpaper_names has them in this order. */
    private static final String[] PICTURES = {"Dusk peaks", "Golden coast", "Moon lake", "Aurora", "Dunes", "Above the clouds", "Mirror lake", "Tea hills",
            "Alpenglow", "City lights", "Balloon sunrise", "Monsoon", "Lighthouse coast", "Autumn valley"};

    private String shownName(String file) {
        String name = pictureName(file);
        int at = Arrays.asList(PICTURES).indexOf(name);
        String[] names = getString(R.string.wallpaper_names).split("\\|");
        return at < 0 || names.length != PICTURES.length ? name : names[at];
    }

    private void showWallpaperPicker() {
        File dir = Config.dir(this);
        List<File> images = new ArrayList<>(WallpaperRotation.images(dir == null ? null : new File(dir, "wallpapers")));
        // A theme with a single wallpaper.jpg offers that picture too (Config maps the choice back to it).
        File single = dir == null ? null : new File(dir, Config.WALLPAPER_NAME);
        if (single != null && single.isFile()) images.add(0, single);
        String current = choices.getString(Config.WALLPAPER_CHOICE_KEY, null);
        // What is saved for each, null for the theme's: that, the person's own pictures when there are any, each picture, and none.
        List<String> saved = new ArrayList<>(), names = new ArrayList<>();
        saved.add(null);
        names.add(getString(R.string.wallpaper_theme_default));
        if (Photos.any(this)) {
            saved.add(Photos.CHOICE);
            names.add(getString(R.string.my_photos));
        }
        for (File image : images) {
            saved.add(image.getName());
            names.add(shownName(image.getName()));
        }
        saved.add("none");
        names.add(getString(R.string.wallpaper_none));
        sheet(R.string.wallpaper_label, null, names.toArray(new String[0]), Math.max(0, saved.indexOf(current)), which -> {
            if (which == 0) choices.edit().remove(Config.WALLPAPER_CHOICE_KEY).apply();
            else choices.edit().putString(Config.WALLPAPER_CHOICE_KEY, saved.get(which)).apply();
            changed();
            refresh();
        });
    }

    /** {name, package} of every app with a TV entry point, by name. On Fire TV, and on boxes with a phone's Android, many
     *  only have the phone one, so those count there too. */
    List<String[]> apps() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> found = new ArrayList<>(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        if (pm.hasSystemFeature("amazon.hardware.fire_tv") || !pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK)) {
            found.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0));
        }
        List<String[]> apps = new ArrayList<>();
        for (ResolveInfo r : found) {
            String pkg = r.activityInfo.packageName;
            boolean seen = pkg.equals(getPackageName());
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        Collections.sort(apps, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        return apps;
    }

    /** Off, then every app by name. Saved at once; it is read on the next boot. */
    private void showOpenOnStartPicker() {
        List<String[]> apps = apps();
        String[] names = new String[apps.size() + 1];
        names[0] = getString(R.string.off);
        String current = choices.getString(OpenOnStart.KEY, "");
        int now = 0;
        for (int i = 0; i < apps.size(); i++) {
            names[i + 1] = apps.get(i)[0];
            if (apps.get(i)[1].equals(current)) now = i + 1;
        }
        sheet(R.string.open_on_start_label, null, names, now, which -> {
            if (which == 0) choices.edit().remove(OpenOnStart.KEY).apply();
            else {
                OpenOnStart.skipThisBoot(this);
                choices.edit().putString(OpenOnStart.KEY, apps.get(which - 1)[1]).apply();
            }
            refresh();
        });
    }

    /** The picked app's name, its package when it is gone, or Off. */
    private String openOnStartLabel() {
        String pkg = choices.getString(OpenOnStart.KEY, "");
        if (pkg.isEmpty()) return getString(R.string.off);
        try {
            PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return pkg;
        }
    }

    /**
     * A choice was saved. Home rebuilds when it next resumes because the change count moved, whether these
     * settings are left with Back or with the remote's Home button (which cancels the activity result).
     */
    void changed() {
        setResult(RESULT_OK);
        choices.edit().putLong(Config.SETTINGS_REVISION_KEY,
                choices.getLong(Config.SETTINGS_REVISION_KEY, 0) + 1).apply();
    }

    /** Local change: for the pages whose choices Home reads again on its way back, so that it is not rebuilt for them. */
    final void changedLive() {
        choices.edit().putLong(Config.LIVE_REVISION_KEY, choices.getLong(Config.LIVE_REVISION_KEY, 0) + 1).apply();
    }

    void refresh() {
        for (Row r : all) r.show(r.isLaidOut());
        if (mini != null) mini.to(columns, rowsBelowDock, dockOpacity, mini.isLaidOut() && ms(1) > 0);
    }

    private boolean hasOnTvChoices() {
        return choices.contains("columns") || choices.contains(Config.ROWS_BELOW_DOCK_KEY)
                || choices.contains("animations") || choices.contains("advanced_effects")
                || choices.contains(Config.WALLPAPER_CHOICE_KEY) || choices.contains(Config.DOCK_OPACITY_KEY)
                || choices.contains(Config.CLOCK_FORMAT_KEY) || choices.contains(OpenOnStart.KEY);
    }

    void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            Toast.makeText(this, R.string.not_available, Toast.LENGTH_LONG).show();
        }
    }
}
