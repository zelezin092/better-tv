package com.gathin.tvhome;

import android.annotation.TargetApi;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorSpace;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.media.ExifInterface;
import android.os.Build;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Local change: a photo made ready for the screen once, when it arrives (Photos): upright, in the screen's size and colours. One
 * that is close to the shape of the TV fills the screen; an upright, square or very wide one is shown whole, over a blurred copy of itself.
 */
final class PhotoFit {
    static final int WIDTH = 1920, HEIGHT = 1080;
    /**
     * With the most pixels an original may have. A plain JPEG opens in strips, already smaller, so even a phone's 108 million are
     * fine. One in passes (progressive, or a colour at a time) is kept whole while it opens, in up to 6 bytes a pixel. The other
     * kinds may be whole in memory at some moment, in 4 bytes, and a TV with 1 GB has room for 25 million.
     */
    enum Kind {
        STRIPS(110_000_000L), PASSES(16_500_000L), HEIC(25_000_000L), OTHER(25_000_000L);

        final long most;

        Kind(long most) { this.most = most; }
    }

    /** The least of the photo that may be left on screen when it fills it: 4:3 keeps 75%, a square one would keep 56%. */
    private static final float SHOWN = .72f;
    /** Of what is cut from top and bottom, the part that comes off the top: faces are up there. */
    private static final float TOP = 1 / 3f;
    private static final int QUALITY = 90;
    private static final List<String> HEIC = Arrays.asList("heic", "heix", "heim", "heis", "hevc", "hevx", "hevm", "hevs", "mif1", "msf1");
    /** Over the blurred copy. */
    private static final int DARK = 0x80000000;

    private PhotoFit() { }

    static boolean opens(int width, int height, Kind kind) {
        return width > 0 && height > 0 && (long) width * height <= kind.most;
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

    /** The size for an upright photo to be opened in: the one it will have on the screen, or its own when that is smaller. */
    static int[] target(int width, int height) {
        float less = Math.min(1, place(width, height, fills(width, height))[2] / width);
        return new int[] {Math.max(1, Math.round(width * less)), Math.max(1, Math.round(height * less))};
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

    /** By what is in the file, whatever its name was. */
    static Kind kind(InputStream from) {
        Kind kind = Kind.OTHER;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(from))) {
            int start = in.readUnsignedShort();
            if (start == 0xFFD8) {
                kind = Kind.PASSES;   // if it ends before saying: not one to take chances with
                if (strips(in)) kind = Kind.STRIPS;
            } else if (heic(in, (long) start << 16 | in.readUnsignedShort())) kind = Kind.HEIC;
        } catch (IOException e) {
            // As far as it goes.
        }
        return kind;
    }

    /** Whether a JPEG is written from top to bottom, all its colours together, and not in passes over the whole picture. */
    private static boolean strips(DataInputStream in) throws IOException {
        int colours = 0;
        while (in.readUnsignedByte() == 0xFF) {
            int mark = in.readUnsignedByte();
            while (mark == 0xFF) mark = in.readUnsignedByte();
            if (mark == 0xD9 || mark >= 0xC2 && mark <= 0xCF && mark != 0xC4 && mark != 0xC8 && mark != 0xCC) return false;
            int left = in.readUnsignedShort() - 2;
            if (mark == 0xDA) return colours > 0 && in.readUnsignedByte() == colours;   // the first pass over the picture
            if (mark == 0xC0 || mark == 0xC1) {
                in.readByte();   // bits, height and width
                in.readInt();
                colours = in.readUnsignedByte();
                left -= 6;
            }
            for (; left > 0; left--) in.readByte();
        }
        return false;
    }

    /** A box called ftyp, of that size, with the brands of what can read the file. An AVIF may have some of the same. */
    private static boolean heic(DataInputStream in, long size) throws IOException {
        if (in.readInt() != 0x66747970) return false;
        long left = size == 1 ? in.readLong() - 16 : size - 8;
        boolean heic = false;
        byte[] brand = new byte[4];
        for (int i = 0; left >= 4 && i < 64; i++, left -= 4) {
            in.readFully(brand);
            if (i == 1) continue;   // the version of the first
            String name = new String(brand, StandardCharsets.US_ASCII);
            if (name.equals("avif") || name.equals("avis")) return false;
            heic |= HEIC.contains(name);
        }
        return heic;
    }

    static void make(File from, OutputStream to) throws IOException {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(from.getPath(), o);
        Kind kind = kind(new FileInputStream(from));
        if (!opens(o.outWidth, o.outHeight, kind)) throw new IOException("not a photo for this TV");
        int orientation;
        boolean fills;
        Bitmap photo, screen = null;
        if (kind == Kind.HEIC) {
            if (Build.VERSION.SDK_INT < 28) throw new IOException("not a photo for this Android");
            photo = Upright.open(from);
            orientation = ExifInterface.ORIENTATION_NORMAL;   // it is turned already
            fills = fills(photo.getWidth(), photo.getHeight());
        } else {
            orientation = orientation(from);
            boolean turned = turned(orientation);
            fills = turned ? fills(o.outHeight, o.outWidth) : fills(o.outWidth, o.outHeight);
            float[] wanted = turned ? place(o.outHeight, o.outWidth, fills) : place(o.outWidth, o.outHeight, fills);
            o.inSampleSize = sample(o.outWidth, o.outHeight, turned ? wanted[3] : wanted[2]);
            o.inJustDecodeBounds = false;
            o.inPreferredConfig = Bitmap.Config.ARGB_8888;
            o.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB);
            photo = BitmapFactory.decodeFile(from.getPath(), o);
            if (photo == null) throw new IOException("the photo does not open");
        }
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

    /**
     * A HEIC says how it is turned in its own way, besides EXIF, and BitmapFactory leaves the turn to whoever asks; this one
     * (Android 9) gives it upright. On its own, for Android 8 not to look for what it does not have.
     */
    @TargetApi(28)
    private static final class Upright {
        static Bitmap open(File from) throws IOException {
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(from), (decoder, info, source) -> {
                int[] target = target(info.getSize().getWidth(), info.getSize().getHeight());
                decoder.setTargetSize(target[0], target[1]);
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);   // it is drawn on another bitmap, not on the screen
                decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB));
            });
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
