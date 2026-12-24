package com.gathin.tvhome;

import java.util.Map;

/**
 * Local change: Xiaomi's firmware opens Netflix and Prime Video for their buttons by itself and hands the press to nobody
 * (PhoneWindowManager.interceptKeyBeforeQueueing). So the button is told from what opens: the app coming up when neither
 * this launcher nor the agent opened it, and when it was not already the app in use, was its button.
 */
final class AppButtons {
    static final String HOME = "home", AGENT = "br.tv.agente";
    static final long OPENING_MS = 20000, AGAIN_MS = 4000, LEAVING_MS = 5000;

    /** The app on screen, HOME for the launcher, null until something was seen. */
    String front;
    /** What was on screen before the button. */
    String before = HOME;
    private String expected = "";
    private boolean agentUp;
    private long expectedUntil, agentUntil, answeredAt = -AGAIN_MS;

    static String button(String pkg) {
        if ("com.netflix.ninja".equals(pkg)) return RemoteButtons.NETFLIX;
        return "com.amazon.amazonvideo.livingroom".equals(pkg) ? RemoteButtons.PRIME : null;
    }

    static boolean needed(Map<String, String> jobs) {
        return jobs.containsKey(RemoteButtons.NETFLIX) || jobs.containsKey(RemoteButtons.PRIME);
    }

    /** The launcher is opening this app; null when it cannot tell which one. */
    void expect(String pkg, long now) {
        expected = pkg;
        expectedUntil = now + OPENING_MS;
    }

    /** The agent is on screen, for as long as its answer stays there. */
    void agentSeen(long now) {
        agentUp = true;
        agentUntil = now + OPENING_MS;
    }

    /** An app, or HOME, came to the front. True when its button opened it and the button has another job now. */
    boolean opened(String pkg, Map<String, String> jobs, long now) {
        // It is gone now. What it opened may come up right after the app that was behind it.
        if (agentUp) agentUntil = Math.max(agentUntil, now + LEAVING_MS);
        agentUp = false;
        if (pkg.equals(front)) return false;
        String was = front;
        front = pkg;
        String id = button(pkg), job = id == null ? null : jobs.get(id);
        if (was == null || job == null || job.equals(RemoteButtons.APP + pkg)) return false;
        if (now < agentUntil || (now < expectedUntil && (expected == null || expected.equals(pkg)))) return false;
        before = was;
        return true;
    }

    /** False when the same press was just answered and the app only came up once more. */
    boolean first(long now) {
        boolean first = now - answeredAt >= AGAIN_MS;
        answeredAt = now;
        return first;
    }
}
