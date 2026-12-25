package com.gathin.tvhome;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.ByteArrayInputStream;

public class PhotoFitTest {
    /** Where a point of the file goes on the screen. */
    private static float[] at(float[] m, float x, float y) { return new float[] {m[0] * x + m[1] * y + m[2], m[3] * x + m[4] * y + m[5]}; }

    private static void goes(float[] m, float x, float y, float toX, float toY) { assertArrayEquals(new float[] {toX, toY}, at(m, x, y), .01f); }

    @Test public void everyOrientationComesOutUpright() {
        // Whole on the screen: 1440 x 1080 lying, 810 x 1080 standing.
        float l = 240, r = 1680, sl = 555, sr = 1365, b = 1080;
        // For each orientation, where the file's first corner and the one at the end of its first line must be seen.
        float[][] seen = {{l, 0, r, 0}, {r, 0, l, 0}, {r, b, l, b}, {l, b, r, b}, {sl, 0, sl, b}, {sr, 0, sr, b}, {sr, b, sr, 0}, {sl, b, sl, 0}};
        for (int o = 1; o <= 8; o++) {
            boolean turned = PhotoFit.turned(o);
            assertEquals(o >= 5, turned);
            float[] place = turned ? PhotoFit.place(3000, 4000, false) : PhotoFit.place(4000, 3000, false);
            float[] m = PhotoFit.upright(4000, 3000, o, place), want = seen[o - 1];
            goes(m, 0, 0, want[0], want[1]);
            goes(m, 4000, 0, want[2], want[3]);
            // And the opposite corner is opposite.
            goes(m, 4000, 3000, (turned ? sl + sr : l + r) - want[0], b - want[1]);
        }
        assertFalse(PhotoFit.turned(0));   // unknown
        goes(PhotoFit.upright(4000, 3000, 0, PhotoFit.place(4000, 3000, false)), 0, 0, l, 0);
    }

    @Test public void onlyShapesCloseToTheScreenFillIt() {
        assertTrue(PhotoFit.fills(1920, 1080));
        assertTrue(PhotoFit.fills(4000, 3000));
        assertTrue(PhotoFit.fills(6000, 4000));
        assertTrue(PhotoFit.fills(2400, 1080));
        assertFalse(PhotoFit.fills(3000, 4000));
        assertFalse(PhotoFit.fills(1080, 1920));
        assertFalse(PhotoFit.fills(3000, 3000));
        assertFalse(PhotoFit.fills(12000, 3000));
    }

    @Test public void fillingCoversTheScreenAndCutsLessAtTheTop() {
        assertArrayEquals(new float[] {0, -120, 1920, 1440}, PhotoFit.place(4000, 3000, true), .01f);
        assertArrayEquals(new float[] {-240, 0, 2400, 1080}, PhotoFit.place(2400, 1080, true), .01f);
        assertArrayEquals(new float[] {656.25f, 0, 607.5f, 1080}, PhotoFit.place(1080, 1920, false), .01f);
        assertArrayEquals(new float[] {0, 300, 1920, 480}, PhotoFit.place(12000, 3000, false), .01f);
    }

    @Test public void phonePhotosOpenCloseToTheSizeTheyWillHave() {
        assertEquals(2, PhotoFit.sample(4000, 3000, 1920));
        assertEquals(4, PhotoFit.sample(8064, 6048, 1920));
        assertEquals(4, PhotoFit.sample(12000, 9000, 1920));
        assertEquals(1, PhotoFit.sample(1920, 1080, 1920));
        assertEquals(1, PhotoFit.sample(640, 480, 1920));
        // A TV with 1 GB never has more than a 4K picture open.
        for (int w = 100; w < 14000; w += 137) for (int h = 100; h < 14000; h += 171) {
            float wanted = PhotoFit.place(w, h, PhotoFit.fills(w, h))[2];
            int s = PhotoFit.sample(w, h, wanted);
            assertTrue(w + "x" + h, WallpaperSize.accepted(w / s, h / s));
            if (s > 1 && (long) (w / (s / 2)) * (h / (s / 2)) <= WallpaperSize.MAX_PIXELS) assertTrue(w + "x" + h, w / s >= wanted * .9f - 1);
        }
    }

    @Test public void whatIsTooBigIsNotOpened() {
        assertTrue(PhotoFit.opens(12000, 9000, true));
        assertFalse(PhotoFit.opens(12000, 9000, false));
        assertTrue(PhotoFit.opens(5712, 4284, false));
        assertFalse(PhotoFit.opens(16320, 12240, true));
        assertFalse(PhotoFit.opens(65535, 65535, true));
        assertFalse(PhotoFit.opens(-1, -1, true));
        assertFalse(PhotoFit.opens(0, 100, true));
    }

    private static boolean strips(int... bytes) {
        byte[] b = new byte[bytes.length];
        for (int i = 0; i < b.length; i++) b[i] = (byte) bytes[i];
        return PhotoFit.strips(new ByteArrayInputStream(b));
    }

    @Test public void plainJpegsAreToldFromTheOnesWrittenInPasses() {
        // Start, a block of the camera's with something like a mark inside, a table, and the kind of picture.
        assertTrue(strips(0xFF, 0xD8, 0xFF, 0xE1, 0, 6, 0xFF, 0xC2, 1, 2, 0xFF, 0xFF, 0xC4, 0, 3, 9, 0xFF, 0xC0, 0, 11));
        assertFalse(strips(0xFF, 0xD8, 0xFF, 0xE1, 0, 6, 0xFF, 0xC0, 1, 2, 0xFF, 0xC4, 0, 3, 9, 0xFF, 0xC2, 0, 11));
        assertFalse(strips(0xFF, 0xD8, 0xFF, 0xE1, 0xFF, 0xFF, 1, 2));   // cut
        assertFalse(strips(0x89, 'P', 'N', 'G', 0xFF, 0xC0));
        assertFalse(strips());
    }
}
