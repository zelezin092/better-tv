package br.tv.agente;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/** Which model answers, how the agent talks, and its key. The left side explains the option in focus. */
public final class SettingsActivity extends Activity {
    private static final int FILL = ViewGroup.LayoutParams.MATCH_PARENT, WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<View> entering = new ArrayList<>();
    private SharedPreferences options;
    private FrameLayout root, stage;
    private LinearLayout rows;
    private View glide, sheet, beforeSheet;
    private TextView help;
    private WaveView wave;
    private TextToSpeech voice;
    private boolean voiceReady;
    private final Runnable sample = this::sample;
    /** The voice being tried in the list, or -1 for the chosen one. */
    private int trying = -1;
    private java.util.List<android.speech.tts.Voice> others = java.util.List.of();
    /** What waits for the voice engine to be ready. */
    private Runnable wanted;
    private Row agenda, agendaHome;

    /** One option: its name and, on the right, what it is set to. */
    private final class Row extends LinearLayout {
        final TextView name, value;
        final Track track;
        String about;

        Row(String label, boolean switcher, boolean slider) {
            super(SettingsActivity.this);
            Context c = getContext();
            setGravity(Gravity.CENTER_VERTICAL);
            setPaddingRelative(Ui.dp(c, 24), 0, Ui.dp(c, 24), 0);
            setFocusable(true);
            setClickable(true);
            setDefaultFocusHighlightEnabled(false);
            name = Ui.text(c, 19, Ui.PAPER, R.font.outfit_regular);
            name.setText(label);
            addView(name, new LayoutParams(0, WRAP, 1));
            track = switcher || slider ? new Track(c, slider) : null;
            value = Ui.text(c, 17, Ui.MUTED, R.font.outfit_regular);
            value.setGravity(Gravity.END);
            if (slider) {
                addView(track, new LayoutParams(Ui.dp(c, 150), Ui.dp(c, 28)));
                addView(value, new LayoutParams(Ui.dp(c, 58), WRAP));
            } else if (switcher) addView(track, new LayoutParams(Ui.dp(c, 48), Ui.dp(c, 28)));
            else addView(value);
            setOnFocusChangeListener((v, on) -> {
                name.setTextColor(on ? Ui.INK : Ui.PAPER);
                value.setTextColor(on ? 0xCC0B0E14 : Ui.MUTED);
                if (track != null) track.focused(on);
                if (on) {
                    glideTo(this);
                    if (about != null && !about.contentEquals(help.getText())) Ui.swap(help, about, null);
                }
            });
        }
    }

    /** A switch, or a bar with a knob, whose knob slides to its new place. */
    private static final class Track extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean slider;
        private float at;
        private boolean focused;
        private ValueAnimator move;

        Track(Context c, boolean slider) {
            super(c);
            this.slider = slider;
        }

        void focused(boolean on) {
            focused = on;
            invalidate();
        }

        void to(float place, boolean animate) {
            if (move != null) move.cancel();
            if (!animate) {
                at = place;
                invalidate();
                return;
            }
            move = ValueAnimator.ofFloat(at, place).setDuration(260);
            move.setInterpolator(Ui.SETTLE);
            move.addUpdateListener(a -> {
                at = (float) a.getAnimatedValue();
                invalidate();
            });
            move.start();
        }

        @Override
        protected void onDraw(Canvas c) {
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) c.scale(-1, 1, getWidth() / 2f, 0);
            float h = getHeight(), w = getWidth(), r = h * (slider ? .32f : .34f), pad = h / 2;
            float x = pad + (w - 2 * pad) * at, half = slider ? h * .07f : h / 2;
            int on = focused ? 0xFFC2571F : Ui.LIGHT, off = focused ? 0x330B0E14 : 0x33F6F1EA;
            paint.setColor(off);
            c.drawRoundRect(slider ? pad : 0, h / 2 - half, slider ? w - pad : w, h / 2 + half, half, half, paint);
            paint.setColor(on);
            if (slider) c.drawRoundRect(pad, h / 2 - half, x, h / 2 + half, half, half, paint);
            else {
                paint.setAlpha(Math.round(255 * Math.max(0, Math.min(1, at))));
                c.drawRoundRect(0, 0, w, h, half, half, paint);
                paint.setColor(focused || at < .5f ? Ui.PAPER : Ui.INK);
            }
            c.drawCircle(x, h / 2, r, paint);
        }
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        options = getSharedPreferences("opcoes", MODE_PRIVATE);
        L.load(this);
        Ui.direction(this);
        root = new FrameLayout(this);
        wave = new WaveView(this);
        FrameLayout.LayoutParams low = new FrameLayout.LayoutParams(Ui.dp(this, 380), Ui.dp(this, 130), Gravity.BOTTOM | Gravity.START);
        low.bottomMargin = Ui.dp(this, 30);
        root.addView(wave, low);

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPaddingRelative(Ui.dp(this, 56), Ui.dp(this, 64), 0, 0);
        TextView title = Ui.text(this, 42, Ui.PAPER, R.font.outfit_light);
        title.setText(L.t("Agente"));
        side.addView(title);
        help = Ui.text(this, 17, Ui.MUTED, R.font.outfit_regular);
        help.setLineSpacing(0, 1.18f);
        help.setPaddingRelative(0, Ui.dp(this, 14), 0, 0);
        side.addView(help);
        root.addView(side, new FrameLayout.LayoutParams(Ui.dp(this, 350), FILL));

        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFocusable(false);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.setFadingEdgeLength(Ui.dp(this, 44));
        stage = new FrameLayout(this);
        stage.setPaddingRelative(0, Ui.dp(this, 52), 0, Ui.dp(this, 48));
        glide = new View(this);
        glide.setBackground(Ui.box(this, Ui.PAPER, 18));
        stage.addView(glide, new FrameLayout.LayoutParams(FILL, Ui.dp(this, 54)));
        glide.setAlpha(0);
        rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        stage.addView(rows);
        scroll.addView(stage);
        FrameLayout.LayoutParams right = new FrameLayout.LayoutParams(FILL, FILL);
        right.setMarginStart(Ui.dp(this, 410));
        right.setMarginEnd(Ui.dp(this, 56));
        root.addView(scroll, right);
        setContentView(root);

        addCompany();
        addModel();
        refreshModels();
        addSpeech();
        addAgenda();
        addUpdates();
        addKeys();
        rows.getChildAt(0).requestFocus();
        for (int i = 0; i < entering.size(); i++) {
            View v = entering.get(i);
            v.setAlpha(0);
            v.setTranslationX(Ui.away(this, 36));
            v.animate().alpha(v == agendaHome && !Agenda.on(this) ? .45f : 1).translationX(0).setStartDelay(60 + i * 45L).setDuration(420).setInterpolator(Ui.SETTLE);
        }
    }

    private Row row(String label, boolean switcher, boolean slider, String about, Runnable click) {
        Row r = new Row(label, switcher, slider);
        r.about = about;
        r.setOnClickListener(v -> click.run());
        rows.addView(r, new LinearLayout.LayoutParams(FILL, Ui.dp(this, 54)));
        entering.add(r);
        return r;
    }

    /** The highlight is one shape that travels between the options. */
    private void glideTo(View row) {
        Runnable go = () -> {
            float y = row.getTop();
            if (glide.getAlpha() == 0) {
                glide.setTranslationY(y);
                glide.animate().alpha(1).setDuration(260);
            } else glide.animate().alpha(1).translationY(y).setDuration(300).setInterpolator(Ui.SETTLE);
        };
        if (row.isLaidOut()) go.run();
        else row.post(go);
    }

    private void addCompany() {
        Row[] r = new Row[1];
        r[0] = row(L.t("Empresa da IA"), false, false, L.t("De quem é a inteligência artificial que responde. Cada empresa tem a sua chave, enviada pelo computador com o arquivo CHANGE-KEY."), () -> {
            int n = Company.ALL.length, now = 0;
            String[] names = new String[n], hints = new String[n];
            for (int i = 0; i < n; i++) {
                Company c = Company.ALL[i];
                names[i] = c.name;
                hints[i] = KeyVault.has(this, c) ? L.t("chave guardada") : c.free ? L.t("grátis, com limites") : L.t("paga");
                if (c == Company.chosen(this)) now = i;
            }
            sheet(L.t("Empresa da IA"), null, names, hints, now, null, which -> {
                Company.ALL[which].choose(this);
                r[0].value.setText(Company.ALL[which].name);
                showModel.run();
                showKey.run();
                refreshModels();
            });
        });
        r[0].value.setText(Company.chosen(this).name);
    }

    /** The company's list for the next time the models are shown. */
    private void refreshModels() {
        Company company = Company.chosen(this);
        android.content.Context app = getApplicationContext();
        if (!company.google() && KeyVault.has(this, company)) new Thread(() -> company.refresh(app)).start();
    }

    private void addModel() {
        Row[] r = new Row[1];
        String rest = L.t("Se a cota dele acabar, o agente avisa. No Automático, outro modelo responde.");
        showModel = () -> {
            Company company = Company.chosen(this);
            String model = company.model(this);
            Gemini.Model m = company.google() ? Gemini.model(model) : model.equals(Gemini.AUTO) ? null : company.entry(model);
            r[0].value.setText(m == null ? L.t("Automático") : company.google() ? m.label : Company.brief(m.id));
            r[0].about = m != null ? company.google() ? L.t(m.about) + " " + rest : rest
                    : company.google() ? L.t("O Automático usa o melhor dos modelos rápidos e o faz pensar mais quando a pergunta é difícil. Se ele demorar ou ficar sem cota, outro responde.")
                    : L.t("O Automático usa os modelos rápidos da %1$s. Se um falhar ou demorar, outro responde.", company.name);
        };
        r[0] = row(L.t("Modelo"), false, false, null, () -> {
            Company company = Company.chosen(this);
            java.util.List<String> ids = new ArrayList<>();
            if (company.google()) for (Gemini.Model m : Gemini.MODELS) ids.add(m.id);
            else ids.addAll(company.known(this));
            if (ids.isEmpty()) ids.addAll(java.util.Arrays.asList(company.auto));
            String chosen = company.model(this);
            if (!company.google() && !chosen.equals(Gemini.AUTO) && !ids.contains(chosen)) ids.add(0, chosen);
            int n = ids.size(), now = 0;
            String[] names = new String[n + 1], hints = new String[n + 1];
            names[0] = L.t("Automático");
            hints[0] = L.t("recomendado");
            for (int i = 0; i < n; i++) {
                names[i + 1] = company.google() ? Gemini.MODELS[i].label : Company.brief(ids.get(i));
                hints[i + 1] = company.google() ? L.t(Gemini.MODELS[i].hint) : "";
                if (ids.get(i).equals(chosen)) now = i + 1;
            }
            sheet(L.t("Modelo"), null, names, hints, now, null, which -> {
                company.setModel(this, which == 0 ? Gemini.AUTO : ids.get(which - 1));
                showModel.run();
                Ui.swap(help, r[0].about, null);
            });
        });
        showModel.run();
    }

    private void addSpeech() {
        Row[] r = new Row[2];
        r[0] = row(L.t("Falar as respostas"), true, false, L.t("Com a voz desligada, a resposta aparece só na tela."), () -> {
            boolean on = !options.getBoolean("falar", true);
            options.edit().putBoolean("falar", on).commit();
            r[0].track.to(on ? 1 : 0, true);
        });
        r[0].track.to(options.getBoolean("falar", true) ? 1 : 0, false);
        Row[] kind = new Row[1];
        kind[0] = row(L.t("Voz"), false, false, L.t("São vozes que já estão na TV e falam sem depender da internet. Na lista, pare em uma para ouvir."), () -> {
            if (!L.pt()) {
                showOtherVoices(kind[0]);
                return;
            }
            String[] names = new String[Voices.ALL.length], hints = new String[Voices.ALL.length];
            for (int i = 0; i < names.length; i++) {
                names[i] = Voices.ALL[i][1];
                hints[i] = Voices.ALL[i][2];
            }
            sheet(L.t("Voz"), null, names, hints, Voices.chosen(options), i -> {
                trying = i;
                main.removeCallbacks(sample);
                main.postDelayed(sample, 500);
            }, i -> {
                options.edit().putString(Voices.KEY, Voices.ALL[i][0]).commit();
                kind[0].value.setText(Voices.ALL[i][1]);
            });
        });
        kind[0].value.setText(L.pt() ? Voices.ALL[Voices.chosen(options)][1] : options.getString(Voices.KEY + L.code() + "_nome", L.t("a voz padrão")));
        r[1] = row(L.t("Velocidade da voz"), false, true, L.t("Use as setas para os lados para deixar a voz mais lenta ou mais rápida. Você ouve um exemplo a cada mudança. OK repete o exemplo."), () -> main.post(sample));
        showSpeed(r[1], false);
        r[1].setOnKeyListener((v, key, e) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            if (e.getAction() != KeyEvent.ACTION_DOWN) return true;
            float before = Speed.of(options), after = Speed.step(before, (key == KeyEvent.KEYCODE_DPAD_RIGHT) != L.rtl());
            if (after == before) return true;
            options.edit().putFloat(Speed.KEY, after).commit();
            showSpeed(r[1], true);
            main.removeCallbacks(sample);
            main.postDelayed(sample, 450);
            return true;
        });
        addTone();
    }

    /** In the other languages the list is whatever the TV's voice engine has. */
    private void showOtherVoices(Row row) {
        if (!voiceReady) {
            wanted = () -> showOtherVoices(row);
            sample();
            return;
        }
        others = Voices.others(voice);
        String[] names = new String[others.size() + 1], hints = new String[names.length];
        names[0] = L.t("a voz padrão");
        hints[0] = L.locale().getDisplayLanguage(L.locale());
        int now = 0;
        for (int i = 1; i < names.length; i++) {
            android.speech.tts.Voice v = others.get(i - 1);
            names[i] = L.t("Voz %1$d", i);
            hints[i] = v.getLocale().getDisplayCountry(L.locale());
            if (v.getName().equals(options.getString(Voices.KEY + L.code(), ""))) now = i;
        }
        sheet(L.t("Voz"), null, names, hints, now, i -> {
            trying = i;
            main.removeCallbacks(sample);
            main.postDelayed(sample, 500);
        }, i -> {
            options.edit().putString(Voices.KEY + L.code(), i == 0 ? "" : others.get(i - 1).getName())
                    .putString(Voices.KEY + L.code() + "_nome", names[i]).commit();
            row.value.setText(names[i]);
        });
    }

    private void addTone() {
        Row r = row(L.t("Tom da voz"), false, true, L.t("Deixa a voz escolhida mais grave, para a esquerda, ou mais aguda, para a direita."), () -> main.post(sample));
        showTone(r, false);
        r.setOnKeyListener((v, key, e) -> {
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            if (e.getAction() != KeyEvent.ACTION_DOWN) return true;
            float before = Voices.tone(options), after = Voices.clean(before + ((key == KeyEvent.KEYCODE_DPAD_RIGHT) != L.rtl() ? .1f : -.1f));
            if (after == before) return true;
            options.edit().putFloat(Voices.TONE, after).commit();
            showTone(r, true);
            main.removeCallbacks(sample);
            main.postDelayed(sample, 450);
            return true;
        });
    }

    private void showTone(Row r, boolean animate) {
        float t = Voices.tone(options);
        r.value.setText(Voices.toneLabel(t));
        r.track.to((t - Voices.LOWEST) / (Voices.HIGHEST - Voices.LOWEST), animate);
    }

    /** The calendar of the Google account on this TV. Both start off: what is in it shows to whoever is watching. */
    private void addAgenda() {
        Row[] city = new Row[1];
        city[0] = row(L.t("Usar a minha cidade"), true, false, aboutCity(null), () -> {
            boolean on = !City.on(this);
            options.edit().putBoolean(City.ON, on).commit();
            city[0].track.to(on ? 1 : 0, true);
        });
        city[0].track.to(City.on(this) ? 1 : 0, false);
        // The weather app may have to start before it answers.
        new Thread(() -> {
            City here = City.of(this);
            if (here != null) runOnUiThread(() -> {
                city[0].about = aboutCity(here);
                if (city[0].isFocused()) Ui.swap(help, city[0].about, null);
            });
        }).start();
        agenda = row(L.t("Agenda do Google"), true, false, "", () -> {
            if (Agenda.on(this)) setAgenda(false);
            else if (Agenda.allowed(this)) setAgenda(true);
            else requestPermissions(new String[] {android.Manifest.permission.READ_CALENDAR}, 1);
        });
        agendaHome = row(L.t("Agenda na tela inicial"), true, false, L.t("Mostra os próximos compromissos de hoje e de amanhã embaixo do relógio, junto com o clima. Quem estiver na sala também vê."), () -> {
            if (!Agenda.on(this)) return;
            options.edit().putBoolean(Agenda.HOME, !options.getBoolean(Agenda.HOME, false)).commit();
            showAgenda(true);
        });
        showAgenda(false);
    }

    private static String aboutCity(City here) {
        return L.t("Vai junto com as perguntas, para notícias e lugares de perto. A cidade é a do app Clima: %1$s.", here == null ? L.t("nenhuma ainda") : here.name);
    }

    /** Whether Home says that a newer better-tv is out. */
    private void addUpdates() {
        Row[] r = new Row[1];
        r[0] = row(L.t("Avisar versão nova"), true, false, L.t("Uma vez por dia, a TV pergunta ao GitHub se saiu uma versão nova e avisa na tela inicial. Nada sobre você é enviado."), () -> {
            boolean on = !Updates.on(this);
            options.edit().putBoolean(Updates.ON, on).commit();
            r[0].track.to(on ? 1 : 0, true);
            getContentResolver().notifyChange(AgendaProvider.CHANGED, null);
        });
        r[0].track.to(Updates.on(this) ? 1 : 0, false);
    }

    private void setAgenda(boolean on) {
        options.edit().putBoolean(Agenda.ON, on).commit();
        showAgenda(true);
    }

    private void showAgenda(boolean animate) {
        boolean on = Agenda.on(this);
        String who = "";
        try {
            if (on) who = Agenda.accounts(this);
        } catch (RuntimeException e) {
            // The calendar is not there; the switch still works.
        }
        agenda.about = (who.isEmpty() ? L.t("Usa a conta Google que já está nesta TV.") + " " : L.t("Conta: %1$s.", who) + " ")
                + Company.chosen(this).in(L.t("Pergunte: minha agenda de hoje, de amanhã ou da semana. A agenda é lida só aqui e não vai para o Gemini."));
        agenda.track.to(on ? 1 : 0, animate);
        agendaHome.track.to(on && options.getBoolean(Agenda.HOME, false) ? 1 : 0, animate);
        agendaHome.setAlpha(on ? 1 : .45f);
        if (animate && agenda.isFocused()) Ui.swap(help, agenda.about, null);
        getContentResolver().notifyChange(AgendaProvider.CHANGED, null);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] names, int[] granted) {
        if (Agenda.allowed(this)) setAgenda(true);
        else Ui.swap(help, L.t("Sem a permissão, o agente não lê a agenda. Aperte OK de novo para permitir."), null);
    }

    private void showSpeed(Row r, boolean animate) {
        float s = Speed.of(options);
        r.value.setText(Speed.label(s));
        r.track.to((s - Speed.MIN) / (Speed.MAX - Speed.MIN), animate);
    }

    /** Write the rows again for the company in use. */
    private Runnable showModel, showKey;

    private void addKeys() {
        String googles = L.t("No plano grátis, o Google limita o uso por dia, usa as perguntas para melhorar os produtos dele e pessoas podem lê-las. Nas pesquisas, as palavras da busca vão para o Google Notícias e o Bing. Não fale dados pessoais.");
        Row[] r = new Row[2];
        r[0] = row("", false, false, null, () -> {
            Company company = Company.chosen(this);
            if (!KeyVault.has(this, company)) return;
            sheet(company.in(L.t("Apagar a chave do Gemini?")), L.t("O agente para de responder até você enviar outra pelo computador."),
                    new String[] {L.t("Cancelar"), L.t("Apagar")}, null, 0, null, which -> {
                        if (which == 0) return;
                        KeyVault.remove(this, company);
                        showKey.run();
                    });
        });
        showKey = () -> {
            Company company = Company.chosen(this);
            boolean has = KeyVault.has(this, company);
            String terms = company.google() ? googles : L.t("As perguntas vão para a %1$s. Veja no site dela o que ela guarda e quanto cobra. Nas pesquisas, as palavras da busca vão para o Google Notícias e o Bing. Não fale dados pessoais.", company.name);
            r[0].name.setText(company.in(L.t("Chave do Gemini")));
            r[0].value.setText(has ? L.t("guardada") : L.t("falta enviar"));
            r[0].about = has ? terms : L.t("Envie a chave pelo computador, com o arquivo CHANGE-KEY.") + " " + terms;
        };
        showKey.run();
        if (!KeyVault.hasOld(this)) return;
        r[1] = row(L.t("Chave antiga do Claude"), false, false, L.t("O agente não usa mais esta chave. Aperte OK para apagá-la desta TV."),
                () -> sheet(L.t("Apagar a chave do Claude?"), L.t("Ela sai desta TV. No Claude Console ela continua existindo."),
                        new String[] {L.t("Cancelar"), L.t("Apagar")}, null, 0, null, which -> {
                            if (which == 0) return;
                            KeyVault.removeOld(this);
                            r[0].requestFocus();
                            r[1].setFocusable(false);
                            r[1].animate().alpha(0).translationX(Ui.away(this, 36)).setStartDelay(0).setDuration(240)
                                    .withEndAction(() -> rows.removeView(r[1]));
                        }));
        r[1].value.setText(L.t("sem uso"));
    }

    /** A list of choices that slides in from the right, over the options. */
    private void sheet(String title, String text, String[] names, String[] hints, int now, IntConsumer tried, IntConsumer pick) {
        if (sheet != null) return;
        beforeSheet = getCurrentFocus();
        FrameLayout cover = new FrameLayout(this);
        cover.setBackgroundColor(0xB3000000);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setBackgroundColor(0xFF161B26);
        panel.setClipToPadding(false);
        panel.setPaddingRelative(Ui.dp(this, 36), 0, Ui.dp(this, 36), 0);
        TextView head = Ui.text(this, 27, Ui.PAPER, R.font.outfit_light);
        head.setText(title);
        head.setPaddingRelative(Ui.dp(this, 20), 0, 0, Ui.dp(this, 12));
        panel.addView(head);
        if (text != null) {
            TextView t = Ui.text(this, 16, Ui.MUTED, R.font.outfit_regular);
            t.setText(text);
            t.setPaddingRelative(Ui.dp(this, 20), 0, 0, Ui.dp(this, 18));
            panel.addView(t);
        }
        View first = null;
        for (int i = 0; i < names.length; i++) {
            int which = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setPaddingRelative(Ui.dp(this, 20), 0, Ui.dp(this, 20), 0);
            item.setFocusable(true);
            item.setClickable(true);
            item.setDefaultFocusHighlightEnabled(false);
            TextView name = Ui.text(this, 18, i == now && hints != null ? Ui.LIGHT : Ui.PAPER, R.font.outfit_regular);
            name.setText(names[i]);
            name.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);   // "Gemini" in an Arabic list too
            item.addView(name);
            TextView hint = Ui.text(this, 14, Ui.MUTED, R.font.outfit_regular);
            if (hints != null) {
                hint.setText(i != now ? hints[i] : hints[i].isEmpty() ? L.t("em uso") : hints[i] + ", " + L.t("em uso"));
                if (hint.length() == 0) hint.setVisibility(View.GONE);
                item.addView(hint);
            }
            int plain = name.getCurrentTextColor();
            item.setOnFocusChangeListener((v, on) -> {
                v.setBackground(on ? Ui.box(this, Ui.PAPER, 16) : null);
                if (on && tried != null) tried.accept(which);
                name.setTextColor(on ? Ui.INK : plain);
                hint.setTextColor(on ? 0xB30B0E14 : Ui.MUTED);
                v.animate().scaleX(on ? 1.03f : 1).scaleY(on ? 1.03f : 1).setDuration(260).setInterpolator(Ui.SETTLE);
            });
            item.setOnClickListener(v -> {
                closeSheet();
                pick.accept(which);
            });
            panel.addView(item, new LinearLayout.LayoutParams(FILL, Ui.dp(this, hints == null ? 52 : 60)));
            if (i == now) first = item;
        }
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Ui.dp(this, 400), FILL, Gravity.END);
        // A company may have more models than fit on the screen.
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF161B26);
        scroll.setFillViewport(true);
        scroll.setFocusable(false);
        scroll.setVerticalScrollBarEnabled(false);
        panel.setPaddingRelative(Ui.dp(this, 36), Ui.dp(this, 40), Ui.dp(this, 36), Ui.dp(this, 40));
        scroll.addView(panel, new ScrollView.LayoutParams(FILL, WRAP));
        cover.addView(scroll, lp);
        rows.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        root.addView(cover, new FrameLayout.LayoutParams(FILL, FILL));
        sheet = cover;
        if (first != null) first.requestFocus();
        cover.setAlpha(0);
        cover.animate().alpha(1).setDuration(200);
        scroll.setTranslationX(Ui.away(this, 140));
        scroll.animate().translationX(0).setDuration(420).setInterpolator(Ui.SETTLE);
    }

    private void closeSheet() {
        View old = sheet;
        if (old == null) return;
        sheet = null;
        trying = -1;
        main.removeCallbacks(sample);
        rows.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        if (beforeSheet != null) beforeSheet.requestFocus();
        old.animate().alpha(0).setDuration(170).withEndAction(() -> root.removeView(old));
    }

    @Override
    public void onBackPressed() {
        if (sheet != null) closeSheet();
        else super.onBackPressed();
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.fica, R.anim.sai);
    }

    private void sample() {
        if (voice == null) {
            // Posted: on a TV with no voice engine the answer comes from inside the constructor, before voice is set.
            voice = new TextToSpeech(this, result -> main.post(() -> {
                if (voice == null) return;
                if (result != TextToSpeech.SUCCESS) {
                    voice.shutdown();
                    voice = null;   // the next OK tries again
                    wanted = null;
                    Ui.swap(help, L.t("A voz da TV não respondeu."), null);
                    return;
                }
                voice.setOnUtteranceProgressListener(new Beats(main, wave, () -> wave.mode(WaveView.REST)));
                voiceReady = true;
                if (wanted != null) wanted.run();
                else sample();
                wanted = null;
            }));
            return;
        }
        if (!voiceReady) return;
        Voices.apply(voice, options, trying >= 0 && L.pt() ? trying : Voices.chosen(options));
        if (trying > 0 && !L.pt() && trying <= others.size()) Voices.other(voice, others.get(trying - 1).getName());
        else if (trying == 0 && !L.pt()) Voices.other(voice, "");
        wave.mode(WaveView.SPEAK);
        if (voice.speak(L.t("É com esta voz que eu vou responder."), TextToSpeech.QUEUE_FLUSH, null, "exemplo") != TextToSpeech.SUCCESS) {
            wave.mode(WaveView.REST);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        main.removeCallbacks(sample);
        if (voiceReady) voice.stop();
        wave.mode(WaveView.REST);
    }

    @Override
    protected void onDestroy() {
        if (voice != null) voice.shutdown();
        voice = null;
        voiceReady = false;
        super.onDestroy();
    }
}
