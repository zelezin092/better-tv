package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.view.KeyEvent;

import org.junit.Test;

public class RemoteButtonsTest {
    @Test public void powerVolumeArrowsAndOkNeverChange() {
        for (int k : new int[] {KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER}) assertTrue(RemoteButtons.fixed(k));
        for (int k : new int[] {KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ASSIST, KeyEvent.KEYCODE_BUTTON_3, 0})
            assertFalse(RemoteButtons.fixed(k));
    }

    @Test public void aFixedButtonIsNeverListed() {
        assertEquals("[k3, k4, k219, k190, k194, s583]", RemoteButtons.known("k190,k24,k23,k3,s583,k190,lixo,").toString());
        assertEquals("[k3, k4, k219, k190, k194]", RemoteButtons.known("").toString());
    }

    @Test public void homeAndBackKeepTheirJobWhenHeld() {
        assertTrue(RemoteButtons.keepsOnHold(RemoteButtons.HOME) && RemoteButtons.keepsOnHold(RemoteButtons.BACK));
        assertFalse(RemoteButtons.keepsOnHold(RemoteButtons.ASSIST));
    }

    @Test public void newActionsGoLastAndNoButtonStartsWithOne() {
        assertEquals("", RemoteButtons.ACTIONS[0]);
        assertEquals("sleep", RemoteButtons.ACTIONS[14]);
        assertEquals("luck", RemoteButtons.ACTIONS[15]);
        assertEquals("snake", RemoteButtons.ACTIONS[16]);
        assertEquals(R.string.snake_label, RemoteButtons.LABELS[16]);
    }

    /** What people have saved, word for word: each must still be found, with the name it had. */
    @Test public void aButtonAlreadySetKeepsItsJob() {
        String[] saved = {"", "none", "home", "back", "agent", "recents", "settings", "launcher", "playpause", "next", "previous", "mute",
                "notifications", "power_menu", "sleep", "luck"};
        int[] names = {R.string.key_original, R.string.key_none, R.string.key_home, R.string.key_back, R.string.key_agent, R.string.key_recents,
                R.string.key_settings, R.string.key_launcher, R.string.key_playpause, R.string.key_next, R.string.key_previous, R.string.key_mute,
                R.string.key_notifications, R.string.key_power_menu, R.string.key_sleep, R.string.key_luck};
        for (int i = 0; i < saved.length; i++) {
            assertEquals(saved[i], RemoteButtons.ACTIONS[i]);
            assertEquals(names[i], RemoteButtons.LABELS[i]);
        }
    }

    @Test public void everyActionHasAName() {
        assertEquals(RemoteButtons.ACTIONS.length, RemoteButtons.LABELS.length);
        assertEquals("3", RemoteButtons.number(RemoteButtons.id(KeyEvent.KEYCODE_BUTTON_3, 0)));
        assertEquals("583", RemoteButtons.number(RemoteButtons.id(0, 583)));
    }
}
