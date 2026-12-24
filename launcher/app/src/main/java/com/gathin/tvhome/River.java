package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.Shader;

import java.time.LocalTime;

/**
 * Local change: the "Window on ..." scenes, a waterfront (Recife's old houses, or a city of Skyline) with the sky of the real hour, moon and weather. Once a
 * minute it chooses the colours and paints the houses into one picture; a frame only puts that picture on screen twice,
 * the second time upside down as the reflection, and moves the lights, the clouds, the rain and the boat.
 */
final class River {
    private static final int[] WALLS = {0xFFD9A441, 0xFF5E9FB5, 0xFFCB6B4E, 0xFFE3D3B0, 0xFF7FA36B, 0xFFC98BA0, 0xFFE0BC6A, 0xFF8C86B8,
            0xFFD98258, 0xFFBFD0C4};
    private static final int LIGHT = 0xFFFFCF85, HOUSES = 14, WINDOWS = 160, GLINTS = 12, GLOWS = 6, STARS = 70, CLOUDS = 5;
    /** The water's edge and the tallest roof, as shares of the height. */
    private static final float SHORE = .745f, TALL = .36f;
    /** A boat comes by this often and takes this long, in the scene's seconds. */
    private static final float BOAT_EVERY = 170, BOAT_TAKES = 70;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), sky = new Paint(), water = new Paint(), picture = new Paint(Paint.FILTER_BITMAP_FLAG),
            glow = new Paint(Paint.FILTER_BITMAP_FLAG), points = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Path moon = new Path(), hull = new Path(), roof = new Path();
    private final float[] stars = new float[STARS * 2], drops = new float[60 * 4], windowX = new float[WINDOWS], windowY = new float[WINDOWS];
    private final int[] windowKey = new int[WINDOWS];
    private final Bitmap sprite;
    private Bitmap houses;
    private int windows, width, height, colour, code = -1, sunrise = -1, sunset = -1;
    private long shown = Long.MIN_VALUE;
    private RiverSky now;
    /** The sky the houses were last painted under; null when they must be painted again whatever it is. */
    private RiverSky painted;
    /** Null is Recife. */
    private Skyline.Town town;
    private float moonX, moonY;
    private boolean moonUp;
    private PorterDuffColorFilter lamp, cloud, sun;
    /** The settings' example goes through the day instead of following the clock. */
    boolean example;

    River(Bitmap sprite) {
        this.sprite = sprite;
        points.setStrokeCap(Paint.Cap.ROUND);
    }

    void look(int colour, Skyline.Town town) {
        this.colour = colour;
        this.town = town;
        painted = null;
        shown = Long.MIN_VALUE;
    }

    /** What the weather app said; -1 for what it did not. */
    void weather(int code, int sunrise, int sunset) {
        if (code == this.code && sunrise == this.sunrise && sunset == this.sunset) return;
        this.code = code;
        this.sunrise = sunrise;
        this.sunset = sunset;
        shown = Long.MIN_VALUE;
    }

    /** Dawn, day, sunset and night, three seconds each. */
    static int exampleMinute(long ms, int sunrise, int sunset) {
        switch ((int) Math.floorMod(ms / 3000, 4L)) {
            case 0: return sunrise - 10;
            case 1: return 12 * 60;
            case 2: return sunset - 5;
            default: return 21 * 60;
        }
    }

    void draw(Canvas canvas, int w, int h, double seconds, float[] a, float[] b, float[] c, float[] d) {
        long ms = System.currentTimeMillis(), step = example ? android.os.SystemClock.uptimeMillis() / 3000 : ms / 60_000;
        if (w != width || h != height) {
            size(w, h, a, b);
            shown = Long.MIN_VALUE;
        }
        if (step != shown) {
            shown = step;
            int up = sunrise < 0 || sunset < 0 ? RiverSky.SUNRISE : sunrise, down = sunrise < 0 || sunset < 0 ? RiverSky.SUNSET : sunset;
            LocalTime t = LocalTime.now();
            minute(example ? exampleMinute(android.os.SystemClock.uptimeMillis(), up, down) : t.getHour() * 60 + t.getMinute(), up, down, ms);
        }
        float u = w / 960f, shore = h * SHORE;
        canvas.drawRect(0, 0, w, shore, sky);
        float clear = 1 - now.cloud;
        if (now.dark > .3f && clear > .1f) {
            points.setColor(0xFFEAF0FF);
            points.setAlpha(Math.round(190 * (now.dark - .3f) / .7f * clear));
            points.setStrokeWidth(1.5f * u);
            canvas.drawPoints(stars, points);
        }
        if (now.sun > -.02f && now.sun < 1.02f && clear > 0) {
            float x = w * (.1f + .8f * now.sun), y = shore - h * .6f * (float) Math.sin(Math.PI * now.sun);
            light(canvas, x, y, 150 * u, 150 * u, sun, .55f * clear);
            light(canvas, x, y, 34 * u, 34 * u, sun, clear);
        }
        if (moonUp) {
            light(canvas, moonX, moonY, 70 * u, 70 * u, cloud, .16f * now.dark * (1 - .6f * now.cloud));
            paint.setColor(0xFFF3EEDC);
            paint.setAlpha(Math.round(235 * now.dark * (1 - .8f * now.cloud)));
            canvas.drawPath(moon, paint);
        }
        if (now.cloud > 0) {
            for (int i = 0; i < CLOUDS; i++) {
                float x = SaverView.turn(a[i + 90] + seconds * (.0012 + .0012 * b[i + 90])) * w * 1.5f - w * .25f;
                light(canvas, x, h * (.1f + .3f * c[i + 90]), w * (.16f + .12f * d[i + 90]), h * .09f, cloud, now.cloud * (.3f - .17f * now.dark));
            }
        }

        // The water first, then the houses twice: the reflection is the same picture upside down, a little shorter.
        canvas.drawRect(0, shore, w, h, water);
        float tall = houses.getHeight();
        picture.setAlpha(95);
        canvas.save();
        canvas.translate(1.5f * u * wave(seconds * .11), shore);
        canvas.scale(1, -.72f);
        canvas.drawBitmap(houses, 0, -tall, picture);
        canvas.restore();
        picture.setAlpha(255);
        canvas.drawBitmap(houses, 0, shore - tall, picture);

        float lamps = now.lit;
        for (int i = 0; i < GLOWS && windows > 0; i++) {
            int k = (i * 29 + 7) % windows;
            if (!lit(windowKey[k])) continue;
            light(canvas, windowX[k], windowY[k], 13 * u, 15 * u, lamp, .32f + .12f * wave(seconds * .05 + c[i]));
        }
        for (int i = 0; i < GLINTS; i++) {
            float deep = b[i + 30], x = w * SaverView.turn(a[i + 30] + .01 * wave(seconds * .04 + c[i + 30]));
            float shine = .5f + .5f * wave(seconds * (.12 + .1 * d[i + 30]) + c[i + 30]);
            light(canvas, x, shore + (h - shore) * (.1f + .85f * deep), u * (16 + 34 * deep), u * (1 + 1.4f * deep), lamps > .2f ? lamp : cloud,
                    shine * (.3f + .25f * lamps));
        }
        boat(canvas, w, h, u, seconds);
        if (now.rain > 0) {
            for (int i = 0; i < now.rain; i++) {
                float y = SaverView.turn(seconds * (.9 + .5 * d[i]) + b[i]) * (h + 40 * u) - 40 * u, x = w * SaverView.turn(a[i] - y / h * .06), tail = u * (14 + 14 * d[i]);
                drops[i * 4] = x;
                drops[i * 4 + 1] = y;
                drops[i * 4 + 2] = x - tail * .12f;
                drops[i * 4 + 3] = y + tail;
            }
            points.setColor(0x5CD5E4F2);
            points.setStrokeWidth(Math.max(1, 1.1f * u));
            canvas.drawLines(drops, 0, now.rain * 4, points);
        }
    }

    private static float wave(double turns) { return (float) Math.sin(SaverView.turn(turns) * 2 * Math.PI); }

    private void light(Canvas canvas, float x, float y, float w, float h, PorterDuffColorFilter tint, float alpha) {
        if (alpha <= 0) return;
        glow.setColorFilter(tint);
        glow.setAlpha(Math.round(255 * Math.min(1, alpha)));
        box.set(x - w, y - h, x + w, y + h);
        canvas.drawBitmap(sprite, null, box, glow);
    }

    private void boat(Canvas canvas, int w, int h, float u, double seconds) {
        float gone = (float) (seconds % BOAT_EVERY) / BOAT_TAKES;
        if (gone >= 1) return;
        long trip = (long) (seconds / BOAT_EVERY);
        boolean left = (trip & 1) == 0;
        float x = -60 * u + (w + 120 * u) * (left ? 1 - gone : gone), y = h * .875f + 1.5f * u * wave(seconds * .16);
        paint.setColor(Sky.lerpColor(0xFF3A2A22, 0xFF05070C, now.dark));
        canvas.save();
        canvas.translate(x, y);
        if (left) canvas.scale(-1, 1);
        canvas.drawPath(hull, paint);
        canvas.restore();
        float side = left ? -1 : 1, on = Math.max(now.dark, .15f);
        light(canvas, x + 30 * u * side, y - 13 * u, 9 * u, 9 * u, lamp, on);
        light(canvas, x + 30 * u * side, y + 16 * u, 5 * u, 15 * u, lamp, .4f * on);
    }

    /** What depends on the size only. */
    private void size(int w, int h, float[] a, float[] b) {
        width = w;
        height = h;
        float u = w / 960f;
        if (houses != null) houses.recycle();
        painted = null;
        houses = Bitmap.createBitmap(w, Math.max(1, Math.round(h * TALL)), Bitmap.Config.ARGB_8888);
        for (int i = 0; i < STARS; i++) {
            stars[i * 2] = a[i] * w;
            stars[i * 2 + 1] = b[i] * h * .55f;
        }
        // A rowing boat with its rower and a lantern at the bow.
        hull.rewind();
        hull.moveTo(-34 * u, -3 * u);
        hull.lineTo(36 * u, -5 * u);
        hull.quadTo(26 * u, 7 * u, 14 * u, 7 * u);
        hull.lineTo(-20 * u, 7 * u);
        hull.quadTo(-30 * u, 6 * u, -34 * u, -3 * u);
        hull.close();
        hull.addCircle(-5 * u, -23 * u, 3.6f * u, Path.Direction.CW);
        hull.addRoundRect(-9 * u, -19 * u, -1 * u, -2 * u, 3 * u, 3 * u, Path.Direction.CW);
        hull.addRect(29 * u, -13 * u, 30.4f * u, -4 * u, Path.Direction.CW);
    }

    private boolean lit(int window) { return SaverView.pick(window, 61) < now.lit; }

    /** What the time and the weather change. */
    private void minute(int minute, int up, int down, long ms) {
        now = new RiverSky(minute, up, down, code);
        float u = width / 960f, shore = height * SHORE;
        int[] c = now.colours.clone();
        if (colour != 0) for (int i = 0; i < 3; i++) c[i] = Sky.lerpColor(c[i], Sky.lerpColor(0xFF000000, colour, .8f - .55f * now.dark), .3f);
        sky.setShader(new LinearGradient(0, 0, 0, shore, c, new float[] {0, .55f, 1}, Shader.TileMode.CLAMP));
        water.setShader(new LinearGradient(0, shore, 0, height, Sky.lerpColor(c[2], 0xFF0A1620, .45f), Sky.lerpColor(c[0], 0xFF050B12, .6f), Shader.TileMode.CLAMP));
        lamp = filter(colour != 0 ? colour : LIGHT);
        cloud = filter(colour != 0 ? Sky.lerpColor(colour, 0xFFFFFFFF, .5f) : 0xFFE8EEF6);
        sun = filter(colour != 0 ? colour : now.sun > .15f && now.sun < .85f ? 0xFFFFF3D6 : 0xFFFFB066);

        float phase = RiverSky.moon(ms), path = RiverSky.moonPath(minute, up, down, phase), r = 15 * u;
        moonUp = path <= 1 && now.dark > .05f && phase > .03f && phase < .97f;
        moonX = width * (.12f + .76f * path);
        moonY = shore - height * .6f * (float) Math.sin(Math.PI * path);
        if (moonUp) moonShape(phase, r);
        // For most of the day and of the night nothing changes on them, and painting them holds up a frame.
        if (!now.paintsLike(painted)) paintHouses(u);
        painted = now;
    }

    /** The lit half circle and the edge of the shadow; near the equator the moon lies on its back. */
    private void moonShape(float phase, float r) {
        float bulge = (float) Math.cos(2 * Math.PI * phase) * r;   // r is a thin moon, -r a full one
        boolean growing = phase < .5f;
        moon.rewind();
        box.set(-r, -r, r, r);
        moon.addArc(box, -90, 180);
        box.set(-Math.abs(bulge), -r, Math.abs(bulge), r);
        moon.arcTo(box, 90, bulge > 0 ? -180 : 180);
        moon.close();
        android.graphics.Matrix m = new android.graphics.Matrix();
        if (!growing) m.setScale(-1, 1);
        m.postRotate(growing ? 60 : -60);
        m.postTranslate(moonX, moonY);
        moon.transform(m);
    }

    private static PorterDuffColorFilter filter(int colour) { return new PorterDuffColorFilter(colour, PorterDuff.Mode.SRC_IN); }

    /** A wall, roof or window in the light of this hour. */
    int shaded(int c) { return Sky.lerpColor(Sky.lerpColor(c, now.colours[1], .18f + .25f * now.cloud), 0xFF0A0E18, .15f + .67f * now.dark); }

    /** The same, with so much of the air in between. */
    int far(int c, float air) { return Sky.lerpColor(shaded(c), Sky.lerpColor(now.colours[2], 0xFF0A0E18, .55f * now.dark), air); }

    float night() { return Math.min(1, now.lit / .75f); }

    /** The colour of one of a city's many small windows; some are kept, for the glow around them. */
    int pane(int i, float x, float y) {
        if (i % 11 == 0 && windows < WINDOWS) {
            windowX[windows] = x;
            windowY[windows] = height * SHORE - houses.getHeight() + y;
            windowKey[windows++] = i;
        }
        return lit(i) ? Sky.lerpColor(colour != 0 ? colour : LIGHT, 0xFF3A2410, .45f * SaverView.pick(i, 62)) : Sky.lerpColor(shaded(0xFF35506A), 0xFF05070C, .1f);
    }

    private void paintHouses(float u) {
        houses.eraseColor(0);
        Canvas canvas = new Canvas(houses);
        float ground = houses.getHeight(), quay = 9 * u, base = ground - quay, x = 0, whole = 0;
        windows = 0;
        if (town != null) new Skyline(this, canvas, u, base).paint(town);
        for (int i = 0; i < HOUSES; i++) whole += 52 + 34 * SaverView.pick(i, 3);
        float fit = width / whole;
        for (int i = 0; i < HOUSES && town == null; i++) {
            float wide = (52 + 34 * SaverView.pick(i, 3)) * fit;
            if (i == 9) church(canvas, x, wide, base, u);
            else house(canvas, i, x, wide, base, u);
            x += wide;
        }
        paint.setColor(shaded(0xFF8B8375));
        canvas.drawRect(0, base, width, ground, paint);
        paint.setColor(shaded(0xFF5E584E));
        canvas.drawRect(0, base, width, base + 1.6f * u, paint);
        if (town != null) return;
        palm(canvas, width * .245f, base, u, 92);
        palm(canvas, width * .8f, base, u, 78);
    }

    private void house(Canvas canvas, int i, float x, float wide, float base, float u) {
        int floors = 2 + (int) (SaverView.pick(i, 5) * 2.2f), shape = (int) (SaverView.pick(i, 7) * 3);
        float floor = 34 * u, top = base - floors * floor - 8 * u;
        int wall = shaded(WALLS[i % WALLS.length]), trim = shaded(0xFFF1E9D8);
        // The crown: a pointed roof, a curved one, or a plain cornice.
        paint.setColor(shape == 0 ? shaded(0xFFA9573B) : wall);
        roof.rewind();
        roof.moveTo(x, top);
        if (shape == 0) roof.lineTo(x + wide / 2, top - 19 * u);
        else if (shape == 1) roof.cubicTo(x + wide * .3f, top - 2 * u, x + wide * .3f, top - 20 * u, x + wide / 2, top - 20 * u);
        if (shape == 1) roof.cubicTo(x + wide * .7f, top - 20 * u, x + wide * .7f, top - 2 * u, x + wide, top);
        else roof.lineTo(x + wide, top);
        roof.close();
        canvas.drawPath(roof, paint);
        paint.setColor(wall);
        canvas.drawRect(x, top, x + wide, base, paint);
        paint.setColor(trim);
        canvas.drawRect(x, top - 1.5f * u, x + wide, top + 2 * u, paint);
        canvas.drawRect(x, base - floor - 1 * u, x + wide, base - floor + .6f * u, paint);
        canvas.drawRect(x, top, x + 1.4f * u, base, paint);
        int across = Math.max(2, (int) (wide / (21 * u)));
        float each = wide / across, half = 5.2f * u;
        for (int f = 0; f < floors; f++) {
            for (int k = 0; k < across; k++) {
                float cx = x + each * (k + .5f), from = base - f * floor - floor + 7 * u, to = f == 0 ? base : from + 20 * u;
                window(canvas, cx, from, half, to, trim, u);
            }
        }
    }

    private void window(Canvas canvas, float cx, float from, float half, float to, int trim, float u) {
        int k = windows < WINDOWS ? windows++ : WINDOWS - 1;
        windowKey[k] = k;
        windowX[k] = cx;
        windowY[k] = height * SHORE - houses.getHeight() + (from + to) / 2;
        paint.setColor(trim);
        canvas.drawRoundRect(cx - half - 1.3f * u, from - 1.3f * u, cx + half + 1.3f * u, to + 6 * u > houses.getHeight() ? to : to + 1.3f * u, half, half, paint);
        paint.setColor(lit(k) ? Sky.lerpColor(colour != 0 ? colour : LIGHT, 0xFF3A2410, .25f * SaverView.pick(k, 62)) : shaded(0xFF35506A));
        canvas.drawRoundRect(cx - half, from, cx + half, to, half, half, paint);
        canvas.drawRect(cx - half, from + half, cx + half, to, paint);
        paint.setColor(trim);
        canvas.drawRect(cx - .5f * u, from, cx + .5f * u, to, paint);
    }

    private void church(Canvas canvas, float x, float wide, float base, float u) {
        int wall = shaded(0xFFEDE6D6), trim = shaded(0xFFB79A6A);
        float top = base - 96 * u, tower = wide * .3f;
        paint.setColor(wall);
        canvas.drawRect(x, top + 22 * u, x + wide, base, paint);
        roof.rewind();
        roof.moveTo(x + tower, top + 22 * u);
        roof.quadTo(x + wide / 2, top - 14 * u, x + wide - tower, top + 22 * u);
        roof.close();
        canvas.drawPath(roof, paint);
        for (int side = 0; side < 2; side++) {
            float l = side == 0 ? x : x + wide - tower;
            paint.setColor(wall);
            canvas.drawRect(l, top - 14 * u, l + tower, base, paint);
            paint.setColor(trim);
            canvas.drawRect(l, top - 15 * u, l + tower, top - 12 * u, paint);
            canvas.drawRect(l, top + 21 * u, l + tower, top + 23 * u, paint);
            box.set(l + tower * .1f, top - 32 * u, l + tower * .9f, top + 2 * u);
            canvas.drawArc(box, 180, 180, true, paint);
            canvas.drawRect(l + tower / 2 - .6f * u, top - 41 * u, l + tower / 2 + .6f * u, top - 31 * u, paint);
            window(canvas, l + tower / 2, top - 5 * u, 4 * u, top + 12 * u, trim, u);
        }
        window(canvas, x + wide / 2, base - 62 * u, 5 * u, base - 44 * u, trim, u);
        window(canvas, x + wide / 2, base - 27 * u, 7 * u, base, trim, u);
    }

    private void palm(Canvas canvas, float x, float base, float u, float tall) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setColor(shaded(0xFF6B5136));
        paint.setStrokeWidth(3.2f * u);
        roof.rewind();
        roof.moveTo(x, base);
        roof.quadTo(x + 2 * u, base - tall * .5f * u, x + 9 * u, base - tall * u);
        canvas.drawPath(roof, paint);
        paint.setColor(shaded(0xFF3E7A46));
        paint.setStrokeWidth(2.8f * u);
        float cx = x + 9 * u, cy = base - tall * u;
        for (int i = 0; i < 8; i++) {
            float lean = (i - 3.5f) / 3.5f, out = 27 * u * lean;
            roof.rewind();
            roof.moveTo(cx, cy);
            roof.quadTo(cx + out * .55f, cy - 17 * u * (1 - .5f * Math.abs(lean)), cx + out, cy + (3 + 11 * Math.abs(lean)) * u);
            canvas.drawPath(roof, paint);
        }
        paint.setStyle(Paint.Style.FILL);
    }
}
