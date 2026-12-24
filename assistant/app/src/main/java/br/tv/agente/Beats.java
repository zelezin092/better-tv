package br.tv.agente;

import android.os.Handler;
import android.speech.tts.UtteranceProgressListener;

/** Moves the ribbons with the words the voice says. A voice that does not report its words gets a steady beat. */
class Beats extends UtteranceProgressListener {
    /** What moves with the voice. */
    interface Pulse {
        /** One beat, from 0 to 1. */
        void beat(float v);
    }

    /** A sentence made only to load the voice: nobody hears it. */
    static final String SILENT = "preparo", MORE = "+";

    /** An id says where in the answer its piece starts, as in "r7@31". */
    static int offset(String id) {
        int at = id.indexOf('@');
        return at < 0 ? 0 : Integer.parseInt(id.substring(at + 1).replace(MORE, ""));
    }

    private final Handler main;
    private final Pulse wave;
    private final Runnable end;
    private boolean words;
    private long began;
    private String now = "";
    private final Runnable steady = new Runnable() {
        @Override public void run() {
            if (now.isEmpty()) return;
            if (!words) wave.beat(.45f + .5f * (float) Math.random());
            main.postDelayed(this, 210);
        }
    };

    Beats(Handler main, Pulse wave, Runnable end) {
        this.main = main;
        this.wave = wave;
        this.end = end;
    }

    /** On the main thread, as each word starts. */
    void word(int from) { }

    @Override
    public void onStart(String id) {
        if (id.equals(SILENT)) return;
        main.post(() -> {
            now = id;
            began = android.os.SystemClock.elapsedRealtime();
            words = false;
            main.removeCallbacks(steady);
            main.post(steady);
        });
    }

    @Override
    public void onRangeStart(String id, int from, int to, int frame) {
        main.post(() -> {
            if (!id.equals(now)) return;
            words = true;
            wave.beat(Math.min(1, .45f + (to - from) * .07f));
            word(from + offset(id));
        });
    }

    @Override
    public void onStop(String id, boolean interrupted) {
        main.post(() -> { if (id.equals(now)) now = ""; });
    }

    @Override
    public void onDone(String id) { finished(id); }

    @Override
    public void onError(String id) { finished(id); }

    private void finished(String id) {
        if (id.equals(SILENT)) return;
        main.post(() -> {
            if (!id.equals(now) && !now.isEmpty()) return;
            now = "";
            android.util.Log.i("Agente", "tempo: fala de " + (android.os.SystemClock.elapsedRealtime() - began) + " ms, palavras " + words);
            // More of the same answer follows.
            if (!id.endsWith(MORE)) end.run();
        });
    }
}
