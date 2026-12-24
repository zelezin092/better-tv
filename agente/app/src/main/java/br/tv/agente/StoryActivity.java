package br.tv.agente;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** "História no escuro": a story told aloud over a dark screen with fireflies. OK pauses and goes on, Back ends it. */
public final class StoryActivity extends Activity {
    static final String THEME = "tema";
    private static final long OFFER_MS = 30_000;

    private final Handler main = new Handler(Looper.getMainLooper());
    private SharedPreferences options;
    private AudioManager audio;
    private AudioFocusRequest focus;
    private TextToSpeech voice;
    private FirefliesView lights;
    private TextView title;
    private LinearLayout offer;
    private boolean voiceReady, voiceless, telling, over, failed, pausedByWindow;
    private List<String> pieces = new ArrayList<>();
    /** The piece being said, where a pause goes back to. */
    private int piece;
    /** Grows with every start and stop; a word from an older one is ignored. */
    private int run, load;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        L.load(this);
        options = getSharedPreferences("opcoes", MODE_PRIVATE);
        audio = getSystemService(AudioManager.class);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener(change -> { if (change < 0 && change != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) pause(); }, main).build();
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF000000);
        lights = new FirefliesView(this);
        root.addView(lights);
        title = Ui.text(this, 24, 0x80F6F1EA, R.font.outfit_light);
        title.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(Ui.dp(this, 760), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        low.bottomMargin = Ui.dp(this, 56);
        root.addView(title, low);
        setContentView(root);
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE);
        // Posted: on a TV with no voice engine the answer comes from inside the constructor, before voice is set. Not
        // through main, which another story empties.
        voice = new TextToSpeech(this, result -> title.post(() -> {
            if (voice == null || isFinishing()) return;
            if (result != TextToSpeech.SUCCESS) {
                voiceless = true;
                fail(L.t("A voz da TV não respondeu."));
                return;
            }
            voice.setOnUtteranceProgressListener(new Beats(main, lights, this::said) {
                @Override
                public void onStart(String id) {
                    super.onStart(id);
                    int[] at = place(id);
                    if (at != null) main.post(() -> { if (at[0] == run) piece = at[1]; });
                }
            });
            voiceReady = true;
            tell();
        }));
        fetch();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        hush();
        pieces = new ArrayList<>();
        piece = 0;
        over = failed = pausedByWindow = false;
        main.removeCallbacksAndMessages(null);
        if (offer != null) ((ViewGroup) offer.getParent()).removeView(offer);
        offer = null;
        fetch();
    }

    private void fetch() {
        int mine = ++load;
        String asked = getIntent().getStringExtra(THEME), theme = asked == null ? L.t("qualquer assunto") : asked;
        title.setText(L.t("Procurando uma história…"));
        awake(true);
        lights.run(true);
        new Thread(() -> {
            Story got = null;
            String problem = L.t("A história não veio inteira. Peça de novo.");
            try {
                if (!KeyVault.has(this)) throw new Gemini.Trouble(L.t("Falta a chave do Gemini. Envie pelo computador, com o arquivo TROCAR-CHAVE."));
                got = Story.parse(new Gemini(KeyVault.read(this), null, "", options.getString("modelo", Gemini.AUTO), (n, in) -> "")
                        .write(Story.task(), "Assunto: " + theme, false));
            } catch (Gemini.Trouble e) {
                problem = e.getMessage();
            } catch (Exception e) {
                android.util.Log.w("Agente", "história falhou: " + e.getClass().getSimpleName());
            }
            Story story = got;
            String why = problem;
            main.post(() -> {
                if (mine != load || isDestroyed() || isFinishing()) return;
                if (story == null || voiceless) {
                    fail(voiceless ? L.t("A voz da TV não respondeu.") : why);
                    return;
                }
                title.setText(story.title);
                pieces = Story.pieces(story.text, Math.min(Story.PIECE, TextToSpeech.getMaxSpeechInputLength() - 1));
                piece = 0;
                tell();
            });
        }, "historia").start();
    }

    private void fail(String why) {
        failed = true;
        title.setText(why);
        lights.run(false);
        awake(false);
        main.postDelayed(this::finish, 8000);
    }

    // --- The voice --------------------------------------------------------------------------------------------

    /** "h3-12@0+" is the thirteenth piece of the third start; null for anything else. */
    static int[] place(String id) {
        if (!id.matches("h\\d+-\\d+@.*")) return null;
        return new int[] {Integer.parseInt(id.substring(1, id.indexOf('-'))), Integer.parseInt(id.substring(id.indexOf('-') + 1, id.indexOf('@')))};
    }

    /** From the piece it stopped at. */
    private void tell() {
        if (!voiceReady || pieces.isEmpty() || telling || over || failed || pausedByWindow) return;
        if (audio.requestAudioFocus(focus) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return;
        telling = true;
        run++;
        awake(true);
        lights.run(true);
        title.animate().alpha(1);
        Voices.apply(voice, options, Voices.chosen(options));
        for (int i = piece; i < pieces.size(); i++) {
            String id = "h" + run + "-" + i + "@0" + (i < pieces.size() - 1 ? Beats.MORE : "");
            if (voice.speak(pieces.get(i), i == piece ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, id) != TextToSpeech.SUCCESS) {
                hush();
                fail(L.t("A voz da TV não respondeu."));
                return;
            }
        }
    }

    private void hush() {
        telling = false;
        run++;
        if (voiceReady) voice.stop();
        audio.abandonAudioFocusRequest(focus);
    }

    private void pause() {
        if (!telling) return;
        hush();
        title.animate().alpha(.45f);
        awake(false);   // a story left paused lets the TV rest
    }

    /** The last piece was said. */
    private void said() {
        if (!telling) return;
        telling = false;
        over = true;
        audio.abandonAudioFocusRequest(focus);
        awake(false);
        int mine = load;
        new Thread(() -> {
            boolean can = Countdown.canSwitchOff(this);
            main.postDelayed(() -> {
                if (mine != load || isDestroyed() || isFinishing()) return;
                if (can) ask();
                else finish();
            }, 1500);
        }, "historia-fim").start();
    }

    // --- The end ----------------------------------------------------------------------------------------------

    /** Closing by itself never switches the TV off. */
    private void ask() {
        offer = new LinearLayout(this);
        offer.setOrientation(LinearLayout.VERTICAL);
        offer.setGravity(Gravity.CENTER_HORIZONTAL);
        offer.setClipChildren(false);
        TextView words = Ui.text(this, 28, Ui.PAPER, R.font.outfit_light);
        words.setText(L.t("Quer que eu desligue a TV?"));
        offer.addView(words);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setClipChildren(false);
        // Room for the focused button to grow: the fade-in cuts what leaves these bounds.
        int room = Math.round(8 * getResources().getDisplayMetrics().density);
        buttons.setClipToPadding(false);
        buttons.setPadding(room, room, room, room);
        buttons.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 10));
        View yes = Ui.button(this, L.t("Desligar"), v -> {
            v.setEnabled(false);
            new Thread(() -> {
                boolean done = Countdown.switchOff(this);
                main.post(() -> {
                    if (done || isDestroyed()) finish();
                    else {
                        title.setText(L.t("Não consegui desligar a TV. Use o botão do controle."));
                        main.postDelayed(this::finish, 6000);
                    }
                });
            }, "historia-desliga").start();
        });
        View no = Ui.button(this, L.t("Agora não"), v -> finish());
        LinearLayout.LayoutParams gap = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gap.setMarginEnd(Ui.dp(this, 14));
        buttons.addView(yes, gap);
        buttons.addView(no);
        offer.addView(buttons);
        ((ViewGroup) title.getParent()).addView(offer, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        no.requestFocus();
        voice.speak(L.t("Quer que eu desligue a TV?"), TextToSpeech.QUEUE_FLUSH, null, "h0-0@0");   // whoever has the eyes closed
        main.postDelayed(this::finish, OFFER_MS);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_DPAD_CENTER: case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER: case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                if (offer != null) return super.dispatchKeyEvent(e);
                if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                    if (telling) pause();
                    else tell();
                }
                return true;
            default:
                return super.dispatchKeyEvent(e);
        }
    }

    private void awake(boolean on) {
        if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    /** The agent's panel, or anything else, over it: the story waits, and goes on when that closes. */
    @Override
    protected void onPause() {
        super.onPause();
        boolean was = telling;
        pause();
        pausedByWindow = was || !over && pieces.isEmpty();
        lights.run(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!failed) lights.run(true);
        if (!pausedByWindow) return;
        pausedByWindow = false;
        tell();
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
        hush();
        if (voice != null) voice.shutdown();
        voice = null;
        super.onDestroy();
    }
}
