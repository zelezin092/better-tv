package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

public class AppButtonsTest {
    private static final String NETFLIX = "com.netflix.ninja", PRIME = "com.amazon.amazonvideo.livingroom", TUBE = "com.tube";
    private final Map<String, String> jobs = new HashMap<>();
    private final AppButtons a = new AppButtons();

    @Before public void home() {
        jobs.put(RemoteButtons.PRIME, "app:" + TUBE);
        a.opened(AppButtons.HOME, jobs, 0);
    }

    @Test public void theButtonIsAnsweredFromHomeAndFromAnotherApp() {
        assertTrue(a.opened(PRIME, jobs, 1000));
        assertEquals(AppButtons.HOME, a.before);
        assertFalse(a.opened(TUBE, jobs, 2000));
        assertTrue(a.opened(PRIME, jobs, 3000));
        assertEquals(TUBE, a.before);
    }

    @Test public void theTileStillOpensTheApp() {
        a.expect(PRIME, 1000);
        assertFalse(a.opened(AppButtons.HOME, jobs, 1100));
        assertFalse(a.opened(PRIME, jobs, 3000));
        assertFalse(a.opened(PRIME, jobs, 900000)); // back from the screensaver
        assertFalse(a.opened(AppButtons.HOME, jobs, 900100));
        assertTrue(a.opened(PRIME, jobs, 900200));
    }

    @Test public void theAgentAndLinksMayOpenIt() {
        a.agentSeen(1000);
        assertFalse(a.opened(PRIME, jobs, 5000));
        a.opened(AppButtons.HOME, jobs, 50000);
        a.expect(null, 50000);
        assertFalse(a.opened(PRIME, jobs, 51000));
    }

    @Test public void anUnchangedButtonAndTheFirstSightAreLeftAlone() {
        assertFalse(a.opened(NETFLIX, jobs, 1000));
        jobs.put(RemoteButtons.PRIME, "app:" + PRIME);
        assertFalse(a.opened(PRIME, jobs, 2000));
        assertFalse(new AppButtons().opened(PRIME, jobs, 0));
        assertTrue(AppButtons.needed(jobs));
        assertFalse(AppButtons.needed(new HashMap<>()));
    }

    @Test public void onePressIsAnsweredOnce() {
        assertTrue(a.first(1000));
        assertFalse(a.first(2000));
        assertTrue(a.first(7000));
    }

    @Test public void anAnswerLeftOnScreenStillOpensTheApp() {
        jobs.put(RemoteButtons.NETFLIX, "app:" + TUBE);
        a.agentSeen(1000);
        assertFalse(a.opened(NETFLIX, jobs, 90_000));   // "abre a Netflix", long after the panel came up
        a.opened(AppButtons.HOME, jobs, 100_000);
        assertTrue(a.opened(NETFLIX, jobs, 101_000));   // and its button has its own job again
    }

    @Test public void theAppBehindTheAgentMayShowFirst() {
        a.agentSeen(1000);
        assertFalse(a.opened(AppButtons.HOME, jobs, 60_000));
        assertFalse(a.opened(PRIME, jobs, 61_000));
        a.opened(AppButtons.HOME, jobs, 70_000);
        assertTrue(a.opened(PRIME, jobs, 71_000));
    }
}
