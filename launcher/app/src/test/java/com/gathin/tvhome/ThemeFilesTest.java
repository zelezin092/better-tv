package com.gathin.tvhome;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ThemeFilesTest {
    @Test public void themeFilesAreAllowed() {
        assertEquals("config.json", ThemeFiles.path(Collections.singletonList("config.json")));
        assertEquals("wallpaper.jpg", ThemeFiles.path(Collections.singletonList("wallpaper.jpg")));
        assertEquals("theme_revision", ThemeFiles.path(Collections.singletonList("theme_revision")));
    }

    @Test public void collectionImagesAreAllowed() {
        assertEquals("wallpapers/dusk.jpg", ThemeFiles.path(Arrays.asList("wallpapers", "dusk.jpg")));
        assertEquals("wallpapers/Night_2.WEBP", ThemeFiles.path(Arrays.asList("wallpapers", "Night_2.WEBP")));
    }

    @Test public void theCollectionsCaptionsAreAllowed() {
        assertEquals("wallpapers/captions.txt", ThemeFiles.path(Arrays.asList("wallpapers", "captions.txt")));
        assertNull(ThemeFiles.path(Collections.singletonList("captions.txt")));
        assertNull(ThemeFiles.path(Arrays.asList("wallpapers", "notes.txt")));
        assertFalse(ThemeFiles.collectionImage("captions.txt"));
    }

    @Test public void anythingElseIsRefused() {
        assertNull(ThemeFiles.path(null));
        assertNull(ThemeFiles.path(Collections.emptyList()));
        assertNull(ThemeFiles.path(Collections.singletonList("cards.json")));
        assertNull(ThemeFiles.path(Collections.singletonList("..")));
        assertNull(ThemeFiles.path(Arrays.asList("..", "config.json")));
        assertNull(ThemeFiles.path(Arrays.asList("wallpapers", "..")));
        assertNull(ThemeFiles.path(Arrays.asList("wallpapers", "run.sh")));
        assertNull(ThemeFiles.path(Arrays.asList("wallpapers", "a b.jpg")));
        assertNull(ThemeFiles.path(Arrays.asList("wallpapers", "../config.jpg")));
        assertNull(ThemeFiles.path(Arrays.asList("wallpapers", ".jpg")));
        assertNull(ThemeFiles.path(Arrays.asList("other", "dusk.jpg")));
        assertNull(ThemeFiles.path(Arrays.asList("wallpapers", "sub", "dusk.jpg")));
    }

    @Test public void aPhotoHasOnlyItsSumForAName() {
        String sum = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        assertEquals(sum, ThemeFiles.photo(Arrays.asList("photos", sum)));
        assertNull(ThemeFiles.path(Arrays.asList("photos", sum)));   // never a file of the theme's folder
        for (String name : new String[] {sum + ".jpg", sum.toUpperCase(java.util.Locale.ROOT), sum.substring(1), sum + "0", "..", "../" + sum, "", sum + "\n", "coming", "making"}) {
            assertNull(name, ThemeFiles.photo(Arrays.asList("photos", name)));
        }
        assertNull(ThemeFiles.photo(Collections.singletonList(sum)));
        assertNull(ThemeFiles.photo(Arrays.asList("wallpapers", sum)));
        assertNull(ThemeFiles.photo(Arrays.asList("photos", "x", sum)));
        assertNull(ThemeFiles.photo(null));
        assertTrue(ThemeFiles.isPhotos(Collections.singletonList("photos")));
        assertFalse(ThemeFiles.isPhotos(Arrays.asList("photos", sum)));
        assertFalse(ThemeFiles.isPhotos(Collections.singletonList("wallpapers")));
        assertNull(ThemeFiles.path(Collections.singletonList("photos")));
    }

    @Test public void onlyTheBareFolderIsTheCollection() {
        assertTrue(ThemeFiles.isCollection(Collections.singletonList("wallpapers")));
        assertFalse(ThemeFiles.isCollection(Arrays.asList("wallpapers", "dusk.jpg")));
        assertFalse(ThemeFiles.isCollection(Collections.singletonList("config.json")));
    }
}
