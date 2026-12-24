package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/**
 * Local change: the cities of the "Window on ..." scenes. Each one paints its waterfront into River's picture, once a
 * minute. Distances are in 960ths of the screen's width, x from the left and y up from the quay; nothing goes over 185.
 */
final class Skyline {
    enum Town {
        SAO_PAULO("America/Sao_Paulo"), NEW_YORK("America/New_York"), TORONTO("America/Toronto"), PARIS("Europe/Paris"),
        LONDON("Europe/London"), TOKYO("Asia/Tokyo");

        /** The TV knows this city's name in every language by its time zone. */
        final String zone;

        Town(String zone) { this.zone = zone; }

        String name(java.util.Locale in) {
            String s = android.icu.text.TimeZoneNames.getInstance(in).getExemplarLocationName(zone);
            return s == null || s.isEmpty() ? zone.substring(zone.indexOf('/') + 1).replace('_', ' ') : s;
        }
    }

    private static final int STONE = 0xFFCDBB95, WHITE = 0xFFE9E6DD, GLASS = 0xFF6F8FA8, GREY = 0xFF8D949C, BRICK = 0xFF9C5B45, TREE = 0xFF47734A;
    private final River river;
    private final Canvas canvas;
    private final float u, base;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private int panes, seed;

    Skyline(River river, Canvas canvas, float u, float base) {
        this.river = river;
        this.canvas = canvas;
        this.u = u;
        this.base = base;
    }

    void paint(Town town) {
        switch (town) {
            case SAO_PAULO: saoPaulo(); break;
            case NEW_YORK: newYork(); break;
            case TORONTO: toronto(); break;
            case PARIS: paris(); break;
            case LONDON: london(); break;
            default: tokyo();
        }
    }

    // --- The cities -------------------------------------------------------------------------------------------

    private void saoPaulo() {
        far(0, 960, 50, 105, 0xFFA9A39A);
        blocks(0, 270, 38, 88, 0xFFD6CBB6, 0xFFB8AFA3, 0xFFC9B79C);
        blocks(350, 640, 45, 95, 0xFFCFC4B0, 0xFFA8A7A3, 0xFFE0D8C8);
        blocks(640, 960, 25, 62, 0xFFC4BBAA, 0xFFB3A995, GLASS);
        // The Altino Arantes tower, white and in steps.
        tower(286, 52, 88, WHITE);
        tower(294, 36, 116, WHITE);
        tower(302, 20, 134, WHITE);
        rect(311, 134, 313, 158, dark(GREY));
        // The Itália building, and the Copan with its waves of concrete.
        tower(420, 36, 132, 0xFF6E6A66);
        rect(416, 126, 460, 130, near(0xFF55514D));
        rect(470, 0, 612, 76, near(0xFFDAD2C2));
        for (int y = 6; y < 76; y += 7) {
            rect(470, y, 612, y + 2.6f, near(0xFF9E978A));
            for (int x = 474; x < 608; x += 7) pane(x, y + 3.2f, 4, 2.8f);
        }
        // The museum on its two red frames.
        rect(90, 20, 206, 44, near(0xFF5B6570));
        for (int x = 94; x < 202; x += 6) pane(x, 26, 4, 12);
        for (int x : new int[] {84, 206}) rect(x, 0, x + 7, 52, near(0xFFC2362B));
        rect(84, 46, 213, 52, near(0xFFC2362B));
        // The bridge that hangs from an X.
        int cable = lamp(0xFFE2B33C, .35f), mast = near(0xFFD5D2CB);
        for (int i = 1; i <= 11; i++) {
            float y = 72 + i * 6;
            line(.7f, cable, 768 + i * .6f, y, 768 - i * 13, 24);
            line(.7f, cable, 812 - i * .6f, y, 812 + i * 12, 24);
            line(.7f, cable, 768 + i * .6f, y, 790 + i * 11, 30);
        }
        line(6, mast, 762, 0, 806, 150);
        line(6, mast, 818, 0, 774, 150);
        rect(620, 20, 960, 25, near(0xFFB9B4AA));
        rect(620, 30, 960, 33, near(0xFFB9B4AA));
        trees(0, 84, 9, TREE);
        trees(620, 960, 7, TREE);
    }

    private void newYork() {
        far(0, 960, 70, 135, 0xFF8D97A3);
        blocks(0, 240, 55, 110, 0xFF9B7F6B, GREY, 0xFFB7A58C);
        blocks(285, 412, 50, 105, GLASS, 0xFFA8927C, GREY);
        blocks(478, 665, 45, 112, 0xFFB09C84, GLASS, 0xFF7E868F);
        blocks(725, 960, 28, 70, BRICK, 0xFFA8927C, GREY);
        // Chrysler: a crown of arches and a needle.
        tower(246, 32, 116, 0xFFC9C4BA);
        int steel = lamp(0xFFD9DEE3, .5f);
        for (int i = 0; i < 4; i++) arch(262, 114 + i * 8, 14 - i * 3, 16, i % 2 == 0 ? steel : near(0xFF9AA3AB));
        polygon(steel, 259.5f, 142, 262, 170, 264.5f, 142);
        // Empire State.
        tower(418, 56, 78, 0xFFC7B99F);
        tower(426, 40, 122, 0xFFC7B99F);
        tower(434, 24, 138, 0xFFD2C6AF);
        rect(441, 138, 451, 152, lamp(WHITE, .6f));
        rect(445, 152, 447, 182, near(GREY));
        // One World Trade Center.
        polygon(near(0xFF7FA3BD), 676, 0, 716, 0, 709, 160, 683, 160);
        polygon(near(0xFF9DBBD0), 688, 0, 704, 0, 696, 160);
        for (int y = 8; y < 152; y += 7) for (int x = 686; x < 707; x += 6) pane(x, y, 3, 2.6f);
        rect(695, 160, 697, 184, near(WHITE));
        // The Brooklyn Bridge.
        int stone = near(0xFFA58E72), rope = near(0xFF6C6458);
        for (int x : new int[] {790, 910}) {
            rect(x, 0, x + 26, 66, stone);
            rect(x - 2, 66, x + 28, 70, stone);
            for (int k = 0; k < 2; k++) {
                rect(x + 5 + k * 10, 30, x + 11 + k * 10, 48, dark(0xFF5B5044));
                arch(x + 8 + k * 10, 48, 3, 7, dark(0xFF5B5044));
            }
        }
        sag(816, 910, 68, 32, rope);
        sag(696, 790, 68, 30, rope);
        rect(716, 24, 960, 29, near(0xFF7D6F5E));
    }

    private void toronto() {
        far(0, 960, 45, 98, 0xFF8FA1B0);
        blocks(0, 200, 45, 92, GLASS, 0xFF8BA7B8, GREY);
        blocks(200, 385, 40, 84, 0xFF9DB6C4, GLASS, 0xFFB5BDC2);
        blocks(790, 960, 34, 80, 0xFF88A5B5, GLASS, 0xFFB4A48F);
        // The banks: black, white, red and gold.
        tower(610, 34, 108, 0xFF33383E);
        tower(648, 32, 132, WHITE);
        tower(684, 30, 122, 0xFF9E4238);
        tower(718, 32, 96, 0xFFC79B45);
        tower(754, 34, 104, 0xFF33383E);
        // The stadium's white roof.
        rect(462, 0, 602, 22, near(0xFFB9BDBE));
        for (int x = 468; x < 598; x += 8) pane(x, 8, 5, 6);
        path.rewind();
        path.moveTo(462 * u, base - 22 * u);
        path.quadTo(532 * u, base - 66 * u, 602 * u, base - 22 * u);
        path.close();
        fill(near(0xFFE4E8EA));
        line(1, near(0xFFB3BBC0), 490, 33, 574, 33);
        // The CN Tower.
        int shaft = near(0xFFC4C2BC);
        polygon(shaft, 412, 0, 438, 0, 428, 120, 422, 120);
        polygon(near(0xFFA9A7A2), 425, 0, 438, 0, 428, 120, 425, 120);
        polygon(near(0xFFD9D7D1), 415, 116, 435, 116, 439, 122, 435, 129, 415, 129, 411, 122);
        rect(412, 121, 438, 124, lamp(0xFFD9433B, .8f));
        rect(423.4f, 129, 426.6f, 150, shaft);
        rect(421, 148, 429, 152, near(0xFFD9D7D1));
        polygon(near(WHITE), 424, 152, 426, 152, 425.3f, 184, 424.7f, 184);
        trees(0, 400, 7, TREE);
        trees(612, 960, 8, TREE);
    }

    private void paris() {
        far(0, 960, 34, 62, 0xFFB9B2A6);
        // Sacré-Coeur on its hill.
        polygon(hazy(0xFF7C8F72), 110, 0, 190, 62, 262, 66, 350, 0);
        int white = hazy(0xFFF6F2E8);
        rect(196, 60, 256, 82, white);
        dome(226, 82, 13, 30, white);
        dome(203, 80, 6, 15, white);
        dome(249, 80, 6, 15, white);
        eiffel(655, 184, 42, near(0xFF8A6B4C), true);
        for (float x = 0, i = 0; x < 960; i++) {
            float wide = 58 + 26 * SaverView.pick((int) i, 3), to = Math.min(960, x + wide);
            if (to > 590 && x < 720) {
                x = 720;
                continue;
            }
            mansion(x, to, 4 + (int) (SaverView.pick((int) i, 5) * 1.9f), i % 3 == 0 ? 0xFFE2D5BA : i % 3 == 1 ? 0xFFD9CBB0 : 0xFFE9DFC9);
            x = to;
        }
        trees(560, 740, 12, TREE);
    }

    /** One of the long stone houses: tall windows, balconies and a roof of grey zinc with chimneys. */
    private void mansion(float x, float to, int floors, int wall) {
        float top = floors * 13 + 4;
        rect(x, 0, to, top, near(wall));
        polygon(near(0xFF6B7480), x, top, to, top, to - 4, top + 13, x + 4, top + 13);
        for (float c = x + 8; c < to - 8; c += 22) rect(c, top + 13, c + 6, top + 18, near(0xFFA8745A));
        int across = Math.max(3, (int) ((to - x) / 10));
        float each = (to - x) / across;
        for (int k = 0; k < across; k++) {
            float cx = x + each * (k + .5f);
            for (int f = 0; f < floors; f++) pane(cx - 1.9f, f * 13 + 3, 3.8f, f == 0 ? 9 : 7.6f);
            pane(cx - 1.6f, top + 3, 3.2f, 5);
        }
        for (int f = 1; f < floors; f += 2) rect(x, f * 13 + .8f, to, f * 13 + 2, dark(0xFF6A6258));
        rect(x, 0, x + .9f, top, dark(0xFFA79C86));
    }

    private void london() {
        far(0, 960, 34, 68, 0xFF9AA0A8);
        // The Shard, the Gherkin and their neighbours.
        polygon(hazy(0xFF9FB9CB), 846, 0, 902, 0, 877, 168, 871, 168);
        for (int y = 8; y < 130; y += 8) for (float x = 857 + y * .11f; x < 890 - y * .11f; x += 6) pane(x, y, 2.6f, 2.6f);
        path.rewind();
        path.moveTo(752 * u, base);
        path.cubicTo(742 * u, base - 50 * u, 752 * u, base - 92 * u, 771 * u, base - 104 * u);
        path.cubicTo(790 * u, base - 92 * u, 800 * u, base - 50 * u, 790 * u, base);
        path.close();
        fill(hazy(0xFF5F8390));
        for (int i = 0; i < 6; i++) line(.8f, hazy(0xFFBBD0D6), 749, 8 + i * 14, 793, 26 + i * 14);
        tower(704, 34, 88, GLASS);
        tower(806, 32, 78, 0xFF7E93A3);
        blocks(226, 300, 28, 46, BRICK, 0xFFC9BBA0, 0xFF8E6A55);
        blocks(604, 960, 26, 52, BRICK, 0xFFD3C7AF, 0xFF8E6A55);
        // Parliament, with its row of pinnacles, and the great clock.
        int stone = near(0xFFC9AD76), shadow = dark(0xFF8E7748), slate = near(0xFF59636B);
        rect(318, 0, 566, 42, stone);
        for (int x = 320; x < 566; x += 12) {
            polygon(stone, x, 42, x + 4, 42, x + 2, 55);
            rect(x, 0, x + 1.4f, 42, shadow);
            for (int y = 6; y < 38; y += 11) pane(x + 4, y, 5, 7);
        }
        tower(300, 28, 92, 0xFFC9AD76);
        for (int x : new int[] {300, 324}) polygon(stone, x, 92, x + 4, 92, x + 2, 108);
        rect(313, 92, 315, 116, slate);
        polygon(slate, 430, 42, 454, 42, 442, 92);
        rect(566, 0, 590, 112, stone);
        for (int x = 570; x < 590; x += 5) rect(x, 4, x + 1, 90, shadow);
        rect(563, 92, 593, 116, stone);
        polygon(slate, 564, 116, 592, 116, 583, 134, 573, 134);
        rect(574, 134, 582, 140, lamp(STONE, .9f));
        polygon(slate, 572, 140, 584, 140, 578, 162);
        circle(578, 104, 9.6f, dark(0xFF3B3426));
        circle(578, 104, 8.2f, lamp(0xFFF7F1DD, .9f));
        line(1.1f, 0xFF1B1812, 578, 104, 578, 110.5f);
        line(1.1f, 0xFF1B1812, 578, 104, 582.5f, 102);
        // The Eye.
        int rim = lamp(0xFFE8EDF1, .45f);
        line(3, near(WHITE), 122, 92, 96, 0);
        line(3, near(WHITE), 122, 92, 148, 0);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(rim);
        paint.setStrokeWidth(2.2f * u);
        canvas.drawCircle(122 * u, base - 94 * u, 78 * u, paint);
        paint.setStrokeWidth(.5f * u);
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14;
            float x = (float) Math.cos(a), y = (float) Math.sin(a);
            canvas.drawLine(122 * u, base - 94 * u, (122 + 78 * x) * u, base - (94 + 78 * y) * u, paint);
        }
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < 28; i++) {
            double a = i * Math.PI / 14;
            circle(122 + 82 * (float) Math.cos(a), 94 + 82 * (float) Math.sin(a), 2.5f, lamp(0xFFBFD6E6, .7f));
        }
        circle(122, 94, 4, near(WHITE));
        trees(20, 226, 8, TREE);
    }

    private void tokyo() {
        // Mount Fuji, far behind everything.
        polygon(river.far(0xFF4F6388, .3f), 560, 0, 700, 92, 742, 118, 776, 118, 820, 92, 960, 6, 960, 0);
        polygon(river.far(0xFFF4F6FA, .2f), 700, 92, 742, 118, 776, 118, 820, 92, 800, 97, 786, 88, 768, 99, 750, 88, 734, 98, 718, 88);
        far(0, 960, 40, 84, 0xFF97A0AC);
        blocks(180, 290, 40, 82, 0xFFB6BBC0, GLASS, 0xFFCFC9BE);
        blocks(375, 580, 42, 98, GLASS, 0xFFC4C6C6, 0xFF8C98A5);
        blocks(640, 960, 30, 74, 0xFFC9C3B8, GLASS, 0xFFA3AAB2);
        // The red and white tower.
        eiffel(332, 176, 34, lamp(0xFFD9482B, .45f), false);
        for (float[] b : new float[][] {{104, 114, 5.2f}, {128, 136, 3.6f}, {150, 157, 2.4f}}) rect(332 - b[2], b[0], 332 + b[2], b[1], near(WHITE));
        rect(319, 66, 345, 76, near(WHITE));
        for (int x = 321; x < 343; x += 5) pane(x, 69, 3.4f, 4);
        // The Skytree.
        polygon(lamp(0xFFC8D3DE, .3f), 598, 0, 622, 0, 614, 138, 606, 138);
        for (int y = 4; y < 116; y += 12) {
            float half = 12 - y * .055f, next = 12 - (y + 12) * .055f;
            line(.8f, near(0xFF8494A5), 610 - half, y, 610 + next, y + 12);
            line(.8f, near(0xFF8494A5), 610 + half, y, 610 - next, y + 12);
        }
        polygon(near(0xFFDDE5EC), 602, 116, 618, 116, 622, 126, 598, 126);
        polygon(near(0xFFDDE5EC), 604, 138, 616, 138, 618, 144, 602, 144);
        rect(599, 121, 621, 123.5f, lamp(0xFF9FC6FF, .9f));
        rect(608.6f, 144, 611.4f, 184, near(WHITE));
        // A pagoda of five roofs.
        int wood = near(0xFFB5432F), tiles = near(0xFF3F4A50);
        for (int i = 0; i < 5; i++) {
            float y = i * 17, half = 21 - i * 2.4f;
            rect(100 - half, y, 100 + half, y + 11, wood);
            for (float x = 100 - half + 3; x < 100 + half - 4; x += 7) pane(x, y + 2, 4, 6);
            path.rewind();
            path.moveTo((100 - half - 13) * u, base - (y + 12) * u);
            path.quadTo((100 - half) * u, base - (y + 12) * u, (100 - half + 5) * u, base - (y + 19) * u);
            path.lineTo((100 + half - 5) * u, base - (y + 19) * u);
            path.quadTo((100 + half) * u, base - (y + 12) * u, (100 + half + 13) * u, base - (y + 12) * u);
            path.close();
            fill(tiles);
        }
        rect(99.2f, 85, 100.8f, 108, near(0xFFC79B45));
        trees(0, 78, 15, 0xFFE9A9BE);
        trees(128, 300, 13, 0xFFE9A9BE);
        trees(640, 960, 11, 0xFFE3B3C6);
    }

    // --- What they are made of --------------------------------------------------------------------------------

    private int near(int colour) { return river.shaded(colour); }

    private int dark(int colour) { return Sky.lerpColor(near(colour), 0xFF05070C, .25f); }

    private int hazy(int colour) { return river.far(colour, .3f); }

    /** Lit by its own lamps at night, by so much. */
    private int lamp(int colour, float share) { return Sky.lerpColor(near(colour), colour, share * river.night()); }

    private void fill(int colour) {
        paint.setColor(colour);
        canvas.drawPath(path, paint);
    }

    private void rect(float x, float y, float to, float top, int colour) {
        paint.setColor(colour);
        canvas.drawRect(x * u, base - top * u, to * u, base - y * u, paint);
    }

    private void circle(float x, float y, float r, int colour) {
        paint.setColor(colour);
        canvas.drawCircle(x * u, base - y * u, r * u, paint);
    }

    private void line(float wide, int colour, float x, float y, float to, float top) {
        paint.setColor(colour);
        paint.setStrokeWidth(wide * u);
        canvas.drawLine(x * u, base - y * u, to * u, base - top * u, paint);
    }

    private void polygon(int colour, float... at) {
        path.rewind();
        path.moveTo(at[0] * u, base - at[1] * u);
        for (int i = 2; i < at.length; i += 2) path.lineTo(at[i] * u, base - at[i + 1] * u);
        path.close();
        fill(colour);
    }

    /** A half circle standing on y, stretched to the height. */
    private void arch(float x, float y, float half, float high, int colour) {
        path.rewind();
        path.moveTo((x - half) * u, base - y * u);
        path.cubicTo((x - half) * u, base - (y + high * 1.3f) * u, (x + half) * u, base - (y + high * 1.3f) * u, (x + half) * u, base - y * u);
        path.close();
        fill(colour);
    }

    private void dome(float x, float y, float half, float high, int colour) {
        arch(x, y, half, high, colour);
        rect(x - .8f, y + high * .9f, x + .8f, y + high + 6, colour);
    }

    /** A cable between two towers with the ropes that hold the deck. */
    private void sag(float x, float to, float top, float low, int colour) {
        float px = x, py = top;
        for (int i = 1; i <= 16; i++) {
            float at = i / 16f, away = 2 * at - 1, cx = x + (to - x) * at, cy = low + (top - low) * away * away;
            line(1.3f, colour, px, py, cx, cy);
            line(.5f, colour, cx, cy, cx, 28);
            px = cx;
            py = cy;
        }
    }

    /** An iron tower on four curved legs. */
    private void eiffel(float x, float high, float half, int iron, boolean lit) {
        int colour = lit ? Sky.lerpColor(iron, 0xFFFFC56B, .8f * river.night()) : iron;
        path.rewind();
        path.setFillType(Path.FillType.EVEN_ODD);
        path.moveTo((x - half) * u, base);
        path.quadTo((x - half * .3f) * u, base - high * .34f * u, (x - 1) * u, base - high * .93f * u);
        path.lineTo((x + 1) * u, base - high * .93f * u);
        path.quadTo((x + half * .3f) * u, base - high * .34f * u, (x + half) * u, base);
        path.close();
        path.moveTo((x - half * .62f) * u, base);
        path.quadTo(x * u, base - high * .36f * u, (x + half * .62f) * u, base);
        path.close();
        path.moveTo((x - half * .24f) * u, base - high * .235f * u);
        path.lineTo(x * u, base - high * .4f * u);
        path.lineTo((x + half * .24f) * u, base - high * .235f * u);
        path.close();
        fill(colour);
        path.setFillType(Path.FillType.WINDING);
        int brace = Sky.lerpColor(colour, 0xFF05070C, .3f);
        for (int i = 0; i < 9; i++) {
            float y = high * (.44f + i * .05f), w = half * (.17f - i * .015f);
            line(.6f, brace, x - w, y, x + w * .9f, y + high * .05f);
            line(.6f, brace, x + w, y, x - w * .9f, y + high * .05f);
        }
        rect(x - half * .62f, high * .2f, x + half * .62f, high * .225f, colour);
        rect(x - half * .34f, high * .4f, x + half * .34f, high * .42f, colour);
        rect(x - 3, high * .9f, x + 3, high * .93f, colour);
        rect(x - .7f, high * .93f, x + .7f, high, colour);
    }

    private void pane(float x, float y, float wide, float high) {
        paint.setColor(river.pane(panes++, (x + wide / 2) * u, base - (y + high / 2) * u));
        canvas.drawRect(x * u, base - (y + high) * u, (x + wide) * u, base - y * u, paint);
    }

    private void tower(float x, float wide, float high, int wall) {
        rect(x, 0, x + wide, high, near(wall));
        rect(x + wide * .72f, 0, x + wide, high, Sky.lerpColor(near(wall), 0xFF05070C, .14f));
        int across = Math.max(2, (int) (wide / 5.6f));
        float each = wide / across;
        for (float y = 5; y < high - 6; y += 7.4f) for (int k = 0; k < across; k++) pane(x + each * (k + .5f) - 1.4f, y, 2.8f, 3.8f);
    }

    /** A row of buildings of these heights and walls. */
    private void blocks(float x, float to, float low, float high, int... walls) {
        while (x < to) {
            int i = seed++;
            float wide = 20 + 20 * SaverView.pick(i, 11), tall = low + (high - low) * SaverView.pick(i, 13);
            if (to - x - wide < 18) wide = to - x;
            tower(x, wide, tall, walls[i % walls.length]);
            if (SaverView.pick(i, 17) > .6f) rect(x + wide * .3f, tall, x + wide * .6f, tall + 5, dark(walls[i % walls.length]));
            x += wide;
        }
    }

    /** The ones behind, without windows, half lost in the air. */
    private void far(float x, float to, float low, float high, int wall) {
        while (x < to) {
            int i = seed++;
            float wide = 16 + 26 * SaverView.pick(i, 19);
            rect(x, 0, Math.min(to, x + wide), low + (high - low) * SaverView.pick(i, 23), river.far(wall, .42f + .16f * SaverView.pick(i, 29)));
            x += wide;
        }
    }

    private void trees(float x, float to, float high, int leaves) {
        for (; x < to; x += high * .8f) {
            int i = seed++;
            float r = high * (.45f + .2f * SaverView.pick(i, 31));
            circle(Math.min(to, x + r), high * .5f, r, Sky.lerpColor(near(leaves), 0xFF05070C, .22f * SaverView.pick(i, 37)));
        }
    }
}
