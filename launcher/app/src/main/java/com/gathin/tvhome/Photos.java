package com.gathin.tvhome;

import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.os.ParcelFileDescriptor;
import android.system.ErrnoException;
import android.system.Os;
import android.system.OsConstants;
import android.system.StructPollfd;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;

/**
 * Local change: the person's own pictures, which PHOTOS sends from the computer through ThemeProvider. They stay in the app's
 * private storage: no other app can read them there, no backup nor move to another device takes them along, and they go away with
 * the launcher. (The theme's folder is on the shared
 * storage, open to other apps before Android 11.) A picture is known by the SHA-256 of its file on the computer, so its name
 * never comes to the TV. What is kept is a new picture of the screen's size (PhotoFit), without the rest of the original:
 * where and when it was taken, the camera.
 */
final class Photos {
    /** In wallpaper_choice; no file can have this name. */
    static final String CHOICE = "photos/";
    /** What the screensaver's wallpaper scene shows: 0 the same as Home, 1 these. */
    static final String SAVER = "saver_pictures";
    static final String FOLDER = "photos";
    /** So many, and never the TV's last free space: Android itself runs short below 500 MB, and app updates need room. */
    static final int MOST = 200;
    static final long SPARE = 512L << 20;
    /** Of a file as it comes; tools/photos.* do not send bigger ones. */
    static final long MAX_BYTES = 40L << 20;
    /** tools/photos.* know this answer. */
    static final String FULL = "no more room for photos";
    /** For a theme whose pictures do not change. */
    private static final int MINUTES = 5;
    private static final long PATIENCE_MS = 60_000;
    /** A sender that says nothing for this long is gone, even if it never closed its end. Less than the next one waits. */
    static final int SILENCE_MS = 30_000;
    /** The one that is arriving and the one being made of it; neither outlives its turn. */
    private static final String COMING = "coming", MAKING = "making";
    private static final Pattern ID = Pattern.compile("[0-9a-f]{64}");
    private static final AtomicInteger CHANGES = new AtomicInteger();
    private static boolean busy;

    /** Makes the picture that is kept out of the one that came. */
    interface Maker {
        void make(File from, OutputStream to) throws IOException;
    }

    /** Waits for the sender: true when there is something to read, or the end; false when that long goes by without either. */
    interface Line {
        boolean speaks(int ms) throws IOException;
    }

    private Photos() { }

    static File dir(Context c) { return new File(c.getNoBackupFilesDir(), FOLDER); }

    static boolean id(String name) { return name != null && ID.matcher(name).matches(); }

    static List<File> list(File dir) {
        List<File> all = new ArrayList<>();
        File[] files = dir.listFiles();
        if (files != null) for (File f : files) if (f.getName().endsWith(".jpg") && id(name(f))) all.add(f);
        Collections.sort(all);
        return all;
    }

    private static String name(File f) { return f.getName().substring(0, f.getName().length() - 4); }

    static boolean any(Context c) { return !list(dir(c)).isEmpty(); }

    /** What Home shows with that wallpaper_choice, or none for the theme to decide: they were not chosen, or are all gone. */
    static List<File> chosen(String choice, File dir) { return CHOICE.equals(choice) ? list(dir) : Collections.emptyList(); }

    /** What the screensaver's wallpaper scene shows. */
    static List<File> forSaver(int choice, File dir, List<File> homes) {
        List<File> own = choice == 1 ? list(dir) : Collections.emptyList();
        return own.isEmpty() ? homes : own;
    }

    static boolean inUse(Context c) {
        return !chosen(c.getSharedPreferences(Config.SETTINGS_NAME, Context.MODE_PRIVATE).getString(Config.WALLPAPER_CHOICE_KEY, null), dir(c)).isEmpty();
    }

    /** Whether these pictures are the person's own. */
    static boolean are(List<File> pictures, File dir) { return !pictures.isEmpty() && dir.equals(pictures.get(0).getParentFile()); }

    static int minutes(int themes) { return themes > 0 ? themes : MINUTES; }

    /** What a screensaver that has been up for a while does about the photos that are here now. */
    enum Turn { STAY, NEXT, THEME }

    static Turn turn(List<File> now, File shown, boolean due) {
        if (now.isEmpty()) return Turn.THEME;
        return !now.contains(shown) || due && now.size() > 1 ? Turn.NEXT : Turn.STAY;
    }

    /** Whether one picture is on screen for good, out of so many that change every so long. */
    static boolean stays(int pictures, long every) { return pictures < 2 || every <= 0; }

    /** Moves on whenever a picture comes or goes. */
    static int changes() { return CHANGES.get(); }

    // --- From the computer ------------------------------------------------------------------------------------

    /** They are never given back, not even to who sent them. */
    static boolean onlyWrites(String mode) { return "w".equals(mode) || "wt".equals(mode); }

    /** Where the computer writes one. The next has to wait until this one is made: there is memory for one at a time. */
    static ParcelFileDescriptor receive(Context c, String id) throws FileNotFoundException {
        File dir = dir(c);
        if (!take()) throw new FileNotFoundException("still busy with another photo");
        try {
            if (!dir.isDirectory() && !dir.mkdirs()) throw new FileNotFoundException("no folder for photos");
            if (full(list(dir).size(), dir.getUsableSpace())) throw new FileNotFoundException(FULL);
            // A pipe, and not the file itself: this side counts and checks what comes.
            ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
            new Thread(() -> {
                try (InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(pipe[0])) {
                    keep(patient(in, ms -> speaks(pipe[0], ms)), dir, id, PhotoFit::make);
                } catch (IOException ignored) {
                    // Only the closing: what matters was decided in keep.
                } finally {
                    release();
                }
            }, "photo").start();
            return pipe[1];
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            release();
            throw e instanceof FileNotFoundException ? (FileNotFoundException) e : new FileNotFoundException("the photo cannot be received");
        }
    }

    static boolean full(int photos, long free) { return photos >= MOST || free < SPARE; }

    private static boolean speaks(ParcelFileDescriptor from, int ms) throws IOException {
        StructPollfd one = new StructPollfd();
        one.fd = from.getFileDescriptor();
        one.events = (short) OsConstants.POLLIN;
        try {
            return Os.poll(new StructPollfd[] {one}, ms) > 0;   // the sender's end closing counts too (POLLHUP)
        } catch (ErrnoException e) {
            throw new IOException(e);
        }
    }

    /** Reads only when there is something to read, so that a sender gone silent cannot hold the turn, and half a photo, for ever. */
    static InputStream patient(InputStream from, Line line) {
        return new FilterInputStream(from) {
            @Override public int read() throws IOException {
                listen();
                return super.read();
            }

            @Override public int read(byte[] to, int at, int size) throws IOException {
                listen();
                return super.read(to, at, size);
            }

            private void listen() throws IOException {
                if (!line.speaks(SILENCE_MS)) throw new InterruptedIOException("nothing more came");
            }
        };
    }

    /** False, with nothing left behind, for a file that did not come whole, is too big or does not open. */
    static boolean keep(InputStream in, File dir, String id, Maker maker) {
        File coming = new File(dir, COMING), making = new File(dir, MAKING);
        try {
            if (!id.equals(copy(in, coming))) return false;
            try (FileOutputStream out = new FileOutputStream(making)) {
                maker.make(coming, out);
                out.getFD().sync();
            }
            if (!making.renameTo(new File(dir, id + ".jpg"))) return false;
            CHANGES.incrementAndGet();
            return true;
        } catch (IOException | RuntimeException | OutOfMemoryError e) {
            return false;
        } finally {
            sweep(dir);
        }
    }

    /** The SHA-256 of what was copied, or null when it is too big. Whoever gives the stream sees to it that it does not wait for ever (patient). */
    private static String copy(InputStream from, File to) throws IOException {
        MessageDigest sum;
        try {
            sum = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
        DigestInputStream in = new DigestInputStream(from, sum);
        byte[] some = new byte[64 << 10];
        long size = 0;
        try (OutputStream out = new FileOutputStream(to)) {
            for (int n; (n = in.read(some)) >= 0; ) {
                size += n;
                if (size > MAX_BYTES) return null;
                out.write(some, 0, n);
            }
        }
        StringBuilder hex = new StringBuilder();
        for (byte b : sum.digest()) hex.append(Character.forDigit(b >> 4 & 15, 16)).append(Character.forDigit(b & 15, 16));
        return hex.toString();
    }

    /** What an interruption left half done: the original is not to stay on the TV. */
    static void sweep(File dir) {
        new File(dir, COMING).delete();
        new File(dir, MAKING).delete();
    }

    /** What the computer asks for: "ready", which an older launcher does not say, and the pictures that are here. */
    static Cursor table(Context c) {
        settled();
        MatrixCursor table = new MatrixCursor(new String[] {"photo"});
        table.addRow(new Object[] {"ready"});
        for (File f : list(dir(c))) table.addRow(new Object[] {name(f)});
        return table;
    }

    /** One picture, or all of them when id is null. */
    static int delete(File dir, String id) {
        settled();
        int n = 0;
        for (File f : list(dir)) if ((id == null || id.equals(name(f))) && f.delete()) n++;
        if (n > 0) CHANGES.incrementAndGet();
        return n;
    }

    static synchronized boolean take() {
        if (!settled()) return false;
        busy = true;
        return true;
    }

    static synchronized void release() {
        busy = false;
        Photos.class.notifyAll();
    }

    /** Waits for the picture that is being made, if there is one. */
    private static synchronized boolean settled() {
        long until = System.nanoTime() + PATIENCE_MS * 1_000_000;
        while (busy) {
            long left = (until - System.nanoTime()) / 1_000_000;
            if (left <= 0) return false;
            try {
                Photos.class.wait(left);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return true;
    }
}
