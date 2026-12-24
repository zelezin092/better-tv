package br.tv.agente;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.TextView;

/** The look both screens share. */
final class Ui {
    static final int INK = 0xFF0B0E14, PAPER = 0xFFF6F1EA, MUTED = 0xA6F6F1EA, LIGHT = 0xFFFFC27A, QUIET = 0x1FF6F1EA;
    /** Fast at first, then settles. */
    static final Interpolator SETTLE = new PathInterpolator(.16f, 1, .3f, 1);

    private Ui() { }

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Where things come in from: the end of the line, which in Arabic is the left. */
    static int away(Context c, float v) { return L.rtl() ? -dp(c, v) : dp(c, v); }

    /** The agent's language may not be the TV's. Call it after L.load. */
    static void direction(android.app.Activity a) {
        a.getWindow().getDecorView().setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
    }

    static GradientDrawable box(Context c, int colour, float radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(colour);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    static TextView text(Context c, float size, int colour, int font) {
        TextView t = new TextView(c);
        t.setTextSize(size);
        t.setTextColor(colour);
        t.setGravity(android.view.Gravity.START);
        Typeface f = c.getResources().getFont(font);
        t.setTypeface(f);
        return t;
    }

    static TextView button(Context c, String label, View.OnClickListener click) {
        TextView t = text(c, 16, PAPER, R.font.outfit_medium);
        t.setText(label);
        t.setGravity(android.view.Gravity.CENTER);
        t.setPadding(dp(c, 22), dp(c, 11), dp(c, 22), dp(c, 11));
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[] {android.R.attr.state_focused}, box(c, PAPER, 40));
        s.addState(new int[0], box(c, QUIET, 40));
        s.setEnterFadeDuration(120);
        s.setExitFadeDuration(180);
        t.setBackground(s);
        t.setTextColor(new ColorStateList(new int[][] {{android.R.attr.state_focused}, {}}, new int[] {INK, PAPER}));
        t.setFocusable(true);
        t.setClickable(true);
        t.setOnClickListener(click);
        t.setOnFocusChangeListener((v, on) -> v.animate().scaleX(on ? 1.07f : 1).scaleY(on ? 1.07f : 1)
                .setDuration(280).setInterpolator(SETTLE));
        return t;
    }

    /** The old text leaves upwards and the new one rises into its place. */
    static void swap(TextView t, CharSequence next, Runnable whenSet) {
        Runnable enter = () -> {
            t.setText(next);
            if (whenSet != null) whenSet.run();
            t.setAlpha(0);
            t.setTranslationY(dp(t.getContext(), 14));
            t.animate().alpha(1).translationY(0).setDuration(380).setInterpolator(SETTLE).withEndAction(null);
        };
        t.animate().cancel();
        if (t.length() == 0 || !t.isLaidOut()) enter.run();
        else t.animate().alpha(0).translationY(-dp(t.getContext(), 8)).setDuration(110).withEndAction(enter);
    }
}
