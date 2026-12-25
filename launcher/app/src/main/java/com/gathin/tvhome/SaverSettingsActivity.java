package com.gathin.tvhome;

import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.io.File;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.IntFunction;

/** Local change: the screensaver's scene, colours, clock and when it starts, with a live preview. */
public final class SaverSettingsActivity extends LauncherSettingsActivity {
    private static final int[] COLOURS = {R.string.saver_colour_own, R.string.saver_colour_amber, R.string.saver_colour_blue,
            R.string.saver_colour_green, R.string.saver_colour_purple, R.string.saver_colour_pink, R.string.saver_colour_white};
    private static final int[] SPEEDS = {R.string.saver_slow, R.string.saver_normal, R.string.saver_fast};
    /** As Saver.Face. */
    private static final int[] FACES = {R.string.saver_face_classic, R.string.saver_face_stacked, R.string.saver_face_analogue, R.string.saver_face_flip};
    private static final int[] SIZES = {R.string.panel_size_small, R.string.panel_size_normal, R.string.panel_size_large};

    private Saver.Scene themes = Saver.Scene.GLOW;
    private int themesMinutes;
    private String clockFormat;
    /** The picture of the wallpaper scene's example: Home's, or the first of the person's own (Photos). */
    private File wallpaper, own, shown;
    private SaverView view;
    private ImageView picture;
    private View shade;
    private LinearLayout words;
    private TextClock time;
    private ClockFace face;
    private TextView weather;

    @Override int title() { return R.string.saver_label; }

    @Override void changed() { changedLive(); }

    @Override
    void fill(Config config) {
        themes = Saver.themes(config);
        themesMinutes = config.homeIdleClockMinutes;
        clockFormat = config.clockFormat;
        if (!config.wallpapers.isEmpty()) wallpaper = config.wallpapers.get(0);
        // Left and Right try the scenes one after the other; OK shows them all.
        Row scene = row(R.string.saver_scene, 0, R.string.saver_scene_help, () -> sceneName(sceneAt()), () -> {
            String[] names = new String[Saver.Scene.values().length + 1];
            for (int i = 0; i < names.length; i++) names[i] = sceneName(i);
            sheet(R.string.saver_scene, null, names, sceneAt(), this::pickScene);
        });
        scene.setOnKeyListener((v, key, e) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            int count = Saver.Scene.values().length + 1;
            if (e.getAction() == KeyEvent.ACTION_DOWN) pickScene(Math.floorMod(sceneAt() + step(key), count));
            return true;
        });
        List<File> photos = Photos.list(Photos.dir(this));
        if (!photos.isEmpty()) {
            own = photos.get(0);
            list(R.string.saver_pictures, R.string.saver_pictures_help, Photos.SAVER, 0, new int[] {R.string.saver_pictures_home, R.string.my_photos});
        }
        slider(R.string.saver_change, R.string.saver_change_help, Saver.CHANGES.length, () -> Saver.at(Saver.CHANGES, saver().change),
                i -> choices.edit().putInt(Saver.CHANGE, Saver.CHANGES[i]).apply(), () -> saver().change == 0 ? getString(R.string.off) : minutes(saver().change)).room(R.string.off);
        list(R.string.saver_colour, R.string.saver_colour_help, Saver.COLOUR, 0, COLOURS);
        list(R.string.saver_speed, R.string.saver_speed_help, Saver.SPEED, 1, SPEEDS);
        slider(R.string.saver_light, R.string.saver_light_help, Saver.LIGHTS.length,
                () -> Saver.within(choices.getInt(Saver.LIGHT, Saver.LIGHTS.length - 1), Saver.LIGHTS.length),
                i -> choices.edit().putInt(Saver.LIGHT, i).apply(), () -> saver().light + "%");
        list(R.string.saver_night, R.string.saver_night_help, Saver.NIGHT, 0, Saver.NIGHTS.length, this::nightName);
        toggle(R.string.saver_clock, R.string.saver_clock_help, () -> saver().clock ? 1 : 0,
                () -> choices.edit().putBoolean(Saver.CLOCK, !saver().clock).apply());
        list(R.string.saver_face, R.string.saver_face_help, Saver.FACE, 0, FACES);
        list(R.string.saver_clock_size, R.string.saver_clock_size_help, Saver.SIZE, 1, SIZES);
        if (!config.gameDay.isEmpty()) toggle(R.string.saver_weather, R.string.saver_weather_help, () -> saver().weather ? 1 : 0,
                () -> choices.edit().putBoolean(Saver.WEATHER, !saver().weather).apply());
        slider(R.string.saver_idle, R.string.saver_idle_help, Saver.MINUTES.length,
                () -> Saver.minutesAt(Saver.minutes(choices, themesMinutes)),
                i -> choices.edit().putInt(Saver.IDLE, Saver.MINUTES[i]).apply(), () -> minutes(Saver.minutes(choices, themesMinutes))).room(R.string.saver_never);
        row(R.string.saver_try, 0, R.string.saver_try_help, null, () -> open(new Intent(this, ClockActivity.class)));
        row(R.string.fireworks_label, 0, R.string.fireworks_help, null, () -> open(new Intent(this, FireworksActivity.class)));
        row(R.string.aquarium_label, 0, R.string.aquarium_help, null, () -> open(new Intent(this, FireworksActivity.class)
                .putExtra(FireworksActivity.AQUARIUM, true)));
        toggle(R.string.virada_label, R.string.virada_help, () -> Virada.on(choices) ? 1 : 0,
                () -> choices.edit().putBoolean(Virada.ON, !Virada.on(choices)).apply());
        row(R.string.virada_try, 0, R.string.virada_try_help, null, () -> open(new Intent(this, FireworksActivity.class)
                .putExtra(FireworksActivity.VIRADA, true).putExtra(FireworksActivity.PREVIEW, true)));
        row(R.string.saver_system, 0, R.string.saver_system_help, () -> getString(ours() ? R.string.saver_system_ours : R.string.saver_system_other),
                () -> open(new Intent().setClassName("com.android.tv.settings", "com.android.tv.settings.device.display.daydream.DaydreamActivity")));
        row(R.string.panel_reset, 0, R.string.saver_reset_help, null, () -> sheet(R.string.panel_reset, getString(R.string.saver_reset_help),
                new String[] {getString(android.R.string.cancel), getString(R.string.panel_reset_confirm)}, 0, i -> {
                    if (i == 0) return;
                    SharedPreferences.Editor e = choices.edit();
                    for (String key : choices.getAll().keySet()) if (key.startsWith("saver_")) e.remove(key);
                    e.apply();
                    changed();
                    refresh();
                }));
    }

    private Saver saver() { return new Saver(choices, themes); }

    private int sceneAt() {
        Saver s = saver();
        return s.surprise ? Saver.Scene.values().length : s.scene.ordinal();
    }

    private String sceneName(int i) {
        return i == Saver.Scene.values().length ? getString(R.string.saver_surprise) : Saver.Scene.values()[i].name(this);
    }

    private void pickScene(int i) {
        choices.edit().putString(Saver.SCENE, i == Saver.Scene.values().length ? Saver.SURPRISE : Saver.Scene.values()[i].name()).apply();
        changed();
        refresh();
    }

    private String minutes(int m) { return m == 0 ? getString(R.string.saver_never) : m + " min"; }

    private String nightName(int i) {
        return i == 0 ? getString(R.string.off) : getString(R.string.saver_night_hours, hour(Saver.NIGHTS[i][0]), hour(Saver.NIGHTS[i][1]));
    }

    private String hour(int h) {
        return LocalTime.of(h, 0).format(DateTimeFormatter.ofPattern(ClockFormat.is24(this, clockFormat) ? "HH:mm" : "h:mm a",
                getResources().getConfiguration().getLocales().get(0)));
    }

    private void list(int label, int help, String key, int starts, int[] names) {
        list(label, help, key, starts, names.length, i -> getString(names[i]));
    }

    private void list(int label, int help, String key, int starts, int count, IntFunction<String> name) {
        row(label, 0, help, () -> name.apply(Saver.within(choices.getInt(key, starts), count)), () -> {
            String[] n = new String[count];
            for (int i = 0; i < n.length; i++) n[i] = name.apply(i);
            sheet(label, null, n, Saver.within(choices.getInt(key, starts), count), i -> {
                choices.edit().putInt(key, i).apply();
                changed();
                refresh();
            });
        });
    }

    /** Whether the TV itself shows this screensaver over the apps. */
    private boolean ours() {
        String now = Settings.Secure.getString(getContentResolver(), "screensaver_components");
        ComponentName c = now == null ? null : ComponentName.unflattenFromString(now.split(",")[0]);
        return new ComponentName(this, ClockDream.class).equals(c);
    }

    // --- The preview ------------------------------------------------------------------------------------------

    @Override
    View preview() {
        FrameLayout screen = new FrameLayout(this);
        screen.setBackground(box(0xFF000000, 14));
        screen.setClipToOutline(true);
        screen.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);   // as the real one
        picture = new ImageView(this);
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        picture.setColorFilter(0x4D000000);
        screen.addView(picture);
        view = new SaverView(this);
        view.river().example = true;
        screen.addView(view);
        words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setPivotX(0);
        time = new TextClock(this);
        time.setTextSize(36);
        time.setTextColor(0xE6FFFFFF);
        time.setTypeface(getResources().getFont(R.font.outfit_light));
        time.setIncludeFontPadding(false);
        words.addView(time);
        String mode = Config.load(this).clockFormat;
        face = new ClockFace(this, mode, .3f);   // 36 of the 120 the real one has
        words.addView(face, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        weather = text(9, 0x99FFFFFF, R.font.outfit_regular);
        weather.setText(R.string.saver_weather_example);
        words.addView(weather, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));   // may be wider than the time
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_VERTICAL | Gravity.LEFT);
        lp.leftMargin = dp(30);
        screen.addView(words, lp);
        shade = new View(this);
        shade.setBackgroundColor(0xFF000000);
        screen.addView(shade);
        ClockFormat.apply(words, mode);
        return screen;
    }

    @Override
    void refresh() {
        super.refresh();
        if (view == null) return;
        Saver s = saver();
        view.show(s.surprise ? Saver.Scene.AURORA : s.scene, s.colour, s.speed);
        boolean photo = !s.surprise && s.scene == Saver.Scene.WALLPAPER;
        picture.setVisibility(photo ? View.VISIBLE : View.GONE);
        File from = own != null && choices.getInt(Photos.SAVER, 0) == 1 ? own : wallpaper;
        if (photo && from != null && !from.equals(shown)) {
            shown = from;
            int w = dp(290), h = dp(158);
            new Thread(() -> {
                Bitmap b = ClockScene.decode(from, w, h, false);
                if (b != null) runOnUiThread(() -> {
                    if (from.equals(shown)) picture.setImageBitmap(b);
                });
            }, "saver-preview").start();
        }
        words.setVisibility(s.clock ? View.VISIBLE : View.GONE);
        boolean classic = s.face == Saver.Face.CLASSIC;
        time.setVisibility(classic ? View.VISIBLE : View.GONE);
        face.setVisibility(classic ? View.GONE : View.VISIBLE);
        if (!classic) face.show(s.face);
        ClockFace.align(words, s.face);
        words.setScaleX(s.size);
        words.setScaleY(s.size);
        weather.setVisibility(s.weather ? View.VISIBLE : View.GONE);
        shade.setAlpha(1 - s.light / 100f);
    }

    @Override
    protected void onStart() {
        super.onStart();
        view.start();
    }

    @Override
    protected void onStop() {
        view.stop();
        super.onStop();
    }
}
