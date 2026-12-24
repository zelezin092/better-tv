package br.tv.agente;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.LocalTime;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

/** "Canal da sorte": a second of static, a channel with a name, and YouTube with a search about it. Back gives up. */
public final class LuckActivity extends Activity {
    private static final String RECENT = "canais";
    private static final long STATIC_MS = 1000, NAME_MS = 1300;

    private final Handler main = new Handler(Looper.getMainLooper());
    private Snow snow;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        L.load(this);
        Ui.direction(this);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        setContentView(root);
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE);
        if (!TvTools.hasYoutube(this)) {
            sorry(root);
            return;
        }
        SharedPreferences o = getSharedPreferences("opcoes", MODE_PRIVATE);
        List<Integer> recent = Luck.recent(o.getString(RECENT, ""));
        Luck.Channel c = Luck.pick(LocalTime.now().getHour(), recent, new Random());
        o.edit().putString(RECENT, recent.stream().map(String::valueOf).collect(Collectors.joining(","))).apply();
        snow = new Snow(this);
        root.addView(snow);
        main.postDelayed(() -> {
            root.removeView(snow);
            LinearLayout words = new LinearLayout(this);
            words.setOrientation(LinearLayout.VERTICAL);
            words.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView number = Ui.text(this, 64, 0xFF6BE58A, R.font.outfit_medium), name = Ui.text(this, 32, Ui.PAPER, R.font.outfit_light);
            number.setText(L.t("CANAL %1$d", c.number));
            name.setText(c.name);
            words.addView(number);
            words.addView(name);
            root.addView(words, middle());
            main.postDelayed(() -> {
                try {
                    startActivity(TvTools.youtube(this, c.search).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
                    finish();
                } catch (RuntimeException gone) {
                    root.removeView(words);
                    sorry(root);
                }
            }, NAME_MS);
        }, STATIC_MS);
    }

    private void sorry(FrameLayout root) {
        TextView t = Ui.text(this, 28, Ui.PAPER, R.font.outfit_light);
        t.setText(L.t("O YouTube não está instalado nesta TV."));
        root.addView(t, middle());
        main.postDelayed(this::finish, 4000);
    }

    private static FrameLayout.LayoutParams middle() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
    }

    @Override
    protected void onStop() {
        super.onStop();
        main.removeCallbacksAndMessages(null);
        finish();
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    /** A small grey picture stretched over the screen, dim and changed fifteen times a second, so that it does not flash. */
    private static final class Snow extends View implements Choreographer.FrameCallback {
        private static final int W = 192, H = 108;
        private final Bitmap picture = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        private final int[] dots = new int[W * H];
        private final Rect whole = new Rect();
        private final Paint paint = new Paint();
        private int seed = 0x2545F491, frame;

        Snow(Context c) { super(c); }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            Choreographer.getInstance().postFrameCallback(this);
        }

        @Override
        protected void onDetachedFromWindow() {
            Choreographer.getInstance().removeFrameCallback(this);
            super.onDetachedFromWindow();
        }

        @Override
        public void doFrame(long nanos) {
            Choreographer.getInstance().postFrameCallback(this);
            if (frame++ % 4 != 0) return;
            for (int i = 0; i < dots.length; i++) {
                seed ^= seed << 13;
                seed ^= seed >>> 17;
                seed ^= seed << 5;
                int grey = 24 + (seed >>> 25);
                dots[i] = 0xFF000000 | grey << 16 | grey << 8 | grey;
            }
            picture.setPixels(dots, 0, W, 0, 0, W, H);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            whole.set(0, 0, getWidth(), getHeight());
            canvas.drawBitmap(picture, null, whole, paint);
        }
    }
}
