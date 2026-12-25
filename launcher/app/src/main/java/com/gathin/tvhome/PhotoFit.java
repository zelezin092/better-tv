package com.gathin.tvhome;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorSpace;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.ExifInterface;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Local change: a photo made ready for the screen once, when it arrives (Photos): upright, in the screen's size and colours. One
 * that is close to the shape of the TV fills the screen; an upright, square or very wide one is shown whole, over a blurred copy of itself.
 */
final class PhotoFit {
    static final int WIDTH = 1920, HEIGHT = 1080;
    /**
     * Pixels of the original. A plain JPEG opens in strips, already smaller, so even a phone's 108 million are fine; the other
     * kinds (progressive JPEG, HEIC, WebP) may be whole in memory at some moment, and a TV with 1 GB has room for 25.
     */
    static final long MOST_IN_STRIPS = 110_000_000L, MOST = 25_000_000L;
    /** The least of the photo that may be left on screen when it fills it: 4:3 keeps 75%, a square one would keep 56%. */
    private static final float SHOWN = .72f;
    /** Of what is cut from top and bottom, the part that comes off the top: faces are up there. */
    private static final float TOP = 1 / 3f;
    private static final int QUALITY = 90;
    /** Over the blurred copy. */
    private static final int DARK = 0x80000000;

    private PhotoFit() { }

    static boolean opens(int width, int height, boolean strips) {
        return width > 0 && height > 0 && (long) width * height <= (strips ? MOST_IN_STRIPS : MOST);
    }

    static boolean fills(int width, int height) {
        float shape = width / (float) height, screen = WIDTH / (float) HEIGHT;
        return Math.min(shape, screen) / Math.max(shape, screen) >= SHOWN;
    }

    /** {left, top, width, height} on the screen of an upright photo, past the edges when it covers it all. */
    static float[] place(int width, int height, boolean cover) {
        float across = WIDTH / (float) width, down = HEIGHT / (float) height;
        float scale = cover ? Math.max(across, down) : Math.min(across, down), w = width * scale, h = height * scale;
        return new float[] {(WIDTH - w) / 2, (HEIGHT - h) * (cover ? TOP : .5f), w, h};
    }

    /** A power of two for a photo to be opened close to the size it will have, and never with more pixels than a 4K picture. */
    static int sample(int width, int height, float wanted) {
        int sample = 1;
        while (width / (sample * 2) >= wanted * .9f || (long) (width / sample) * (height / sample) > WallpaperSize.MAX_PIXELS) sample *= 2;
        return sample;
    }

    /** Whether the camera wrote it lying on its side (EXIF orientation). */
    static boolean turned(int orientation) { return orientation >= 5 && orientation <= 8; }

    /** Android's Matrix for the pixels as they are in the file: upright, in that place. */
    static float[] upright(int width, int height, int orientation, float[] place) {
        boolean turned = turned(orientation);
        float across = place[2] / (turned ? height : width), down = place[3] / (turned ? width : height);
        // From the file's x and y to the upright ones.
        float xx = 0, xy = 0, x = 0, yx = 0, yy = 0, y = 0;
        switch (orientation) {
            case 2: xx = -1; x = width; yy = 1; break;
            case 3: xx = -1; x = width; yy = -1; y = height; break;
            case 4: xx = 1; yy = -1; y = height; break;
            case 5: xy = 1; yx = 1; break;
            case 6: xy = -1; x = height; yx = 1; break;
            case 7: xy = -1; x = height; yx = -1; y = width; break;
            case 8: xy = 1; yx = -1; y = width; break;
            default: xx = 1; yy = 1;
        }
        return new float[] {xx * across, xy * across, x * across + place[0], yx * down, yy * down, y * down + place[1], 0, 0, 1};
    }

    /** Whether it is a JPEG written from top to bottom, and not in passes over the whole picture (progressive). */
    static boolean strips(InputStream from) {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(from))) {
            if (in.readUnsignedShort() != 0xFFD8) return false;
            while (in.readUnsignedByte() == 0xFF) {
                int mark = in.readUnsignedByte();
                while (mark == 0xFF) mark = in.readUnsignedByte();
                if (mark == 0xC0 || mark == 0xC1) return true;
                if (mark == 0xDA || mark == 0xD9 || mark >= 0xC2 && mark <= 0xCF && mark != 0xC4 && mark != 0xC8 && mark != 0xCC) return false;
                for (int left = in.readUnsignedShort() - 2; left > 0; left--) in.readByte();
            }
        } catch (IOException e) {
            // It ends before saying: not one to take chances with.
        }
        return false;
    }

    static void make(File from, OutputStream to) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(from.getPath(), o);
        if (!opens(o.outWidth, o.outHeight, strips(new FileInputStream(from)))) throw new IOException("not a photo for this TV");
        int orientation = orientation(from);
        boolean turned = turned(orientation), fills = turned ? fills(o.outHeight, o.outWidth) : fills(o.outWidth, o.outHeight);
        float[] wanted = turned ? place(o.outHeight, o.outWidth, fills) : place(o.outWidth, o.outHeight, fills);
        o.inSampleSize = sample(o.outWidth, o.outHeight, turned ? wanted[3] : wanted[2]);
        o.inJustDecodeBounds = false;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        o.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
        Bitmap photo = BitmapFactory.decodeFile(from.getPath(), o), screen = null;
        if (photo == null) throw new IOException("the photo does not open");
        try {
            screen = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(screen);
            canvas.drawColor(0xFF000000);   // for what is see-through in a PNG
            if (!fills) blurred(photo, orientation, canvas);
            canvas.drawBitmap(photo, matrix(photo, orientation, fills), new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG));
            if (!screen.compress(Bitmap.CompressFormat.JPEG, QUALITY, to)) throw new IOException("the photo cannot be saved");
        } finally {
            photo.recycle();
            if (screen != null) screen.recycle();
        }
    }

    private static Matrix matrix(Bitmap photo, int orientation, boolean cover) {
        int w = photo.getWidth(), h = photo.getHeight();
        Matrix m = new Matrix();
        m.setValues(upright(w, h, orientation, turned(orientation) ? place(h, w, cover) : place(w, h, cover)));
        return m;
    }

    /** Made very small and big again, by halves and doubles: soft without a filter of its own. */
    private static void blurred(Bitmap photo, int orientation, Canvas canvas) {
        Bitmap b = Bitmap.createBitmap(WIDTH / 4, HEIGHT / 4, Bitmap.Config.ARGB_8888);
        Canvas small = new Canvas(b);
        Paint soft = new Paint(Paint.FILTER_BITMAP_FLAG);
        small.scale(.25f, .25f);
        small.drawBitmap(photo, matrix(photo, orientation, true), soft);
        for (int part : new int[] {8, 16, 32, 64, 32, 16, 8, 4}) {
            Bitmap next = Bitmap.createScaledBitmap(b, WIDTH / part, HEIGHT / part, true);
            b.recycle();
            b = next;
        }
        canvas.drawBitmap(b, null, new android.graphics.Rect(0, 0, WIDTH, HEIGHT), soft);
        canvas.drawColor(DARK);
        b.recycle();
    }

    private static int orientation(File from) {
        try {
            return new ExifInterface(from.getPath()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException | RuntimeException e) {
            return ExifInterface.ORIENTATION_NORMAL;   // a PNG has none
        }
    }
}
