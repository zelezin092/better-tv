package br.tv.agente;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Called from the PC over ADB: hand out the public key, take the encrypted API key, run the self test. */
public final class SetupReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = String.valueOf(intent.getAction());
        PendingResult result = goAsync();
        new Thread(() -> {
            String out;
            try {
                L.load(context);
                switch (action) {
                    case "br.tv.agente.PUBLICA": out = KeyVault.publicKey(); break;
                    case "br.tv.agente.CHAVE": {
                        // Without a company it comes from an installer that only knew Gemini.
                        Company company = Company.of(intent.getStringExtra("empresa"));
                        if (!KeyVault.save(context, company, String.valueOf(intent.getStringExtra("dados")))) out = "RECUSADA";
                        else {
                            // Whoever sends a key wants to use it.
                            company.choose(context);
                            company.refresh(context);
                            out = "GUARDADA " + company.id + (Gemini.check(company, KeyVault.read(context, company), null) == null ? " ACEITA" : " NAO_ACEITA");
                        }
                        break;
                    }
                    case "br.tv.agente.TESTE":
                        SelfTest test = new SelfTest();
                        out = test.run() + " | " + test.calls + " | " + test.paths;
                        break;
                    case "br.tv.agente.FRASE":
                        VoiceActivity.rehearsal = intent.getStringExtra("pergunta");
                        out = "OK";
                        break;
                    case "br.tv.agente.TEMPO": {
                        // Uses one or two of the day's free questions.
                        long t0 = android.os.SystemClock.elapsedRealtime();
                        String modelo = intent.getStringExtra("modelo");
                        Company company = Company.chosen(context);
                        Gemini g = new Gemini(company, company.known(context), KeyVault.read(context, company), null, TvTools.apps(context),
                                modelo == null ? Gemini.AUTO : modelo, (name, input) -> name.equals(Skills.SEARCH)
                                ? Search.run(String.valueOf(input.get("busca")), String.valueOf(input.get("periodo"))) : "ok");
                        g.forced = intent.getStringExtra("nivel");
                        g.city = City.asked(context);
                        g.warm();
                        long t1 = android.os.SystemClock.elapsedRealtime();
                        String said = g.ask(VoiceActivity.now(), String.valueOf(intent.getStringExtra("pergunta")));
                        out = "preparo " + (t1 - t0) + " ms; total " + (android.os.SystemClock.elapsedRealtime() - t1)
                                + " ms; " + g.timing + "=> " + said;
                        break;
                    }
                    case "br.tv.agente.PAINEL": {
                        // The lines Home would get in another country and language; nothing chosen by the owner changes.
                        String country = String.valueOf(intent.getStringExtra("pais"));
                        StringBuilder lines = new StringBuilder();
                        try {
                            L.set(java.util.Locale.forLanguageTag(String.valueOf(intent.getStringExtra("lingua"))), n -> context.getAssets().open("lingua/" + n));
                            for (String[] r : Painel.money(country)) lines.append(String.join(" | ", r)).append(" || ");
                            for (String[] r : Painel.holidays(country, java.time.LocalDate.now())) lines.append(String.join(" | ", r));
                            // As if this were the file of the latest release.
                            String released = intent.getStringExtra("versoes");
                            if (released != null && Updates.newer(released, a -> Updates.installed(context, a))) lines.append(" || ").append(String.join(" | ", Updates.line()));
                        } finally {
                            L.load(context);
                        }
                        out = lines.toString();
                        break;
                    }
                    default: out = "?";
                }
            } catch (Throwable e) {
                out = "ERRO " + e;
            }
            result.setResultData(out);
            result.finish();
        }).start();
    }
}
