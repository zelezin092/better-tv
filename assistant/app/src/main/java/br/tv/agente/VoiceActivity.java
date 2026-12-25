package br.tv.agente;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The panel the voice button opens: listens, asks the AI, shows and says the answer. */
public final class VoiceActivity extends Activity {
    private static final int ASK_MIC = 1, SPEAK_SCREEN = 2;
    private static final long NEW_SUBJECT_MS = 10 * 60_000L;
    /** A recogniser at work reports something, if only the noise, many times in this long. */
    private static final long GONE_MS = 20_000;
    private static final Locale BR = new Locale("pt", "BR");

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private SharedPreferences options;
    private TextView heard, status, talk, by, tip;
    private WaveView wave;
    private View root, content;
    private String shown = "";
    private boolean leaving;
    private ScrollView scroll;
    private SpeechRecognizer ears;
    /** When the recogniser last reported anything. Up to Android 11, one whose app was closed just goes quiet. */
    private long heardFrom;
    private final Runnable watch = this::watch;
    private TextToSpeech voice;
    private boolean voiceReady, voiceless;
    private String pendingSpeech;
    private AudioManager audio;
    private AudioFocusRequest focus;
    private volatile Gemini agent;
    private long lastUse, asked;
    /** Grows with every new question or cancel; an answer for an older one is dropped. */
    private volatile int turn;
    /** The turn whose question the AI has: when another began, what it asked for opens nothing. */
    private volatile int asking;
    private boolean busy, opening, screenOpen;
    /** The turn an example may still be shown in; -1 once something was heard or it no longer listens. */
    private int tipFor = -1;
    /** The turn after whose answer the panel closes by itself. */
    private int leavesAt = -1;
    /** Until when a yes erases every note; 0 when nothing was asked. */
    private long eraseUntil;
    /** The button says yes too, but only while the question is on screen: once it listens again, only a spoken yes does. */
    private boolean eraseButton;
    /** This TV lets no app hear the microphone (Fire TV), or has nothing that understands speech: the question is written. */
    private boolean writes;
    /** The microphone itself failed, so the TV's own speech screen may hear nothing either. */
    private boolean deaf;
    private android.app.AlertDialog page;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        options = getSharedPreferences("opcoes", MODE_PRIVATE);
        L.load(this);
        Ui.direction(this);
        language = L.code();
        writes = TvTools.fire(this) || !SpeechRecognizer.isRecognitionAvailable(this);
        audio = getSystemService(AudioManager.class);
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setOnAudioFocusChangeListener(change -> { }).build();
        build();
        // Posted: on a TV with no voice engine the answer comes from inside the constructor, before voice is set.
        voice = new TextToSpeech(this, result -> main.post(() -> {
            if (voice == null) return;
            if (result != TextToSpeech.SUCCESS) {
                // No voice: the answers are only read, and the panel goes on as if they had been said.
                voiceless = true;
                if (pendingSpeech != null) say(pendingSpeech);
                return;
            }
            Voices.apply(voice, options, Voices.chosen(options));
            voice.setOnUtteranceProgressListener(new Beats(main, wave, this::spoken) {
                @Override public void onStart(String id) {
                    if (id.contains("@0")) android.util.Log.i("Agente", "tempo: falou em " + (SystemClock.elapsedRealtime() - asked) + " ms");
                    super.onStart(id);
                }
                @Override void word(int from) { follow(from); }
            });
            voiceReady = true;
            if (pendingSpeech != null) say(pendingSpeech);
            // Loads the voice while the person talks, or its first sentence starts a second or two late.
            else voice.synthesizeToFile(L.t("Tudo pronto."), null, new java.io.File(getCacheDir(), "voz.wav"), Beats.SILENT);
        }));
        begin();
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        this.root = root;
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[] {0x000B0E14, 0xD90B0E14, 0xFF0B0E14, 0xFF0B0E14, 0xFF0B0E14}));
        wave = new WaveView(this);
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 92), Gravity.BOTTOM);
        low.bottomMargin = Ui.dp(this, 82);
        root.addView(wave, low);

        LinearLayout column = new LinearLayout(this);
        content = column;
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.BOTTOM);
        column.setClipChildren(false);
        heard = Ui.text(this, 17, Ui.LIGHT, R.font.outfit_regular);
        status = Ui.text(this, 30, Ui.PAPER, R.font.outfit_light);
        status.setLineSpacing(0, 1.1f);
        scroll = new ScrollView(this) {
            /** As tall as the answer, up to what fits; the rest scrolls along with the voice. */
            @Override protected void onMeasure(int w, int h) {
                super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(Ui.dp(getContext(), 150), View.MeasureSpec.AT_MOST));
            }
        };
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setDefaultFocusHighlightEnabled(false);
        scroll.addView(status);
        LinearLayout buttons = new LinearLayout(this);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        buttons.setClipChildren(false);
        buttons.setClipToPadding(false);
        talk = Ui.button(this, L.t(writes ? "Escrever" : "Falar"), v -> {
            if (eraseButton && erasing()) ask(L.t("sim"));
            else if (busy) stopAll(true);
            else listen();
        });
        addButton(buttons, talk);
        addButton(buttons, Ui.button(this, L.t("Novo assunto"), v -> {
            eraseUntil = 0;
            stopAll(false);
            forget();
            heard.setText("");
            by.setText("");
            show(L.t("Pode perguntar outra coisa."));
        }));
        addButton(buttons, Ui.button(this, L.t("Configurações"), v -> startActivity(new Intent(this, SettingsActivity.class),
                android.app.ActivityOptions.makeCustomAnimation(this, R.anim.entra, R.anim.fica).toBundle())));
        by = Ui.text(this, 14, Ui.MUTED, R.font.outfit_regular);
        by.setGravity(Gravity.END);
        buttons.addView(by, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        tip = example(17);
        // In the empty line where the words heard will be. The line keeps the height it has without it, whatever the letters.
        FrameLayout line = new FrameLayout(this) {
            @Override protected void onMeasure(int w, int h) {
                super.onMeasure(w, h);
                setMeasuredDimension(getMeasuredWidth(), heard.getMeasuredHeight());
            }
        };
        line.setClipChildren(false);
        line.addView(heard);
        line.addView(tip, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        column.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams middle = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        middle.topMargin = Ui.dp(this, 8);
        // Room for the ribbons between the answer and the buttons.
        middle.bottomMargin = Ui.dp(this, 92);
        column.addView(scroll, middle);
        column.addView(buttons);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        int m = Ui.dp(this, 64);
        lp.setMargins(m, 0, m, Ui.dp(this, 36));
        root.addView(column, lp);
        root.setClipChildren(false);
        setContentView(root);
        // Only the part of the screen it uses: the rest needs no drawing, which this GPU feels.
        getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 410));
        getWindow().setGravity(Gravity.BOTTOM);
        talk.requestFocus();
        root.setAlpha(0);
        root.animate().alpha(1).setDuration(240);
        column.setTranslationY(Ui.dp(this, 48));
        column.animate().translationY(0).setDuration(520).setInterpolator(Ui.SETTLE);
    }

    /** Where an example goes: one line, only to be read with the eyes. */
    private TextView example(float size) {
        TextView t = Ui.text(this, size, Ui.MUTED, R.font.outfit_regular);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        t.setVisibility(View.INVISIBLE);
        return t;
    }

    /** Finds an example and shows it in t if wanted still says so by then. */
    private void suggest(TextView t, java.util.function.BooleanSupplier wanted) {
        // What is said next answers "erase every note?": no time for other ideas.
        if (erasing()) return;
        new Thread(() -> {
            String text = Tips.next(this);
            if (text != null) main.post(() -> {
                if (isDestroyed() || !wanted.getAsBoolean()) return;
                t.setText(text);
                t.setVisibility(View.VISIBLE);
                t.setAlpha(0);
                t.animate().alpha(1).setDuration(240);
            });
        }).start();
    }

    private void dropTip() {
        tipFor = -1;
        tip.animate().cancel();
        tip.setVisibility(View.INVISIBLE);
    }

    private void show(String text) {
        if (text.equals(shown)) return;
        shown = text;
        Ui.swap(status, text, () -> {
            status.setTextSize(text.length() > 170 ? 24 : 30);
            scroll.scrollTo(0, 0);
            // With more than fits, Up reaches the text and the arrows move it.
            status.post(() -> scroll.setFocusable(status.getHeight() > scroll.getHeight()));
        });
    }

    /** Keeps the line being spoken in view. */
    private void follow(int letter) {
        android.text.Layout l = status.getLayout();
        if (l == null || letter > l.getText().length() || status.getHeight() <= scroll.getHeight()) return;
        scroll.smoothScrollTo(0, l.getLineTop(Math.max(0, l.getLineForOffset(letter) - 1)));
    }

    /** Leaves the way it came. When another app was opened it goes at once, to be out of its way. */
    private void leave() {
        if (leaving || isFinishing()) return;
        leaving = true;
        stopAll(false);
        content.animate().translationY(Ui.dp(this, 32)).setDuration(200);
        root.animate().alpha(0).setDuration(200).withEndAction(this::finish);
    }

    @Override
    public void onBackPressed() { leave(); }

    private void addButton(LinearLayout row, View b) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(Ui.dp(this, 12));
        row.addView(b, lp);
    }

    private String language;

    /** The voice button again while the panel is open: a new question. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        // Kept from before the language was changed, with the buttons, the ears and the voice of the other one.
        L.load(this);
        if (!L.code().equals(language)) {
            recreate();
            return;
        }
        if (leaving) {
            leaving = false;
            root.animate().cancel();
            root.animate().alpha(1).setDuration(160).withEndAction(null);
            content.animate().translationY(0).setDuration(300);
        }
        stopAll(false);
        begin();
    }

    private void begin() {
        opening = false;
        String test = rehearsal;
        rehearsal = null;
        if (test != null) {
            ask(test);
            return;
        }
        listen();
    }

    private void listen() {
        eraseButton = false;
        stopAll(false);
        if (writes) {
            write();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, ASK_MIC);
            return;
        }
        heard.setText("");
        by.setText("");
        show(L.t("Pode falar"));
        wave.mode(WaveView.LISTEN);
        setBusy(true);
        audio.requestAudioFocus(focus);
        int mine = ++turn;
        prepare();
        ears = SpeechRecognizer.createSpeechRecognizer(this);
        ears.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle b) { alive(); }
            @Override public void onBeginningOfSpeech() {
                alive();
                if (mine == turn) dropTip();
            }
            @Override public void onRmsChanged(float v) {
                alive();
                if (mine == turn) wave.beat((v + 1) / 10);
            }
            @Override public void onBufferReceived(byte[] b) { alive(); }
            @Override public void onEndOfSpeech() { alive(); }
            @Override public void onEvent(int t, Bundle b) { }

            @Override
            public void onPartialResults(Bundle b) {
                alive();
                String s = best(b);
                if (mine == turn && !s.isEmpty()) {
                    dropTip();
                    heard.setText(s);
                }
            }

            @Override
            public void onResults(Bundle b) {
                if (mine != turn) return;
                String s = best(b);
                if (s.isEmpty()) idle(L.t("Não ouvi nada. Aperte OK em Falar para tentar de novo."));
                else ask(s, b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION));
            }

            @Override
            public void onError(int code) {
                if (mine != turn) return;
                deaf = code == SpeechRecognizer.ERROR_AUDIO;
                if (code == SpeechRecognizer.ERROR_CLIENT || code == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS
                        || code == SpeechRecognizer.ERROR_AUDIO) {
                    googleScreen();
                } else if (code == SpeechRecognizer.ERROR_NETWORK || code == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                    idle(L.t("O reconhecimento de voz está sem internet."));
                } else {
                    idle(L.t("Não entendi. Aperte OK em Falar para tentar de novo."));
                }
            }
        });
        ears.startListening(speechIntent().putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true));
        alive();
        tipFor = mine;
        suggest(tip, () -> tipFor == mine);
        main.postDelayed(watch, GONE_MS);
    }

    private void alive() { heardFrom = SystemClock.elapsedRealtime(); }

    /** While it listens; dropEars() ends it. Without this the panel would say "Pode falar" for ever, with the video still paused. */
    private void watch() {
        long left = heardFrom + GONE_MS - SystemClock.elapsedRealtime();
        if (left > 0) main.postDelayed(watch, left);
        else idle(L.t("Não entendi. Aperte OK em Falar para tentar de novo."));
    }

    /** The question typed with the TV's own keyboard. */
    private void write() {
        heard.setText("");
        by.setText("");
        show(L.t("Escreva a sua pergunta"));
        prepare();
        android.widget.EditText line = new android.widget.EditText(this);
        line.setHint(L.t("Escreva a sua pergunta"));
        line.setSingleLine(true);
        line.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_GO);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int m = Ui.dp(this, 24);
        box.setPadding(m, m, m, 0);
        box.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        // Here, because the keyboard covers the panel. Its place is kept from the start, so nothing moves when it comes or goes.
        TextView idea = example(15);
        idea.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        box.addView(idea, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 32)));
        line.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { idea.setVisibility(View.INVISIBLE); }
            @Override public void afterTextChanged(android.text.Editable s) { }
        });
        android.app.AlertDialog mine = new android.app.AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert).setView(box)
                .setPositiveButton(android.R.string.ok, (d, w) -> written(line)).setNegativeButton(android.R.string.cancel, null).create();
        line.setOnEditorActionListener((v, action, key) -> {
            // The remote's OK opens the keyboard; only the keyboard's own button sends.
            if (action != android.view.inputmethod.EditorInfo.IME_ACTION_GO) return false;
            written(line);
            mine.dismiss();
            return true;
        });
        page = mine;
        // At the top, or the keyboard covers it.
        mine.getWindow().setGravity(Gravity.TOP);
        mine.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        mine.show();
        suggest(idea, () -> page == mine && mine.isShowing() && line.length() == 0);
    }

    private void written(android.widget.EditText line) {
        String s = line.getText().toString().trim();
        if (!s.isEmpty()) ask(s);
    }

    private static Intent speechIntent() {
        return new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, L.speech());
    }

    /** When the recogniser refuses to work inside this panel, the TV's own speech screen does the listening. */
    private void googleScreen() {
        dropEars();
        try {
            screenOpen = true;
            startActivityForResult(speechIntent(), SPEAK_SCREEN);
        } catch (RuntimeException e) {
            screenOpen = false;
            // Nothing here can listen after all.
            writes = true;
            idle(L.t("Esta TV não abriu o reconhecimento de voz."));
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != SPEAK_SCREEN) return;
        screenOpen = false;
        ArrayList<String> all = data == null ? null : data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if (result == RESULT_OK && all != null && !all.isEmpty()) ask(all.get(0), all);
        else if (deaf) noMicrophone();
        else idle(L.t("Não ouvi nada. Aperte OK em Falar para tentar de novo."));
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] granted) {
        if (granted.length > 0 && granted[0] == PackageManager.PERMISSION_GRANTED) listen();
        else noMicrophone();
    }

    /** The question can still be written. */
    private void noMicrophone() {
        writes = true;
        idle(L.t("Sem o microfone eu não consigo ouvir."));
    }

    private static String best(Bundle b) {
        ArrayList<String> all = b == null ? null : b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return all == null || all.isEmpty() || all.get(0) == null ? "" : all.get(0).trim();
    }

    /** On the io thread: the conversation to use, a new one if the last is old or another model was chosen. */
    private Gemini brain() throws Exception {
        Company company = Company.chosen(this);
        String chosen = company.model(this);
        if (agent != null && (SystemClock.elapsedRealtime() - lastUse > NEW_SUBJECT_MS || !chosen.equals(agent.choice) || company != agent.company || agent.keys != KeyVault.sent)) agent = null;
        if (agent == null) {
            lastUse = SystemClock.elapsedRealtime();
            agent = Gemini.chosen(this, TvTools.known(this), new TvTools(this, () -> asking == turn, () -> opening = true,
                    () -> main.post(() -> { if (shown.equals(L.t("Pensando"))) show(L.t("Pesquisando na internet")); })));
        }
        return agent;
    }

    /** Gets everything ready while the person is still talking. */
    private void prepare() {
        io.execute(() -> {
            try {
                TvTools.apps(this);   // before brain(), which takes the list
                brain().warm();
            } catch (Throwable e) {
                android.util.Log.w("Agente", "preparo falhou: " + e.getClass().getSimpleName());
            }
        });
    }

    /** Set by the setup receiver only (the PC over ADB): the next question, as if it had been spoken. */
    static volatile String rehearsal;

    /** Runs a plain command right here when the sentence is one; anything else goes to the AI. */
    private void ask(String question) { ask(question, java.util.List.of()); }

    /** heardAs: all that the recogniser may have heard, the question first. */
    private void ask(String question, java.util.List<String> heardAs) {
        asked = SystemClock.elapsedRealtime();
        dropEars();
        heard.setText(question);
        setBusy(true);
        int mine = ++turn;
        // Whatever is said next answers it: a yes, or anything else, which is a no.
        boolean erase = erasing() && Notes.yes(Shortcuts.plain(question));
        eraseUntil = 0;
        eraseButton = false;
        setBusy(true);
        new Thread(() -> {
            String shown = null;
            boolean own = false, timer = false, asks = false, notes = erase;
            Shortcuts.Command c = null;
            try {
                c = erase ? null : Shortcuts.of(question, TvTools.known(this), Notes.load(this), KeyVault.has(this));
                String meant = Look.meant(c, heardAs);
                if (meant != null) {
                    c = Shortcuts.of(meant, "");
                    main.post(() -> { if (mine == turn && !isDestroyed()) heard.setText(meant); });
                }
                notes |= c != null && c.tool.equals(Notes.TOOL);
                if (erase) {
                    own = timer = true;
                    shown = Notes.run(this, Notes.CLEAR, "");
                } else if (c != null && Notes.CLEAR.equals(c.input.get("acao"))) {
                    shown = Notes.confirm(Notes.load(this));
                    asks = shown != null;
                    own = true;
                    timer = !asks;
                    if (!asks) shown = Notes.run(this, Notes.CLEAR, "");
                } else if (c != null) {
                    // The app that was playing gets the sound back before it is told to play or pause.
                    timer = c.tool.equals(Countdown.TOOL) || c.tool.equals(Notes.TOOL) || c.tool.equals(Quick.TOOL) || c.tool.equals(Look.TOOL);
                    own = timer || c.tool.equals(Agenda.TOOL);
                    if (!own) audio.abandonAudioFocusRequest(focus);
                    if (c.tool.equals(Quick.TOOL) && Quick.slow(c.input.get("tipo"))) main.post(() -> {
                        if (mine != turn || isDestroyed()) return;
                        show(L.t("Pensando"));
                        wave.mode(WaveView.THINK);
                    });
                    String result = new TvTools(this, () -> mine == turn, () -> opening = true, () -> { }).run(c.tool, c.input);
                    // A screen that opened takes the place of the panel, and the sound goes back with idle(); anything else is told first.
                    if (c.tool.equals(Look.TOOL)) own = timer = !opening;
                    shown = own ? result : c.shown;
                    if (c.tool.equals(Look.TOOL) && Look.nothing(c.input, result, KeyVault.has(this))) shown = null;
                    if (c.tool.equals(Quick.TOOL) && Quick.nothing(result) && KeyVault.has(this)) shown = null;
                    // It must not look as if the TV would warn.
                    if (Notes.ADD.equals(c.input.get("acao"))) shown = Notes.answer(shown, question, c.input.get("texto"), KeyVault.has(this) ? null : noKey());
                }
            } catch (Exception e) {
                android.util.Log.w("Agente", "comando direto falhou: " + e.getClass().getSimpleName());
                // A note that could not be kept here must not go to Gemini instead.
                if (notes) {
                    shown = L.t("Não consegui mexer nos bilhetes. Tente de novo.");
                    own = timer = true;
                    asks = false;
                } else if (c != null && (c.tool.equals(Look.TOOL) || !KeyVault.has(this))) {
                    // Without the key there is no Gemini to try it another way: the key is not what went wrong. Nor is it when a screen did not open.
                    shown = L.t(c.tool.equals("buscar_no_youtube") && !TvTools.hasYoutube(this) ? "O YouTube não está instalado nesta TV."
                            : "Tive um problema inesperado. Tente de novo.");
                    own = timer = true;
                }
            }
            String done = shown;
            boolean said = own, goes = timer, waits = asks;
            main.post(() -> {
                if (mine != turn || isDestroyed()) return;
                if (done == null) {
                    askAi(question);
                    return;
                }
                if (said) {
                    show(done);
                    if (waits) {
                        eraseButton = true;
                        eraseUntil = SystemClock.elapsedRealtime() + 60_000;
                        main.postDelayed(() -> { if (!isDestroyed()) setBusy(busy); }, 60_100);   // the button is Falar again
                        setBusy(true);
                        talk.requestFocus();
                    }
                    by.setText(goes || waits ? "" : L.t("Google Agenda, lida só nesta TV"));
                    leavesAt = goes ? mine : -1;
                    if (options.getBoolean("falar", true)) say(done);
                    else spoken();
                    return;
                }
                android.util.Log.i("Agente", "tempo: comando direto em " + (SystemClock.elapsedRealtime() - asked) + " ms");
                idle(done);
                if (opening) finish();
                else main.postDelayed(() -> { if (mine == turn && !isDestroyed()) leave(); }, 1300);
            });
        }).start();
    }

    static String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM 'de' yyyy, HH:mm", BR));
    }

    private String noKey() { return Company.chosen(this).in(L.t("Falta a chave do Gemini. Envie pelo computador, com o arquivo CHANGE-KEY.")); }

    private void askAi(String question) {
        dropEars();
        heard.setText(question);
        // The plain commands got here without it: only the AI needs the key.
        if (!KeyVault.has(this)) {
            idle(noKey());
            return;
        }
        show(L.t("Pensando"));
        wave.mode(WaveView.THINK);
        setBusy(true);
        int mine = ++turn;
        String when = now();
        io.execute(() -> {
            if (mine != turn) return;
            String answer, model = "";
            try {
                Gemini b = brain();
                asking = mine;
                b.city = City.asked(this);
                answer = b.ask(when, question, () -> mine != turn);
                lastUse = SystemClock.elapsedRealtime();
                android.util.Log.i("Agente", "tempo: respondeu em " + (lastUse - asked) + " ms; " + b.timing);
                model = b.answeredBy();
            } catch (Throwable e) {
                android.util.Log.e("Agente", "falha", e);
                answer = L.t("Tive um problema inesperado. Tente de novo.");
            }
            String said = answer, who = model;
            main.post(() -> {
                if (mine != turn || isDestroyed()) return;
                show(said);
                by.setText(who);
                if (options.getBoolean("falar", true)) say(said);
                else spoken();
            });
        });
    }

    private void say(String text) {
        if (voiceless) {
            pendingSpeech = null;
            spoken();
            return;
        }
        if (!voiceReady) {
            pendingSpeech = text;
            return;
        }
        pendingSpeech = null;
        Voices.apply(voice, options, Voices.chosen(options));
        wave.mode(WaveView.SPEAK);
        java.util.List<String> pieces = Speed.pieces(text);
        int from = 0;
        for (int i = 0; i < pieces.size(); i++) {
            String id = "r" + turn + "@" + from + (i < pieces.size() - 1 ? Beats.MORE : "");
            if (voice.speak(pieces.get(i), i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, id) != TextToSpeech.SUCCESS) {
                voice.stop();
                spoken();
                return;
            }
            from += pieces.get(i).length();
        }
    }

    private void spoken() {
        wave.mode(WaveView.REST);
        setBusy(false);
        audio.abandonAudioFocusRequest(focus);
        if (opening) finish();
        else if (leavesAt == turn) {
            // A timer was set, a note written: back to what was on, once there was time to read it.
            int mine = turn;
            main.postDelayed(() -> { if (mine == turn && !busy && !isDestroyed()) leave(); }, stays(shown, options.getBoolean("falar", true) && !voiceless));
        }
    }

    /** How long an answer stays after its end: one that was not said still has to be read. */
    static long stays(String text, boolean said) { return said ? 2000 : 2000 + 60L * text.length(); }

    private void idle(String text) {
        dropEars();
        show(text);
        wave.mode(WaveView.REST);
        setBusy(false);
        audio.abandonAudioFocusRequest(focus);
    }

    private void setBusy(boolean b) {
        busy = b;
        talk.setText(eraseButton && erasing() ? L.t("Apagar") : b ? L.t("Parar") : L.t(writes ? "Escrever" : "Falar"));
    }

    private boolean erasing() { return SystemClock.elapsedRealtime() < eraseUntil; }

    private void dropEars() {
        dropTip();
        main.removeCallbacks(watch);
        try {
            if (ears != null) ears.destroy();
        } catch (RuntimeException e) {
            // Up to Android 11 it fails when no recogniser was ever chosen on this TV.
        }
        ears = null;
    }

    /** Gives up the question under way: what it asked for no longer happens, and the next one does not wait for it. */
    private void giveUp() {
        turn++;
        Gemini g = agent;
        if (g != null) new Thread(g.cut()).start();
    }

    private void stopAll(boolean tell) {
        giveUp();
        if (page != null) page.dismiss();
        page = null;
        dropEars();
        pendingSpeech = null;
        if (voiceReady) voice.stop();
        setBusy(false);
        audio.abandonAudioFocusRequest(focus);
        wave.mode(WaveView.REST);
        if (tell && (shown.equals(L.t("Pode falar")) || shown.equals(L.t("Pensando")) || shown.equals(L.t("Pesquisando na internet")))) show(L.t(writes ? "Escreva a sua pergunta" : "Parei. Aperte OK em Falar quando quiser."));
    }

    private void forget() {
        io.execute(() -> agent = null);
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Left by the person: stop listening and talking. Left because the agent opened something: finish the sentence.
        if (!opening && !screenOpen) stopAll(false);
    }

    @Override
    protected void onDestroy() {
        giveUp();
        if (page != null) page.dismiss();
        dropEars();
        if (voice != null) voice.shutdown();
        voice = null;
        voiceReady = false;
        forget();
        io.shutdown();
        super.onDestroy();
    }
}
