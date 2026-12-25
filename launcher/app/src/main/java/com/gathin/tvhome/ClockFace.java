package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextClock;
import android.widget.TextView;

import java.text.DateFormatSymbols;
import java.time.LocalTime;
import java.util.Locale;

/**
 * Local change: the screensaver's time drawn in another way than the layout's own clock (Saver.Face). It is a TextClock for
 * its ticks alone: Android, or ClockRefresh where Android fails, gives it a new text each minute and when the clock is set,
 * and that is when it is drawn again; nothing in it moves in between.
 */
final class ClockFace extends TextClock {
    private static final int BRIGHT = 0xE6FFFFFF, SOFT = 0x99FFFFFF, CARD = 0xFF1B1E26;
    /** Sizes, in the layout's sp: the stacked digits, the cards and what is on them, the dial. */
    private static final float STACKED = 120, GAP = 24, WIDE = 134, HIGH = 116, FLIP = 84, DIAL = 200, BELOW = 14;

    private final Paint digits = new Paint(Paint.ANTI_ALIAS_FLAG), half = new Paint(Paint.ANTI_ALIAS_FLAG), hand = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect box = new Rect();
    private final String mode;
    /** Pixels for one of those sp. */
    private final float u;
    private Saver.Face face = Saver.Face.STACKED;
    private int shown = -1;
    private boolean is24;
    private String hour = "", minute = "", word = "";

    /** mode: clock_format. scale: 1 on the whole screen, less in the settings' example. */
    ClockFace(Context context, String mode, float scale) {
        super(context);
        this.mode = mode;
        u = scale * TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 1, context.getResources().getDisplayMetrics());
        digits.setColor(BRIGHT);
        digits.setTextAlign(Paint.Align.CENTER);
        half.setColor(SOFT);
        half.setTypeface(context.getResources().getFont(R.font.outfit_medium));
        half.setTextSize(22 * u);
        hand.setStrokeCap(Paint.Cap.ROUND);
        setFormat12Hour("h:mm a");   // what a screen reader says
        setFormat24Hour("HH:mm");
        ClockFormat.apply(this, mode);
        show(face);
    }

    void show(Saver.Face next) {
        face = next;
        boolean cards = face == Saver.Face.FLIP;
        digits.setTextSize((cards ? FLIP : STACKED) * u);
        digits.setTypeface(getResources().getFont(cards ? R.font.outfit_light : R.font.outfit_extralight));
        shown = -1;
        read();
        requestLayout();
    }

    /** The date and the weather under the time stand in the middle under a dial, and at the start under digits. */
    static void align(LinearLayout words, Saver.Face face) {
        int gravity = face == Saver.Face.ANALOGUE ? Gravity.CENTER_HORIZONTAL : Gravity.START;
        words.setGravity(gravity);
        for (int i = 0; i < words.getChildCount(); i++) {
            View v = words.getChildAt(i);
            if (v instanceof TextView && !(v instanceof ClockFace)) ((TextView) v).setGravity(gravity);
        }
    }

    // --- The time ---------------------------------------------------------------------------------------------

    /** Degrees from the top. The hour hand goes on between the numbers. */
    static float hourAngle(int minuteOfDay) { return minuteOfDay % 720 / 2f; }

    static float minuteAngle(int minuteOfDay) { return minuteOfDay % 60 * 6; }

    /** As the clock of the layout, HH or h: 00 or 12 at midnight. */
    static String hour(Locale locale, int minuteOfDay, boolean is24) {
        int h = minuteOfDay / 60;
        return is24 ? String.format(locale, "%02d", h) : String.format(locale, "%d", (h + 11) % 12 + 1);
    }

    static String minute(Locale locale, int minuteOfDay) { return String.format(locale, "%02d", minuteOfDay % 60); }

    /** Each new text of the clock; the first ones come while TextView is still being made. */
    @Override
    protected void onTextChanged(CharSequence text, int start, int before, int after) {
        super.onTextChanged(text, start, before, after);
        if (word != null) read();
    }

    private void read() {
        int now = LocalTime.now().toSecondOfDay() / 60;
        boolean h24 = ClockFormat.is24(getContext(), mode);
        if (now == shown && h24 == is24) return;
        shown = now;
        is24 = h24;
        Locale locale = Locale.getDefault();   // as TextClock's own digits
        hour = hour(locale, now, h24);
        minute = minute(locale, now);
        word = h24 ? "" : DateFormatSymbols.getInstance(locale).getAmPmStrings()[now / 720].toUpperCase(locale);
        if (Math.round(wide()) != getMeasuredWidth()) requestLayout();
        invalidate();
    }

    // --- The drawing ------------------------------------------------------------------------------------------

    private float column() { return Math.max(digits.measureText("00"), Math.max(digits.measureText(hour), digits.measureText(minute))); }

    private float wide() {
        if (face == Saver.Face.ANALOGUE) return DIAL * u;
        float time = face == Saver.Face.FLIP ? (2 * WIDE + 10) * u : column();
        return word.isEmpty() ? time : time + 12 * u + half.measureText(word);
    }

    private int capital() {
        digits.getTextBounds("0", 0, 1, box);
        return box.height();
    }

    @Override
    protected void onMeasure(int width, int height) {
        float high = face == Saver.Face.ANALOGUE ? DIAL * u : face == Saver.Face.FLIP ? HIGH * u : 2 * capital() + (GAP + 4) * u;
        setMeasuredDimension(Math.round(wide()), Math.round(high + BELOW * u));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (face == Saver.Face.ANALOGUE) {
            dial(canvas);
            return;
        }
        float cap = capital(), foot, x;
        if (face == Saver.Face.FLIP) {
            foot = (HIGH * u + cap) / 2;
            x = (2 * WIDE + 10) * u;
            card(canvas, 0, hour, foot);
            card(canvas, (WIDE + 10) * u, minute, foot);
        } else {
            x = column();
            foot = 2 * cap + (GAP + 2) * u;
            canvas.drawText(hour, x / 2, cap + 2 * u, digits);
            canvas.drawText(minute, x / 2, foot, digits);
        }
        if (!word.isEmpty()) canvas.drawText(word, x + 12 * u, foot, half);
    }

    /** One leaf of a flip clock, with its fold across the middle. */
    private void card(Canvas canvas, float x, String number, float foot) {
        hand.setColor(CARD);
        canvas.drawRoundRect(x, 0, x + WIDE * u, HIGH * u, 14 * u, 14 * u, hand);
        canvas.drawText(number, x + WIDE * u / 2, foot, digits);
        hand.setColor(0xFF000000);
        canvas.drawRect(x, (HIGH / 2 - 1) * u, x + WIDE * u, (HIGH / 2 + 1) * u, hand);
    }

    private void dial(Canvas canvas) {
        float r = DIAL * u / 2;
        hand.setColor(SOFT);
        for (int i = 0; i < 12; i++) {
            hand.setStrokeWidth((i % 3 == 0 ? 4 : 2) * u);
            spoke(canvas, r, i * 30, (i % 3 == 0 ? .84f : .9f) * r, .96f * r);
        }
        hand.setColor(BRIGHT);
        hand.setStrokeWidth(7 * u);
        spoke(canvas, r, hourAngle(shown), 0, .5f * r);
        hand.setStrokeWidth(4 * u);
        spoke(canvas, r, minuteAngle(shown), 0, .76f * r);
    }

    private void spoke(Canvas canvas, float r, float angle, float from, float to) {
        canvas.save();
        canvas.rotate(angle, r, r);
        canvas.drawLine(r, r - from, r, r - to, hand);
        canvas.restore();
    }

    /** Over the clock of the layout, which is left out: the first of the words. */
    static void replace(LinearLayout words, String mode, Saver.Face face) {
        words.getChildAt(0).setVisibility(GONE);
        ClockFace f = new ClockFace(words.getContext(), mode, 1);
        f.show(face);
        words.addView(f, 0, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        align(words, face);
    }
}
