package com.gathin.tvhome;

import android.service.dreams.DreamService;
import android.view.ViewGroup;

import java.time.Duration;

/**
 * Screensaver: the launcher's thin clock and date on black, over a slow ambient glow (ClockScene).
 * No network, no images: cheap enough for a 1 GB TV.
 */
public class ClockDream extends DreamService {

    private ClockScene scene;
    private final ViradaWatch virada = new ViradaWatch(this, this::celebrate);
    /** The countdown to the new year, while it is over the clock. */
    private ViradaView party;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // the theme's locale, as ClockActivity
    }

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);   // any key wakes the TV back to where it was
        setFullscreen(true);
        setScreenBright(false);
        setContentView(R.layout.dream_clock);
        getWindow().getDecorView().setLayoutDirection(android.view.View.LAYOUT_DIRECTION_LTR);
        ClockFormat.apply(getWindow().getDecorView(), Config.load(this).clockFormat);
        scene = new ClockScene(getWindow().getDecorView());
        scene.useHomeWallpaper(this);
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        scene.start();
        virada.start();
    }

    @Override
    public void onDreamingStopped() {
        stop();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    private void stop() {
        virada.stop();
        if (party != null) party.stop();
        if (scene != null) scene.stop();
    }

    /**
     * Local change: the countdown inside the screensaver, over whatever scene or night is on. Not FireworksActivity: Android
     * holds activities back while a screensaver shows, and after hours without a key ending it can send the TV to sleep.
     */
    private void celebrate() {
        scene.stop();
        setInteractive(true);   // as over Home: Back and Home leave, the other keys do not, and the volume still works
        setScreenBright(true);
        party = new ViradaView(this, Duration.ZERO, this::afterwards);
        addContentView(party, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        party.start();
    }

    /** The party ended by itself: the screensaver goes on as it was, and any key ends it again. */
    private void afterwards() {
        party.stop();
        ((ViewGroup) party.getParent()).removeView(party);
        party = null;
        setScreenBright(false);
        setInteractive(false);
        scene.start();
        virada.start();
    }
}
