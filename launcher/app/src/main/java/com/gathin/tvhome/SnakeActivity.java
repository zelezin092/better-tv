package com.gathin.tvhome;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Random;

/** Local change: the snake (Snake), steered with the remote. Opened from the settings or by a button of the remote. */
public final class SnakeActivity extends Activity {
    static final String BEST = "snake_best";
    /** As in FireworksActivity: without a key for this long it leaves, whatever it was showing. */
    private static final long IDLE_MS = 120_000;
    private static final int COLS = 32, ROWS = 16, FILL = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable idle = this::finish, step = this::step;
    private final Snake snake = new Snake(COLS, ROWS, new Random());
    private SharedPreferences choices;
    private SnakeView board;
    private View cover;
    private TextView score, best, title, hint;
    private int record, shown = -1;
    private long next;
    private boolean back;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LauncherLocale.wrap(base));   // locale
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);   // it always ends by itself
        choices = getSharedPreferences(Config.SETTINGS_NAME, MODE_PRIVATE);
        record = choices.getInt(BEST, 0);
        int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(0xFF07090E);
        LinearLayout all = new LinearLayout(this);
        all.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(this);
        score = ViradaView.text(this, 24, R.font.outfit_medium);
        best = ViradaView.text(this, 24, R.font.outfit_regular);
        top.addView(score, new LinearLayout.LayoutParams(WRAP, WRAP));
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
        top.addView(best, new LinearLayout.LayoutParams(WRAP, WRAP));
        all.addView(top, new LinearLayout.LayoutParams(FILL, WRAP));
        FrameLayout stage = new FrameLayout(this);
        board = new SnakeView(this, snake);
        stage.addView(board, new FrameLayout.LayoutParams(WRAP, WRAP));
        LinearLayout words = new LinearLayout(this);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setGravity(Gravity.CENTER);
        words.setBackgroundColor(0xB807090E);
        title = ViradaView.text(this, 48, R.font.outfit_light);
        hint = ViradaView.text(this, 20, R.font.outfit_regular);
        hint.setTextColor(0xB3FFFFFF);
        words.addView(title, new LinearLayout.LayoutParams(FILL, WRAP));
        words.addView(hint, new LinearLayout.LayoutParams(FILL, WRAP));
        cover = words;
        stage.addView(cover, new FrameLayout.LayoutParams(FILL, FILL));
        LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(WRAP, WRAP);
        under.topMargin = h / 60;
        all.addView(stage, under);
        // As big as whole cells allow, with the edges of an old TV left free.
        int cell = Math.min(w * 9 / 10 / COLS, h * 78 / 100 / ROWS);
        screen.addView(all, new FrameLayout.LayoutParams(cell * COLS, WRAP, Gravity.CENTER));
        under.width = cell * COLS;
        under.height = cell * ROWS;
        setContentView(screen);
        screen.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE);
        main.postDelayed(idle, IDLE_MS);
        show();
    }

    /** Everything that is not on the board. */
    private void show() {
        if (snake.score() > record) record = snake.score();
        if (shown != snake.score()) {
            shown = snake.score();
            score.setText(getString(R.string.snake_score, shown));
            best.setText(getString(R.string.snake_best, record));
            best.setTextColor(shown > 0 && shown == record ? 0xFFFFC27A : 0xB3FFFFFF);
        }
        cover.setVisibility(snake.state == Snake.State.PLAYING ? View.GONE : View.VISIBLE);
        switch (snake.state) {
            case READY: say(R.string.snake_label, R.string.snake_hint); break;
            case PAUSED: say(R.string.snake_paused, R.string.snake_resume); break;
            case OVER: say(R.string.snake_over, R.string.snake_again); break;
            case FULL: say(R.string.snake_full, R.string.snake_again); break;
            default:
        }
    }

    private void say(int what, int then) {
        title.setText(what);
        hint.setText(then);
    }

    private void step() {
        int before = snake.score();
        snake.step();
        if (snake.state == Snake.State.PLAYING || snake.state == Snake.State.FULL) board.moved();
        if (snake.state != Snake.State.PLAYING) keep();
        if (snake.state != Snake.State.PLAYING || snake.score() != before) show();
        if (snake.state == Snake.State.PLAYING) again();
    }

    /** By the clock, so that a late step does not slow the snake; after a long stop it does not run to catch up. */
    private void again() {
        next = Math.max(next + snake.stepMs(), SystemClock.uptimeMillis());
        main.postAtTime(step, next);
    }

    private void keep() {
        if (Math.max(record, snake.score()) > choices.getInt(BEST, 0)) choices.edit().putInt(BEST, Math.max(record, snake.score())).apply();
    }

    private void pause() {
        main.removeCallbacks(step);
        if (snake.state != Snake.State.PLAYING) return;
        snake.pause();
        keep();
        show();
    }

    /** Something came in front, even a small window. It waits for OK, and the time without keys goes on counting. */
    @Override
    public void onWindowFocusChanged(boolean has) {
        super.onWindowFocusChanged(has);
        if (!has) pause();
    }

    @Override
    protected void onPause() {
        super.onPause();
        pause();
    }

    @Override
    protected void onStop() {
        super.onStop();
        finish();
    }

    @Override
    protected void onDestroy() {
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        boolean first = e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE:
                // On the release of a press that began here, so that it does not reach the screen behind.
                if (first) back = true;
                else if (e.getAction() == KeyEvent.ACTION_UP && back) finish();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP: return turn(first, Snake.UP);
            case KeyEvent.KEYCODE_DPAD_RIGHT: return turn(first, Snake.RIGHT);
            case KeyEvent.KEYCODE_DPAD_DOWN: return turn(first, Snake.DOWN);
            case KeyEvent.KEYCODE_DPAD_LEFT: return turn(first, Snake.LEFT);
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if (!first) return true;
                awake();
                boolean fresh = snake.state != Snake.State.PAUSED;
                if (!snake.ok()) return true;
                if (fresh) board.all();
                show();
                next = SystemClock.uptimeMillis();
                again();
                return true;
            default: return super.dispatchKeyEvent(e);   // volume and the rest
        }
    }

    private boolean turn(boolean first, int way) {
        if (!first) return true;
        awake();
        snake.turn(way);
        return true;
    }

    private void awake() {
        main.removeCallbacks(idle);
        main.postDelayed(idle, IDLE_MS);
    }
}
