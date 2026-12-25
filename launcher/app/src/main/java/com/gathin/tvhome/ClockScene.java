package com.gathin.tvhome;

import android.animation.ArgbEvaluator;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The clock screensaver's scene (layout dream_clock): the thin clock and date on black over a slow ambient
 * glow. Every minute the clock drifts to a new spot and the glow shifts colour, so nothing burns in; a
 * ClockRefresh keeps its TextClocks current where Android would not.
 * Shared by ClockDream (the system screensaver) and ClockActivity (Home left idle).
 */
final class ClockScene {

    private static final long MOVE_MS = 60_000L;
    /** The glow's colour change: 16 steps over 8 s. Animated per frame it redrew the full-screen gradient ~480 times. */
    private static final int GLOW_STEPS = 16;
    private static final long GLOW_STEP_MS = 500L;
    /** Deep, low-brightness glow colours; the glow is drawn at partial alpha on black. */
    private static final int[] PALETTE = {0xFF2B5CFF, 0xFF00A39A, 0xFF8A3FFC, 0xFFE0661B, 0xFFD6336C};

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final View content;
    private final ClockRefresh clockRefresh;
    private final ImageView ambient;
    private final GradientDrawable glow;
    private int colorIndex;
    private int glowColor;
    /** clock_wallpaper: a picture replaced the coloured glow. */
    private boolean wallpaperShown;
    /** clock_glow false: plain black behind the clock, whether or not a picture shows. */
    private boolean glowOff;
    /** wallpaper_true_color: decode the screensaver's picture in 32-bit colour, as Home does. */
    private boolean trueColor;
    /** clock_wallpaper: the picture start() decodes, its darkening, and the resources to draw it with. */
    private File wallpaperFile;
    private int wallpaperShade;
    private Resources wallpaperRes;
    /** Local change: how far a picture that stays for good goes past each side of the screen, to move a little (SaverView.drift). */
    private int edgeX, edgeY;
    /** One number per decode request: a result whose number is no longer the current one is dropped. Main thread only. */
    private int wallpaperGeneration;
    /** clock_wallpaper with a collection: the pictures, how long each lasts, and how the next one is picked. */
    private List<File> rotation;
    private long rotationMs;
    private long shownMs;
    private String order;
    private Map<String, Set<String>> moods;
    /** Local change: where the person's own pictures are, when those are the ones shown (Photos). */
    private File photos;
    private String latitude, longitude;
    /** Local change: the owner's choices, the moving scene behind the clock and the weather under it. */
    private Saver saver;
    private SaverView moving;
    private TextView weather;
    private Context ctx;
    private String weatherFrom = "";
    private GameDay source;
    private boolean window;
    /** Local change: what is on screen now, for how many minutes, and whether it is there for the night (Saver.due). */
    private Saver.Scene scene;
    private int sceneMinutes;
    private boolean night;
    /** clock_glow, for the times the scene is the wallpaper. */
    private boolean themeGlow;
    /** Local change: black under the clock while one scene gives way to another, and the shade over everything. */
    private View cover, shade;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            moveClock();
            sceneMinutes++;
            if (!look(true)) {
                shiftGlow();
                advanceWallpaper();
            }
            driftWallpaper();
            if (source != null && source.old()) source.read();
            handler.postDelayed(this, MOVE_MS);
        }
    };

    /** root is the inflated dream_clock layout. */
    ClockScene(View root) {
        content = root.findViewById(R.id.dreamContent);
        clockRefresh = new ClockRefresh(content);
        ambient = root.findViewById(R.id.dreamAmbient);
        glow = new GradientDrawable();
        glow.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        ambient.setBackground(glow);
        ambient.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) ->
                glow.setGradientRadius((r - l) * 0.55f));
        colorIndex = random.nextInt(PALETTE.length);
        setGlow(PALETTE[colorIndex]);
    }

    void start() {
        if (saver != null) {
            look(false);   // the hour may have come since the scene was chosen, or while it was stopped
            cover.setAlpha(0f);
            shade.setAlpha(saver.shade(night));
        }
        content.setAlpha(0f);
        content.post(() -> {
            placeClock();
            content.animate().alpha(1f).setDuration(1200).start();
        });
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, MOVE_MS);
        clockRefresh.start();
        if (moving != null) moving.start();
        // A window's sky follows the weather, even with the line under the clock off; a surprise may be one later.
        if (source == null && !weatherFrom.isEmpty() && (weather != null || saver.surprise || saver.scene.window())) {
            source = GameDay.weather(ctx, weatherFrom, handler, this::showWeather);
            if (source != null) source.start();
        }
        if (scene == Saver.Scene.WALLPAPER && wallpaperFile != null) {
            nextPicture(false);   // its photo may have gone since it was chosen, or while this was stopped
            if (wallpaperFile != null && !wallpaperShown) loadWallpaper();
        }
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);   // the tick and any glow steps still queued
        clockRefresh.stop();
        if (moving != null) moving.stop();
        if (source != null) source.shutdown();
        source = null;
        content.animate().cancel();
        if (saver != null) {
            cover.animate().cancel();
            shade.animate().cancel();
        }
        wallpaperGeneration++;   // a decode still running must not attach its picture to a stopped scene
    }

    /**
     * clock_wallpaper: put the picture Home is showing behind the clock, darkened by clock_wallpaper_dim, in
     * place of the glow, and carry a collection's rotation on while the screensaver is up. Decoded off the main
     * thread at screen size in RGB_565 (4 MB at 1080p), like Home's own; until then, or if it cannot be read,
     * the glow stays, unless clock_glow is false.
     * Call before start(), which starts the decode (again after a stop() that dropped an unfinished one).
     */
    void useHomeWallpaper(Context ctx) {
        Config cfg;
        try {
            cfg = Config.load(ctx);
        } catch (RuntimeException e) {
            return;
        }
        // clock_glow false: plain black behind the clock (OLED); the clock itself still moves every minute.
        themeGlow = cfg.clockGlow;
        choose(ctx, cfg);
        if (!saver.surprise && saver.scene != Saver.Scene.WALLPAPER) return;
        trueColor = cfg.wallpaperTrueColor;
        wallpaperShade = (cfg.clockWallpaperDim * 255 / 100) << 24;
        wallpaperRes = ctx.getResources();
        pictures(cfg);
    }

    /** The pictures of the wallpaper scene and the first of them, if there are any. Again when the photos are all gone. */
    private void pictures(Config cfg) {
        // What Home plays, and Config puts the single wallpaper in it when a theme has no collection.
        // Reading cfg.wallpaper first held the screensaver on wallpaper.jpg while Home rotated.
        // Local change: or the person's own pictures, whatever Home shows (Photos).
        List<File> pictures = Photos.forSaver(ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE).getInt(Photos.SAVER, 0),
                Photos.dir(ctx), cfg.wallpapers);
        photos = Photos.are(pictures, Photos.dir(ctx)) ? Photos.dir(ctx) : null;
        if (pictures.isEmpty()) {
            wallpaperFile = null;
        } else {
            // Start on the picture Home is showing. WallpaperPlayer records it under the same
            // preferences and the screensaver runs in the same process, so this is just a read.
            rotation = new ArrayList<>(pictures);
            String shown = ctx.getSharedPreferences("wallpaper_rotation", Context.MODE_PRIVATE)
                    .getString("image", "");
            File current = WallpaperRotation.find(rotation, shown);
            // Local change: photos that are not Home's have none to go on from, and it must not be the same one first every time.
            wallpaperFile = current != null ? current : photos != null ? WallpaperRotation.pick(rotation, "", cfg.wallpaperOrder, random) : rotation.get(0);
            // Home only rotates while it is visible, so the screensaver carries the rotation on
            // itself; without this it holds one picture for as long as it is up.
            rotationMs = (photos == null ? cfg.wallpaperRotationMinutes : Photos.minutes(cfg.wallpaperRotationMinutes)) * 60_000L;
            order = cfg.wallpaperOrder;
            moods = photos == null ? cfg.wallpaperMoods : Collections.emptyMap();
            latitude = moods.isEmpty() ? "" : ctx.getString(R.string.latitude);
            longitude = moods.isEmpty() ? "" : ctx.getString(R.string.longitude);
        }
        hold();
    }

    /** Local change: room past the edges of the screen for a picture that stays (driftWallpaper), and none for those that change. */
    private void hold() {
        boolean stays = wallpaperFile != null && Photos.stays(rotation.size(), rotationMs);
        if (stays == (edgeX != 0)) return;
        DisplayMetrics dm = wallpaperRes.getDisplayMetrics();
        edgeX = stays ? Math.round(dm.widthPixels * SaverView.EDGE) : 0;
        edgeY = stays ? Math.round(dm.heightPixels * SaverView.EDGE) : 0;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) ambient.getLayoutParams();
        lp.setMargins(-edgeX, -edgeY, -edgeX, -edgeY);
        ambient.setLayoutParams(lp);
        ambient.setTranslationX(0);
        ambient.setTranslationY(0);
        driftWallpaper();
    }

    /** Local change: one picture for days would burn in, so it moves by a pixel or two a minute; a collection changes by itself. */
    private void driftWallpaper() {
        if (edgeX == 0) return;
        ambient.setTranslationX(SaverView.driftX(edgeX));
        ambient.setTranslationY(SaverView.driftY(edgeY));
    }

    /** Local change: puts the owner's choices on screen, once, and the first scene. */
    private void choose(Context ctx, Config cfg) {
        this.ctx = ctx;
        saver = new Saver(ctx.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE), Saver.themes(cfg));
        weatherFrom = cfg.gameDay;
        FrameLayout screen = (FrameLayout) ambient.getParent();
        cover = black(screen, 1);
        if (saver.colour != 0) setGlow(saver.colour);
        content.setPivotX(0);
        content.setPivotY(0);
        content.setScaleX(saver.size);
        content.setScaleY(saver.size);
        if (!saver.clock) content.setVisibility(View.GONE);
        else if (saver.weather && !weatherFrom.isEmpty()) {
            weather = new TextView(ctx);
            weather.setTextSize(20);
            weather.setTextColor(0xB3FFFFFF);
            weather.setTypeface(ctx.getResources().getFont(R.font.outfit_regular));
            float d = ctx.getResources().getDisplayMetrics().density;
            weather.setPadding(Math.round(6 * d), Math.round(10 * d), 0, 0);
            weather.setVisibility(View.GONE);
            ((LinearLayout) content).addView(weather);
        }
        if (saver.clock && saver.face != Saver.Face.CLASSIC) ClockFace.replace((LinearLayout) content, cfg.clockFormat, saver.face);
        shade = black(screen, -1);
        boolean dark = dark();
        dress(dark ? Saver.Scene.BLACK : saver.now(random), dark);
        shade.setAlpha(saver.shade(dark));
    }

    /** A black view over the whole screen that does not show yet; with no alpha it is not drawn either. */
    private View black(FrameLayout screen, int at) {
        View v = new View(ctx);
        v.setBackgroundColor(0xFF000000);
        v.setAlpha(0f);
        v.forceHasOverlappingRendering(false);   // one colour: Android must not make a layer of the screen's size for it in every frame
        screen.addView(v, at);
        return v;
    }

    private boolean dark() { return Saver.night(LocalTime.now().toSecondOfDay() / 60, saver.night); }

    /** Local change: the scene this minute asks for, if it is not the one on screen: at nightfall, in the morning, or another surprise. */
    private boolean look(boolean gently) {
        if (saver == null) return false;
        boolean dark = dark();
        Saver.Scene next = saver.due(random, scene, night, dark, sceneMinutes);
        if (next == null) return false;
        if (gently) change(next, dark);
        else dress(next, dark);
        return true;
    }

    /** One scene fades to black and the next comes out of it, while the clock is on its way to its new place (moveClock). */
    private void change(Saver.Scene next, boolean dark) {
        shade.animate().alpha(saver.shade(dark)).setDuration(900);
        cover.animate().alpha(1f).setStartDelay(0).setDuration(900).withEndAction(() -> {
            dress(next, dark);
            if (moving != null) moving.start();
            if (next == Saver.Scene.WALLPAPER && wallpaperFile != null) nextPicture(true);
            if (next == Saver.Scene.WALLPAPER && wallpaperFile != null) loadWallpaper();   // takes the black away when the picture is there
            else uncover();
        });
    }

    /** After a moment: the first frame of a window takes long to paint, and does it under the black. */
    private void uncover() {
        if (cover.getAlpha() > 0) cover.animate().alpha(0f).setStartDelay(300).setDuration(1200);
    }

    /** Puts a scene behind the clock in place of the one before, whose pictures go; the wallpaper is left to be loaded. */
    private void dress(Saver.Scene next, boolean dark) {
        scene = next;
        night = dark;
        sceneMinutes = 0;
        window = next.window() && !weatherFrom.isEmpty();
        glowOff = next != Saver.Scene.GLOW && (next != Saver.Scene.WALLPAPER || !themeGlow);
        wallpaperGeneration++;
        wallpaperShown = false;
        showPicture(null);
        ambient.setBackground(glowOff ? null : glow);
        if (next.moves && moving == null) {
            moving = new SaverView(ctx);
            ((FrameLayout) ambient.getParent()).addView(moving, 1);
        }
        if (moving != null) {
            moving.show(next, saver.colour, saver.speed);   // a still one ends its frames
            moving.setVisibility(next.moves ? View.VISIBLE : View.GONE);
        }
        if (weather != null && night) weather.setVisibility(View.GONE);
        showWeather();
    }

    /** The one before gives its memory back at once: left to the collector, several could wait for it over the days. */
    private void showPicture(Drawable picture) {
        Drawable old = ambient.getDrawable();
        ambient.setImageDrawable(picture);
        if (old instanceof BitmapDrawable) ((BitmapDrawable) old).getBitmap().recycle();
    }

    private void showWeather() {
        if (source == null) return;
        for (GameDay.Turn t : GameDay.merge(source.turns(), null, System.currentTimeMillis())) {
            if (!t.kind.equals(Panel.Item.NOW.kind) || t.headline.isEmpty()) continue;
            if (window && t.code >= 0) moving.river().weather(t.code, t.sunrise, t.sunset);
            if (weather == null || night) return;   // at night, only the clock
            weather.setText(t.headline);
            weather.setVisibility(View.VISIBLE);
            return;
        }
        if (weather != null) weather.setVisibility(View.GONE);
    }

    private void loadWallpaper() {
        File file = wallpaperFile;
        int shade = wallpaperShade;
        boolean deep = trueColor;
        Resources res = wallpaperRes;
        DisplayMetrics dm = res.getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels;
        int generation = ++wallpaperGeneration;
        new Thread(() -> {
            Bitmap bmp = darkened(decode(file, w, h, deep), shade);
            handler.post(() -> {
                if (generation != wallpaperGeneration || wallpaperShown) {
                    if (bmp != null) bmp.recycle();   // stopped meanwhile (or already shown): this picture was never attached
                    return;
                }
                if (bmp != null) {
                    wallpaperShown = true;
                    // As the image, not the background: a background is stretched to the view, so a picture of
                    // another shape than the screen would be distorted. centerCrop scales and crops it like Home.
                    ambient.setBackground(null);
                    showPicture(new BitmapDrawable(res, bmp));
                }
                uncover();
            });
        }, "clock-wallpaper").start();
    }

    /** Local change: the shade goes into the picture once, instead of over it in every frame, and the picture into the GPU's memory. */
    private static Bitmap darkened(Bitmap b, int shade) {
        if (b == null) return null;
        Bitmap ready = null;
        try {
            new android.graphics.Canvas(b).drawColor(shade);
            ready = b.copy(Bitmap.Config.HARDWARE, false);
        } catch (RuntimeException | OutOfMemoryError failure) {
            // Shown from ordinary memory below.
        }
        if (ready == null) return b;
        b.recycle();
        return ready;
    }

    /** WallpaperPlayer's decode: sampled and scaled down to cover the screen, never bigger than 4K. */
    static Bitmap decode(File file, int screenW, int screenH, boolean trueColor) {
        try {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getPath(), options);
            int width = options.outWidth, height = options.outHeight;
            if (width <= 0 || height <= 0) return null;
            int sample = WallpaperSize.sampleSize(width, height, screenW, screenH);
            if (!WallpaperSize.accepted(width / sample, height / sample)) return null;
            options.inJustDecodeBounds = false;
            options.inSampleSize = sample;
            int[] scale = WallpaperSize.coverScale(width / sample, height / sample, screenW, screenH);
            if (scale != null) {
                options.inScaled = true;
                options.inDensity = scale[0];
                options.inTargetDensity = scale[1];
            }
            options.inMutable = true;
            options.inPreferredConfig = trueColor ? Bitmap.Config.ARGB_8888 : Bitmap.Config.RGB_565;
            // sRGB at decode time, as WallpaperPlayer: a colour-profiled photo would be converted every frame.
            options.inPreferredColorSpace = android.graphics.ColorSpace.get(android.graphics.ColorSpace.Named.SRGB);
            return BitmapFactory.decodeFile(file.getPath(), options);
        } catch (Exception | OutOfMemoryError failure) {
            return null;
        }
    }

    /** Step to the next picture once its turn is up; the tick already runs every minute. */
    private void advanceWallpaper() {
        if (scene != Saver.Scene.WALLPAPER || wallpaperFile == null) return;
        shownMs += MOVE_MS;
        if (nextPicture(shownMs >= rotationMs)) loadWallpaper();
    }

    /** False when there is no other one to show now; with no picture left at all, wallpaperFile is null. */
    private boolean nextPicture(boolean due) {
        if (photos != null) {
            // Local change: this may be up for days, and meanwhile photos may have come or gone.
            List<File> now = Photos.list(photos);
            Photos.Turn turn = Photos.turn(now, wallpaperFile, due);
            if (turn == Photos.Turn.THEME) {
                takeOff();
                return themes();
            }
            if (!now.contains(wallpaperFile)) takeOff();   // even if the next one does not open
            rotation = now;
            hold();
            if (turn == Photos.Turn.STAY) return false;
        } else if (!due || Photos.stays(rotation.size(), rotationMs)) return false;
        shownMs = 0;
        // The same pick as Home's, so a shuffled collection stays shuffled and wallpaper_moods still
        // decides what may show at this hour.
        File next = WallpaperRotation.pick(playable(), wallpaperFile.getName(), order, random);
        if (next.equals(wallpaperFile)) return false;   // a mood group of one
        wallpaperFile = next;
        wallpaperShown = false;
        return true;
    }

    /** Local change: the picture leaves the screen and its memory, and the one still being decoded does not come to it. */
    private void takeOff() {
        wallpaperGeneration++;
        wallpaperShown = false;
        showPicture(null);
        ambient.setBackground(glowOff ? null : glow);
    }

    /** Local change: the photos are all gone, so Config now has what the theme gives. False when that is no picture. */
    private boolean themes() {
        shownMs = 0;
        try {
            pictures(Config.load(ctx));
        } catch (RuntimeException e) {
            photos = null;
            wallpaperFile = null;
            hold();
        }
        return wallpaperFile != null;
    }

    /** WallpaperPlayer's filter: the pictures wallpaper_moods allows at this hour, or all of them. */
    private List<File> playable() {
        if (moods.isEmpty()) return rotation;
        LocalDateTime now = LocalDateTime.now();
        int[] sun = WallpaperMood.sun(now.toLocalDate(), latitude, longitude, ZoneId.systemDefault());
        return WallpaperMood.select(rotation, moods,
                WallpaperMood.timeOfDay(now.getHour() * 60 + now.getMinute(), sun[0], sun[1]));
    }

    private void moveClock() {
        content.animate().alpha(0f).setDuration(900).withLayer().withEndAction(() -> {
            placeClock();
            content.animate().alpha(1f).setDuration(1200).withLayer().start();
        }).start();
    }

    /** A random spot that keeps the whole clock on screen, with the glow centred behind it. */
    private void placeClock() {
        View parent = (View) content.getParent();
        int maxX = Math.max(0, parent.getWidth() - Math.round(content.getWidth() * content.getScaleX()));
        int maxY = Math.max(0, parent.getHeight() - Math.round(content.getHeight() * content.getScaleY()));
        float x = maxX * (0.1f + 0.8f * random.nextFloat());
        float y = maxY * (0.1f + 0.8f * random.nextFloat());
        content.setX(x);
        content.setY(y);
        if (parent.getWidth() > 0 && parent.getHeight() > 0) {
            glow.setGradientCenter((x + content.getWidth() / 2f) / parent.getWidth(),
                    (y + content.getHeight() / 2f) / parent.getHeight());
        }
    }

    private void shiftGlow() {
        if (wallpaperShown || glowOff || saver != null && saver.colour != 0) return;
        int from = glowColor;
        colorIndex = (colorIndex + 1) % PALETTE.length;
        int to = PALETTE[colorIndex];
        ArgbEvaluator mix = new ArgbEvaluator();
        for (int i = 1; i <= GLOW_STEPS; i++) {
            float f = (float) i / GLOW_STEPS;
            handler.postDelayed(() -> setGlow((int) mix.evaluate(f, from, to)), i * GLOW_STEP_MS);
        }
    }

    private void setGlow(int color) {
        glowColor = color;
        int c = color & 0x00FFFFFF;
        glow.setColors(new int[]{0x40000000 | c, 0x14000000 | c, 0x00000000 | c});
    }
}
