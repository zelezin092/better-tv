package br.tv.agente;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.List;
import java.util.Random;

/** "Desafio da Sala": two teams, five questions, and the remote's four arrows are the four answers. */
public final class QuizActivity extends Activity {
    static final String THEME = "tema";
    private static final long ANSWER_MS = 20_000, SETTLE_MS = 500, AWAKE_MS = 5 * 60_000L;
    private static final int GREEN = 0xFF2E9E62, RED = 0xFFC2483F, BOX = 0xFF1B2130;
    private static final int[] TEAMS = {0xFFFFB84D, 0xFF5CC8FF};
    private String[] names;
    private static final String[] ARROWS = {"▲", "◀", "▶", "▼"};

    private enum Step { WAITING, READY, QUESTION, ANSWER, OVER, FAILED }

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Random random = new Random();
    private final Runnable second = this::second, sleepy = () -> getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    private final TextView[] options = new TextView[4], teams = new TextView[2];
    private final int[] score = new int[2];
    private TextView headline, below, hint, count;
    private View bar;
    private Step step = Step.WAITING;
    private String theme;
    private List<Quiz.Question> questions;
    private Quiz.Question now;
    private int round, at, load;
    /** When the time for this question is over; while another window is in front, how much of it is left. */
    private long ends, left, shownAt;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        L.load(this);
        names = new String[] {L.t("Time Sol"), L.t("Time Mar")};
        build();
        begin(getIntent());
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        begin(i);
    }

    private void begin(Intent i) {
        String t = i.getStringExtra(THEME);
        theme = t == null || t.isEmpty() ? Quiz.ANY : t;
        score[0] = score[1] = round = 0;
        fetch();
    }

    // --- The questions ----------------------------------------------------------------------------------------

    private void fetch() {
        int mine = ++load;
        main.removeCallbacks(second);
        questions = null;
        now = null;
        say(Step.WAITING, L.t("Preparando 5 perguntas sobre %1$s", theme), L.t("Leva alguns segundos."), L.t("Voltar sai"));
        SharedPreferences o = getSharedPreferences("opcoes", MODE_PRIVATE);
        new Thread(() -> {
            List<Quiz.Question> got = null;
            String problem = null;
            try {
                if (!KeyVault.has(this)) throw new Gemini.Trouble(L.t("Falta a chave do Gemini. Envie pelo computador, com o arquivo TROCAR-CHAVE."));
                Gemini g = new Gemini(KeyVault.read(this), null, "", o.getString("modelo", Gemini.AUTO), (n, in) -> "");
                got = Quiz.fetch(() -> g.write(Quiz.task(), "Tema: " + theme, true));
            } catch (Gemini.Trouble e) {
                problem = e.getMessage();
            } catch (Exception e) {
                android.util.Log.w("Agente", "desafio falhou: " + e.getClass().getSimpleName());
                problem = L.t("As perguntas não vieram certas desta vez.");
            }
            List<Quiz.Question> ready = got;
            String why = problem;
            main.post(() -> {
                if (mine != load || isDestroyed() || isFinishing()) return;
                if (ready == null) {
                    say(Step.FAILED, why, "", L.t("OK tenta de novo · Voltar sai"));
                    return;
                }
                questions = ready;
                at = 0;
                say(Step.READY, L.t("Desafio: %1$s", theme), L.t("Os times se revezam. As setas são as respostas, com 20 segundos para cada uma.\nPerguntas feitas por IA, podem ter erro."),
                        L.t("OK começa com o %1$s · Voltar sai", names[Quiz.team(round, 0)]));
            });
        }, "desafio").start();
    }

    private void ask() {
        now = questions.get(at).shuffled(random);
        step = Step.QUESTION;
        headline.setText(now.text);
        headline.setTextSize(now.text.length() > 110 ? 22 : 27);
        below.setText("");
        hint.setText(L.t("Perguntas feitas por IA, podem ter erro"));
        for (int i = 0; i < 4; i++) {
            options[i].setText(ARROWS[i] + "  " + now.options.get(i));
            options[i].setTextSize(now.options.get(i).length() > 44 ? 15 : 19);
            options[i].setAlpha(1);
            paint(options[i], BOX);
            options[i].setVisibility(View.VISIBLE);
        }
        scores();
        shownAt = SystemClock.uptimeMillis();
        run(ANSWER_MS);
    }

    private void run(long ms) {
        ends = SystemClock.uptimeMillis() + ms;
        bar.setVisibility(View.VISIBLE);
        count.setVisibility(View.VISIBLE);
        bar.animate().cancel();
        bar.setScaleX(ms / (float) ANSWER_MS);
        bar.animate().scaleX(0).setInterpolator(new LinearInterpolator()).setDuration(ms);
        second();
    }

    private void second() {
        main.removeCallbacks(second);
        long ms = ends - SystemClock.uptimeMillis();
        if (ms <= 0) {
            answer(-1);
            return;
        }
        count.setText(String.valueOf((ms + 999) / 1000));
        main.postDelayed(second, (ms - 1) % 1000 + 1);
    }

    /** choice is -1 when the time is over. */
    private void answer(int choice) {
        main.removeCallbacks(second);
        bar.animate().cancel();
        bar.setVisibility(View.INVISIBLE);
        count.setVisibility(View.INVISIBLE);
        step = Step.ANSWER;
        int team = Quiz.team(round, at);
        boolean right = choice == now.right;
        if (right) score[team]++;
        for (int i = 0; i < 4; i++) {
            if (i == now.right) paint(options[i], GREEN);
            else if (i == choice) paint(options[i], RED);
            else options[i].setAlpha(.4f);
        }
        below.setText((choice < 0 ? L.t("Acabou o tempo.") + " " : right ? L.t("Certo!") + " " : L.t("Não foi dessa vez.") + " ") + now.why);
        hint.setText(at + 1 < Quiz.QUESTIONS ? L.t("OK: próxima, para o %1$s", names[Quiz.team(round, at + 1)]) : L.t("OK: resultado"));
        scores();
    }

    private void result() {
        String who = score[0] == score[1] ? L.t("Empate!") : L.t("Vitória do %1$s!", names[score[0] > score[1] ? 0 : 1]);
        say(Step.OVER, who, L.t("%1$d a %2$d", score[0], score[1]), L.t("OK joga mais 5, com o %1$s primeiro · Voltar sai", names[Quiz.team(round + 1, 0)]));
    }

    /** A page of words only. */
    private void say(Step s, String big, String small, String keys) {
        step = s;
        bar.animate().cancel();
        bar.setVisibility(View.INVISIBLE);
        count.setVisibility(View.INVISIBLE);
        for (TextView o : options) o.setVisibility(View.INVISIBLE);
        headline.setText(big);
        headline.setTextSize(big.length() > 70 ? 26 : 34);
        below.setText(small);
        hint.setText(keys);
        scores();
    }

    private void scores() {
        boolean playing = step == Step.QUESTION || step == Step.ANSWER;
        for (int i = 0; i < 2; i++) {
            teams[i].setText(names[i] + "   " + score[i]);
            teams[i].setTextColor(TEAMS[i]);
            teams[i].setAlpha(!playing || Quiz.team(round, at) == i ? 1 : .4f);
        }
    }

    // --- The remote -------------------------------------------------------------------------------------------

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int place;
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_UP: place = 0; break;
            case KeyEvent.KEYCODE_DPAD_LEFT: place = 1; break;
            case KeyEvent.KEYCODE_DPAD_RIGHT: place = 2; break;
            case KeyEvent.KEYCODE_DPAD_DOWN: place = 3; break;
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: place = 4; break;
            default: return super.dispatchKeyEvent(e);
        }
        if (e.getAction() != KeyEvent.ACTION_DOWN || e.getRepeatCount() > 0) return true;
        awake();
        if (place == 4) next();
        // A key pressed for the screen before is not an answer to this one.
        else if (step == Step.QUESTION && SystemClock.uptimeMillis() - shownAt > SETTLE_MS) answer(place);
        return true;
    }

    private void next() {
        switch (step) {
            case READY: ask(); break;
            case ANSWER:
                if (++at < Quiz.QUESTIONS) ask();
                else result();
                break;
            case OVER:
                round++;
                fetch();
                break;
            case FAILED: fetch(); break;
            default: // Waiting, or a question: only the arrows answer.
        }
    }

    /** The screen stays on while someone plays, not for a game that was left. */
    private void awake() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        main.removeCallbacks(sleepy);
        main.postDelayed(sleepy, AWAKE_MS);
    }

    @Override
    protected void onResume() {
        super.onResume();
        awake();
        if (left > 0 && step == Step.QUESTION) run(left);
        left = 0;
    }

    @Override
    protected void onPause() {
        super.onPause();
        main.removeCallbacks(second);
        bar.animate().cancel();
        if (step == Step.QUESTION) left = Math.max(1, ends - SystemClock.uptimeMillis());
    }

    @Override
    protected void onStop() {
        super.onStop();
        finish();
    }

    @Override
    protected void onDestroy() {
        load++;
        main.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // --- The screen -------------------------------------------------------------------------------------------

    private void build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.INK);
        for (int i = 0; i < 2; i++) {
            teams[i] = Ui.text(this, 20, TEAMS[i], R.font.outfit_medium);
            root.addView(teams[i], at(i == 0 ? Gravity.LEFT : Gravity.RIGHT, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 48, 30));
        }
        count = Ui.text(this, 22, Ui.PAPER, R.font.outfit_medium);
        root.addView(count, at(Gravity.CENTER_HORIZONTAL, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 28));
        bar = new View(this);
        bar.setBackground(Ui.box(this, Ui.LIGHT, 2));
        root.addView(bar, at(Gravity.CENTER_HORIZONTAL, Ui.dp(this, 864), Ui.dp(this, 4), 0, 68));
        headline = Ui.text(this, 27, Ui.PAPER, R.font.outfit_light);
        headline.setGravity(Gravity.CENTER);
        headline.setMaxLines(4);
        root.addView(headline, at(Gravity.CENTER_HORIZONTAL, Ui.dp(this, 820), Ui.dp(this, 118), 0, 82));
        // Where each arrow points is where its answer is.
        int wide = Ui.dp(this, 380), high = Ui.dp(this, 66);
        int[] side = {Gravity.CENTER_HORIZONTAL, Gravity.LEFT, Gravity.RIGHT, Gravity.CENTER_HORIZONTAL}, top = {208, 284, 284, 360};
        for (int i = 0; i < 4; i++) {
            TextView o = Ui.text(this, 19, Ui.PAPER, R.font.outfit_medium);
            o.setGravity(Gravity.CENTER);
            o.setMaxLines(2);
            o.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
            o.setBackground(Ui.box(this, BOX, 18));
            options[i] = o;
            root.addView(o, at(side[i], wide, high, 48, top[i]));
        }
        below = Ui.text(this, 17, Ui.PAPER, R.font.outfit_regular);
        below.setGravity(Gravity.CENTER);
        below.setMaxLines(3);
        root.addView(below, at(Gravity.CENTER_HORIZONTAL, Ui.dp(this, 820), Ui.dp(this, 70), 0, 432));
        hint = Ui.text(this, 14, Ui.MUTED, R.font.outfit_regular);
        root.addView(hint, at(Gravity.CENTER_HORIZONTAL, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, 0, 506));
        setContentView(root);
    }

    private FrameLayout.LayoutParams at(int side, int w, int h, int margin, int top) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, h, Gravity.TOP | side);
        lp.topMargin = Ui.dp(this, top);
        if (side != Gravity.CENTER_HORIZONTAL) lp.leftMargin = lp.rightMargin = Ui.dp(this, margin);
        return lp;
    }

    private static void paint(View v, int colour) { ((GradientDrawable) v.getBackground()).setColor(colour); }
}
