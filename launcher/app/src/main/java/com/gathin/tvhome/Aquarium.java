package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

/**
 * Local change: the aquarium. The fish, the leaves and the ground are painted once for the size of the view; a frame only
 * puts those pictures in their places (Tank), turned and stretched, which costs a weak TV much less than drawing shapes.
 */
final class Aquarium {
    private static final int PLANTS = 9, LEAVES = 9, RAYS = 6, BUBBLES = 12;
    /** Of each kind: how long, as a share of the longest; how high, as a share of its length; its colours: body, bands and fins. */
    private static final float[] LONG = {.8f, .92f, .74f, .5f, 1}, HIGH = {.3f, .34f, .5f, .24f, .22f};
    private static final int[] BODY = {0xFFFF8A2B, 0xFF2F7BFF, 0xFFFFD84A, 0xFFFF5470, 0xFF9A6BFF},
            BAND = {0xFFFFF6E8, 0xFF12306E, 0xFF2B2A3A, 0xFFFFC2B0, 0xFF5CE0D0}, FIN = {0xFFE0641A, 0xFFFFD23F, 0xFFE8B52C, 0xFFD83A5C, 0xFF6F45D6},
            LEAF = {0xFF2E9E62, 0xFF5BB548, 0xFFB5485E};
    /** Where the body ends and the tail begins, from the middle, and how far the tail goes, in lengths of the fish. */
    private static final float ROOT = -.3f, TAIL = .2f, GROUND = .17f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG), water = new Paint(), picture = new Paint(Paint.FILTER_BITMAP_FLAG),
            glow = new Paint(Paint.FILTER_BITMAP_FLAG), stem = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();
    private final Rect[] bodies = new Rect[Tank.KINDS], tails = new Rect[Tank.KINDS], leaves = new Rect[LEAF.length];
    private final float[] stems = new float[LEAVES * 4];
    private final Bitmap sprite;
    private Bitmap sheet, ground;
    private PorterDuffColorFilter ray;
    private int width, height, colour;
    private Tank tank;

    /** sprite: SaverView's soft light. */
    Aquarium(Bitmap sprite) {
        this.sprite = sprite;
        stem.setStrokeCap(Paint.Cap.ROUND);
    }

    void look(int colour) {
        if (colour != this.colour) width = 0;
        this.colour = colour;
    }

    /** x: from 0 to 1. Before the first frame there is no water to drop it in. */
    void feed(float x) { if (tank != null) tank.drop(x); }

    void draw(Canvas canvas, int w, int h, double seconds) {
        if (w != width || h != height) paint(w, h);
        if (tank == null) tank = new Tank(seconds);
        tank.step(seconds);
        float u = w / 960f;
        canvas.drawRect(0, 0, w, h, water);
        glow.setColorFilter(ray);
        for (int i = 0; i < RAYS; i++) {
            float shine = .13f + .09f * wave(seconds * (.02 + .015 * SaverView.pick(i, 11)) + SaverView.pick(i, 12));
            canvas.save();
            canvas.translate(w * ((i + .3f) / RAYS + .03f * wave(seconds * .008 + SaverView.pick(i, 13))), 0);
            canvas.rotate(16 + 3 * wave(seconds * .006 + i * .2));
            glow.setAlpha(Math.round(255 * shine));
            box.set(-w * (.03f + .04f * SaverView.pick(i, 14)), -h * .55f, w * (.03f + .04f * SaverView.pick(i, 14)), h * .95f);
            canvas.drawBitmap(sprite, null, box, glow);
            canvas.restore();
        }
        for (int i = 0; i < PLANTS; i++) plant(canvas, i, w, h, u, seconds);
        canvas.drawBitmap(ground, 0, h - ground.getHeight(), picture);
        for (int i = 0; i < Tank.FISH; i++) fish(canvas, i, w, h);
        if (tank.food() > 0) {
            paint.setColor(tone(0xFFE8B070));
            for (int j = 0; j < Tank.FOOD; j++) if (tank.food(j)) canvas.drawCircle(tank.foodX(j) * w, tank.foodY(j) * h, 3 * u, paint);
        }
        for (int i = 0; i < BUBBLES; i++) {
            float up = SaverView.turn(seconds * (.05 + .03 * SaverView.pick(i, 15)) + SaverView.pick(i, 16)), r = u * (1.5f + 3.5f * SaverView.pick(i, 17));
            float x = w * (i % 2 == 0 ? .23f : .71f) + 9 * u * wave(seconds * .2 + SaverView.pick(i, 18)) + 14 * u * (SaverView.pick(i, 19) - .5f), y = h * (.9f - .92f * up);
            paint.setColor(0xFFDDF6FF);
            paint.setAlpha(70);
            canvas.drawCircle(x, y, r, paint);
            paint.setAlpha(170);
            canvas.drawCircle(x - r * .35f, y - r * .35f, r * .25f, paint);
        }
    }

    private static float wave(double turns) { return (float) Math.sin(SaverView.turn(turns) * 2 * Math.PI); }

    private void fish(Canvas canvas, int i, int w, int h) {
        int kind = i % Tank.KINDS;
        float whole = 2 * Tank.HALF_X * w * LONG[kind] * Tank.size(i), side = tank.side[i], turned = Math.max(.15f, Math.abs(side));
        canvas.save();
        canvas.translate(tank.x[i] * w, tank.y[i] * h);
        canvas.scale(side < 0 ? -turned : turned, 1);
        canvas.rotate(14 * tank.tilt[i]);
        float swing = .78f + .22f * wave(tank.wag[i]);
        box.set((ROOT - TAIL * swing) * whole, -whole / 4, ROOT * whole, whole / 4);
        canvas.drawBitmap(sheet, tails[kind], box, picture);
        box.set(-whole / 2, -whole / 2, whole / 2, whole / 2);
        canvas.drawBitmap(sheet, bodies[kind], box, picture);
        canvas.restore();
    }

    /** A stalk that leans with the water, more the higher up, with leaves to both sides. */
    private void plant(Canvas canvas, int i, int w, int h, float u, double seconds) {
        // Most of them near the sides, to leave the middle to the fish.
        float at = (i + .5f) / PLANTS * 2 - 1, foot = w * (.5f + .48f * Math.signum(at) * (float) Math.sqrt(Math.abs(at)));
        float tall = h * (.16f + .26f * SaverView.pick(i, 21)) * (.6f + .4f * Math.abs(at)), base = h * .93f, long_ = tall * .24f + 8 * u;
        float px = foot, py = base;
        int kind = i % LEAF.length;
        for (int k = 1; k <= LEAVES; k++) {
            float f = k / (float) LEAVES, x = foot + 26 * u * f * f * wave(seconds * .07 + SaverView.pick(i, 22) - f * .25), y = base - tall * f;
            int s = (k - 1) * 4;
            stems[s] = px;
            stems[s + 1] = py;
            stems[s + 2] = px = x;
            stems[s + 3] = py = y;
        }
        stem.setStrokeWidth(2.4f * u);
        stem.setColor(dark(LEAF[kind]));
        canvas.drawLines(stems, stem);
        for (int k = 1; k <= LEAVES; k++) {
            int s = (k - 1) * 4;
            float size = long_ * (1.15f - .6f * k / LEAVES);
            canvas.save();
            canvas.translate(stems[s + 2], stems[s + 3]);
            canvas.rotate(k == LEAVES ? -90 : (k % 2 == 0 ? -35 : -145) + 7 * wave(seconds * .09 + k * .13 + i * .3));
            box.set(0, -size * .25f, size, size * .25f);
            canvas.drawBitmap(sheet, leaves[kind], box, picture);
            canvas.restore();
        }
    }

    // --- The pictures, once for each size and colour ----------------------------------------------------------

    /** In the owner's single colour everything leans to it, and is still told apart by how light it is. */
    private int tone(int c) { return colour == 0 ? c : Sky.lerpColor(c, colour, .72f); }

    private int dark(int c) { return Sky.lerpColor(tone(c), 0xFF04141F, .45f); }

    private int deep(int c) { return colour == 0 ? c : Sky.lerpColor(c, Sky.lerpColor(0xFF000000, colour, .3f), .75f); }

    private void paint(int w, int h) {
        width = w;
        height = h;
        if (sheet != null) {
            sheet.recycle();
            ground.recycle();
        }
        water.setShader(new LinearGradient(0, 0, 0, h, new int[] {deep(0xFF1B6E93), deep(0xFF0C3B5C), deep(0xFF051A2C)}, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP));
        ray = new PorterDuffColorFilter(colour == 0 ? 0xFFB9F1FF : Sky.lerpColor(colour, 0xFFFFFFFF, .4f), PorterDuff.Mode.SRC_IN);

        int cell = Math.max(8, Math.round(2 * Tank.HALF_X * w)), low = cell / 2;
        sheet = Bitmap.createBitmap(cell * Tank.KINDS, cell + low, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sheet);
        for (int k = 0; k < Tank.KINDS; k++) {
            bodies[k] = new Rect(k * cell, 0, (k + 1) * cell, cell);
            canvas.save();
            canvas.clipRect(bodies[k]);
            canvas.translate((k + .5f) * cell, cell / 2f);
            body(canvas, k, cell);
            canvas.restore();
            int wide = Math.round(cell * TAIL);
            tails[k] = new Rect(k * wide, cell, (k + 1) * wide, cell + low);
            canvas.save();
            canvas.clipRect(tails[k]);
            canvas.translate((k + 1) * wide, cell + low / 2f);
            tail(canvas, k, cell);
            canvas.restore();
        }
        for (int k = 0; k < LEAF.length; k++) {
            int from = Math.round(cell * (1.2f + k));
            leaves[k] = new Rect(from, cell, from + low, cell + low / 2);
            canvas.save();
            canvas.translate(from, cell + low / 4f);
            leaf(canvas, k, low);
            canvas.restore();
        }
        ground = Bitmap.createBitmap(w, Math.max(1, Math.round(h * GROUND)), Bitmap.Config.ARGB_8888);
        ground(new Canvas(ground), w, ground.getHeight(), w / 960f);
    }

    /** Looking to the right, its middle at 0,0 and its nose at half its length. */
    private void body(Canvas canvas, int k, float s) {
        float high = HIGH[k] * s, nose = .49f * s, root = (ROOT - .02f) * s;
        Path fin = new Path(), body = new Path();
        fin.moveTo(.2f * s, -high * .5f);
        fin.cubicTo(.05f * s, -high * 1.05f, -.12f * s, -high * 1.05f, -.24f * s, -high * .9f);
        fin.cubicTo(-.17f * s, -high * .6f, -.17f * s, -high * .4f, -.2f * s, 0);
        fin.cubicTo(-.17f * s, high * .4f, -.15f * s, high * .6f, -.2f * s, high * .85f);
        fin.cubicTo(-.08f * s, high * .95f, .02f * s, high * .8f, .1f * s, high * .5f);
        fin.close();
        paint.setColor(tone(FIN[k]));
        canvas.drawPath(fin, paint);
        body.moveTo(nose, 0);
        body.cubicTo(.3f * s, -high * .98f, -.08f * s, -high * .98f, root, -.035f * s);
        body.lineTo(root, .035f * s);
        body.cubicTo(-.08f * s, high * .98f, .3f * s, high * .98f, nose, 0);
        body.close();
        paint.setShader(new LinearGradient(0, -high * .7f, 0, high * .7f, new int[] {Sky.lerpColor(tone(BODY[k]), 0xFF000000, .22f), tone(BODY[k]),
                Sky.lerpColor(tone(BODY[k]), 0xFFFFFFFF, .45f)}, new float[] {0, .5f, 1}, Shader.TileMode.CLAMP));
        canvas.drawPath(body, paint);
        paint.setShader(null);
        canvas.save();
        canvas.clipPath(body);
        paint.setColor(tone(BAND[k]));
        if (k == 0 || k == 2) {
            for (int i = 0; i < 3; i++) {
                float x = (.17f - .19f * i) * s, wide = (k == 0 ? .05f : .035f) * s;
                box.set(x - wide, -high, x + wide, high);
                canvas.drawOval(box, paint);
            }
        } else if (k == 1) {
            box.set(-.34f * s, -high * .55f, .2f * s, -high * .02f);
            canvas.drawOval(box, paint);
        } else canvas.drawRect(-.4f * s, -high * .16f, .24f * s, high * .06f, paint);
        canvas.restore();
        // The side fin, the eye and the light in it.
        paint.setColor(tone(FIN[k]));
        fin.rewind();
        fin.moveTo(.14f * s, high * .12f);
        fin.quadTo(.02f * s, high * .1f, -.02f * s, high * .5f);
        fin.quadTo(.1f * s, high * .5f, .14f * s, high * .12f);
        canvas.drawPath(fin, paint);
        float ex = .33f * s, ey = -high * .16f, r = .034f * s;
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(ex, ey, r, paint);
        paint.setColor(0xFF10131C);
        canvas.drawCircle(ex + r * .2f, ey, r * .62f, paint);
        paint.setColor(0xFFFFFFFF);
        canvas.drawCircle(ex + r * .4f, ey - r * .25f, r * .2f, paint);
    }

    /** To the left of 0,0. */
    private void tail(Canvas canvas, int k, float s) {
        float wide = TAIL * s, high = Math.min(.24f, HIGH[k] * .6f) * s;
        Path p = new Path();
        p.moveTo(0, -.03f * s);
        p.quadTo(-wide * .5f, -high * .6f, -wide, -high);
        p.quadTo(-wide * .55f, 0, -wide, high);
        p.quadTo(-wide * .5f, high * .6f, 0, .03f * s);
        p.close();
        paint.setColor(tone(FIN[k]));
        canvas.drawPath(p, paint);
    }

    /** From 0,0 to the right. */
    private void leaf(Canvas canvas, int k, float s) {
        Path p = new Path();
        p.moveTo(0, 0);
        p.quadTo(s * .4f, -s * .42f, s * .98f, 0);
        p.quadTo(s * .4f, s * .42f, 0, 0);
        p.close();
        paint.setShader(new LinearGradient(0, 0, s, 0, dark(LEAF[k]), tone(LEAF[k]), Shader.TileMode.CLAMP));
        canvas.drawPath(p, paint);
        paint.setShader(null);
        stem.setColor(dark(LEAF[k]));
        stem.setStrokeWidth(Math.max(1, s * .015f));
        canvas.drawLine(0, 0, s * .8f, 0, stem);
    }

    private void ground(Canvas canvas, int w, int h, float u) {
        for (int i = 0; i < 7; i++) {   // stones behind the sand
            float x = w * (i % 2 == 0 ? .23f : .71f) + 46 * u * (SaverView.pick(i, 31) - .5f) * 3, r = u * (16 + 24 * SaverView.pick(i, 32));
            paint.setColor(Sky.lerpColor(tone(0xFF5B6E7C), 0xFF06202F, .35f + .3f * SaverView.pick(i, 33)));
            box.set(x - r * 1.3f, h * .5f - r * .8f, x + r * 1.3f, h * .5f + r);
            canvas.drawOval(box, paint);
        }
        Path sand = new Path();
        sand.moveTo(0, h);
        sand.lineTo(0, h * .42f);
        sand.cubicTo(w * .2f, h * .2f, w * .3f, h * .7f, w * .52f, h * .55f);
        sand.cubicTo(w * .7f, h * .42f, w * .8f, h * .75f, w, h * .38f);
        sand.lineTo(w, h);
        sand.close();
        paint.setShader(new LinearGradient(0, h * .3f, 0, h, Sky.lerpColor(tone(0xFFB79B6C), 0xFF0B3A55, .35f), Sky.lerpColor(tone(0xFF6E5A3C), 0xFF051A2C, .6f), Shader.TileMode.CLAMP));
        canvas.drawPath(sand, paint);
        paint.setShader(null);
        for (int i = 0; i < 60; i++) {
            paint.setColor(tone(i % 2 == 0 ? 0xFFD9C08F : 0xFF4B4A48));
            paint.setAlpha(90);
            canvas.drawCircle(w * SaverView.pick(i, 34), h * (.72f + .26f * SaverView.pick(i, 35)), u * (.8f + 1.8f * SaverView.pick(i, 36)), paint);
        }
    }
}
