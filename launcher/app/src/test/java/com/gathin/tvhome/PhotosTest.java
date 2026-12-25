package com.gathin.tvhome;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class PhotosTest {
    private static final byte[] FILE = "a photo and where it was taken".getBytes();
    private static final Photos.Maker SMALL = (from, to) -> to.write("small".getBytes());
    private File dir;

    @Before public void folder() throws IOException { dir = Files.createTempDirectory("photos").toFile(); }

    private static String sum(byte[] of) throws Exception {
        StringBuilder s = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(of)) s.append(String.format("%02x", b));
        return s.toString();
    }

    private List<String> inFolder() {
        List<String> names = new ArrayList<>(Arrays.asList(dir.list()));
        Collections.sort(names);
        return names;
    }

    @Test public void onlyThePictureThatWasMadeStays() throws Exception {
        int before = Photos.changes();
        assertTrue(Photos.keep(new ByteArrayInputStream(FILE), dir, sum(FILE), (from, to) -> {
            assertArrayEquals(FILE, Files.readAllBytes(from.toPath()));
            to.write("small".getBytes());
        }));
        assertEquals(Collections.singletonList(sum(FILE) + ".jpg"), inFolder());
        assertArrayEquals("small".getBytes(), Files.readAllBytes(Photos.list(dir).get(0).toPath()));
        assertEquals(before + 1, Photos.changes());
    }

    @Test public void halfAFileIsNotKeptNorOpened() throws Exception {
        AtomicInteger opened = new AtomicInteger();
        assertFalse(Photos.keep(new ByteArrayInputStream(FILE, 0, 9), dir, sum(FILE), (from, to) -> opened.incrementAndGet()));
        assertEquals(0, opened.get());
        assertTrue(inFolder().isEmpty());
    }

    @Test public void aFileThatNeverEndsIsLeftHalfway() throws Exception {
        long[] read = {0};
        InputStream endless = new InputStream() {
            @Override public int read() { return 0; }
            @Override public int read(byte[] to, int at, int size) { read[0] += size; return size; }
        };
        assertFalse(Photos.keep(endless, dir, sum(FILE), SMALL));
        assertTrue(read[0] <= Photos.MAX_BYTES + (1 << 20));
        // Not inFolder: Windows may still hold a file this big, that has just been written, when it is to be deleted. halfAFile... sees to that.
        assertTrue(Photos.list(dir).isEmpty());
    }

    @Test public void aSenderThatGoesSilentDoesNotHoldTheTurn() throws Exception {
        AtomicInteger asked = new AtomicInteger();
        InputStream half = new InputStream() {
            private boolean sent;
            @Override public int read() { throw new AssertionError("this would wait for ever"); }
            @Override public int read(byte[] to, int at, int size) {
                if (sent) throw new AssertionError("this would wait for ever");
                sent = true;
                System.arraycopy(FILE, 0, to, at, 9);
                return 9;
            }
        };
        Photos.Line line = ms -> {
            assertEquals(Photos.SILENCE_MS, ms);
            if (asked.get() == 1) assertEquals(Collections.singletonList("coming"), inFolder());
            return asked.incrementAndGet() == 1;
        };
        assertFalse(Photos.keep(Photos.patient(half, line), dir, sum(FILE), SMALL));
        assertEquals(2, asked.get());
        assertTrue(inFolder().isEmpty());
        assertTrue(Photos.keep(Photos.patient(new ByteArrayInputStream(FILE), ms -> true), dir, sum(FILE), SMALL));
    }

    @Test public void theTvKeepsRoomForItself() {
        assertFalse(Photos.full(0, 512L << 20));
        assertTrue(Photos.full(0, (512L << 20) - 1));
        assertFalse(Photos.full(199, 1L << 40));
        assertTrue(Photos.full(200, 1L << 40));
        assertEquals("no more room for photos", Photos.FULL);   // tools/photos.* look for it
    }

    @Test public void whatDoesNotOpenLeavesNothingBehind() throws Exception {
        int before = Photos.changes();
        List<Photos.Maker> bad = Arrays.asList(
                (from, to) -> { to.write(1); throw new IOException("broken"); },
                (from, to) -> { to.write(1); throw new IllegalArgumentException("odd"); },
                (from, to) -> { to.write(1); throw new OutOfMemoryError("huge"); });
        for (Photos.Maker m : bad) {
            assertFalse(Photos.keep(new ByteArrayInputStream(FILE), dir, sum(FILE), m));
            assertTrue(inFolder().isEmpty());
        }
        assertEquals(before, Photos.changes());
    }

    @Test public void anInterruptionIsSweptAndNeverListed() throws Exception {
        new File(dir, "coming").createNewFile();
        new File(dir, "making").createNewFile();
        assertTrue(Photos.keep(new ByteArrayInputStream(FILE), new File(dir, "."), sum(FILE), SMALL));
        new File(dir, "coming").createNewFile();
        assertEquals(1, Photos.list(dir).size());
        Photos.sweep(dir);
        assertEquals(1, inFolder().size());
    }

    @Test public void theListHasOnlyPhotos() throws Exception {
        String a = sum(new byte[] {1}), b = sum(new byte[] {2});
        for (String name : new String[] {b + ".jpg", a + ".jpg", "holiday.jpg", a + ".png", a.toUpperCase() + "x.jpg", "x.jpg"}) new File(dir, name).createNewFile();
        List<File> wanted = new ArrayList<>(Arrays.asList(new File(dir, a + ".jpg"), new File(dir, b + ".jpg")));
        Collections.sort(wanted);
        assertEquals(wanted, Photos.list(dir));
        assertTrue(Photos.list(new File(dir, "missing")).isEmpty());
        assertTrue(Photos.are(wanted, dir));
        assertFalse(Photos.are(Collections.singletonList(new File("wallpapers", a + ".jpg")), dir));
        assertFalse(Photos.are(Collections.emptyList(), dir));
    }

    @Test public void oneOrAllAreDeleted() throws Exception {
        for (byte i = 0; i < 3; i++) new File(dir, sum(new byte[] {i}) + ".jpg").createNewFile();
        int before = Photos.changes();
        assertEquals(1, Photos.delete(dir, sum(new byte[] {1})));
        assertEquals(0, Photos.delete(dir, sum(new byte[] {1})));
        assertEquals(before + 1, Photos.changes());
        assertEquals(2, Photos.list(dir).size());
        assertEquals(2, Photos.delete(dir, null));
        assertTrue(inFolder().isEmpty());
    }

    @Test public void whoeverAsksWaitsForTheOneBeingMade() throws Exception {
        new File(dir, sum(FILE) + ".jpg").createNewFile();
        assertTrue(Photos.take());
        AtomicInteger gone = new AtomicInteger(-1);
        Thread asks = new Thread(() -> gone.set(Photos.delete(dir, null)));
        try {
            asks.start();
            asks.join(300);
            assertEquals(-1, gone.get());
        } finally {
            Photos.release();
        }
        asks.join(TimeUnit.SECONDS.toMillis(10));
        assertEquals(1, gone.get());
    }

    @Test public void theChoiceIsNoFileAndAnOlderLauncherIgnoresIt() {
        File named = new File("wallpapers", new File(Photos.CHOICE).getName());
        assertNull(WallpaperRotation.chosen(Collections.singletonList(named), named, Photos.CHOICE));
    }

    @Test public void theyAreShownOnlyWhereTheyWereChosen() throws Exception {
        List<File> homes = Collections.singletonList(new File("wallpapers", "dusk.jpg"));
        assertTrue(Photos.chosen(Photos.CHOICE, dir).isEmpty());   // chosen, and then all taken off: the theme's again
        assertEquals(homes, Photos.forSaver(1, dir, homes));
        File photo = new File(dir, sum(FILE) + ".jpg");
        photo.createNewFile();
        assertEquals(Collections.singletonList(photo), Photos.chosen(Photos.CHOICE, dir));
        assertEquals(Collections.singletonList(photo), Photos.forSaver(1, dir, homes));
        assertEquals(homes, Photos.forSaver(0, dir, homes));
        for (String other : new String[] {null, "none", "dusk.jpg", photo.getName()}) assertTrue(Photos.chosen(other, dir).isEmpty());
    }

    @Test public void aPhotoThatIsGoneLeavesTheScreenAtOnce() throws Exception {
        File a = new File(dir, sum(new byte[] {1}) + ".jpg"), b = new File(dir, sum(new byte[] {2}) + ".jpg");
        a.createNewFile();
        assertEquals(Photos.Turn.STAY, Photos.turn(Photos.list(dir), a, false));
        assertEquals(Photos.Turn.STAY, Photos.turn(Photos.list(dir), a, true));   // the only one
        b.createNewFile();
        assertEquals(Photos.Turn.STAY, Photos.turn(Photos.list(dir), a, false));
        assertEquals(Photos.Turn.NEXT, Photos.turn(Photos.list(dir), a, true));   // the one that came meanwhile
        a.delete();
        assertEquals(Photos.Turn.NEXT, Photos.turn(Photos.list(dir), a, false));   // not when its time is up: now
        b.delete();
        assertEquals(Photos.Turn.THEME, Photos.turn(Photos.list(dir), b, false));
        assertEquals(Photos.Turn.THEME, Photos.turn(Photos.list(dir), b, true));
    }

    @Test public void theLastPictureLeftIsOneThatStays() {
        assertTrue(Photos.stays(1, 60_000));
        assertTrue(Photos.stays(5, 0));
        assertFalse(Photos.stays(2, 60_000));
    }

    @Test public void theyAreNeverGivenBack() {
        assertTrue(Photos.onlyWrites("w"));
        for (String mode : new String[] {"r", "rw", "rwt", "wr", ""}) assertFalse(mode, Photos.onlyWrites(mode));
    }

    @Test public void theyChangeEvenWhenTheThemesDoNot() {
        assertEquals(30, Photos.minutes(30));
        assertTrue(Photos.minutes(0) > 0);
    }
}
