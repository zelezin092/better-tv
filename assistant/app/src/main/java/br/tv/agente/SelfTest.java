package br.tv.agente;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;

/** The whole loop against made-up models on this device: no key, no internet, no quota. */
final class SelfTest {
    final List<String> requests = Collections.synchronizedList(new ArrayList<>());
    final List<String> paths = Collections.synchronizedList(new ArrayList<>());
    final List<String> calls = new ArrayList<>();
    String answeredBy;

    static final String CALL = "{\"role\":\"model\",\"parts\":[{\"functionCall\":{\"name\":\"previsao_do_tempo\",\"id\":\"f1\","
            + "\"args\":{}},\"thoughtSignature\":\"c2ln\"}]}";

    static String reply(String content) {
        return "{\"candidates\":[{\"finishReason\":\"STOP\",\"content\":" + content + "}]}";
    }

    static String says(String text) { return reply("{\"role\":\"model\",\"parts\":[{\"text\":\"" + text + "\"}]}"); }

    /** The first model is out of quota, the second one uses a tool and answers. */
    String run() throws Exception {
        return run(Gemini.AUTO, "vai chover", model -> model.equals("gemini-3.5-flash-lite") ? "429{}"
                : requests.size() < 3 ? reply(CALL) : says("Vai fazer sol."));
    }

    /** models gets a model's name and gives its reply: JSON, or a status and JSON such as 429{}. */
    String run(String choice, String question, Function<String, String> models) throws Exception {
        return with(choice, models, g -> g.ask("agora", question));
    }

    /** The same for the single request of a game or a story. */
    String write(Function<String, String> models) throws Exception {
        return with(Gemini.AUTO, models, g -> g.write("tarefa", "tema", true));
    }

    private interface Use { String of(Gemini g) throws Exception; }

    private String with(String choice, Function<String, String> models, Use use) throws Exception {
        Gemini.forgetRests();
        try (ServerSocket server = new ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))) {
            Thread t = new Thread(() -> {
                try {
                    while (true) {
                        Socket s = server.accept();
                        Thread one = new Thread(() -> serve(s, models));
                        one.setDaemon(true);
                        one.start();
                    }
                } catch (Exception closed) {
                    // The test ended.
                }
            });
            t.setDaemon(true);
            t.start();
            Gemini g = new Gemini("AIzaTeste", "http://127.0.0.1:" + server.getLocalPort(), "YouTube = x", choice, (name, input) -> {
                calls.add(name + ":" + input.get("acao"));
                return "ok";
            });
            g.patienceQuick = g.patienceDeep = 400;
            String said = use.of(g);
            answeredBy = g.answeredBy();
            return said;
        } finally {
            Gemini.forgetRests();
        }
    }

    private void serve(Socket socket, Function<String, String> models) {
        try (Socket s = socket) {
            InputStream in = s.getInputStream();
            ByteArrayOutputStream head = new ByteArrayOutputStream();
            while (!head.toString("ISO-8859-1").endsWith("\r\n\r\n")) {
                int c = in.read();
                if (c < 0) return;
                head.write(c);
            }
            int length = 0;
            for (String line : head.toString("ISO-8859-1").toLowerCase().split("\r\n")) {
                if (line.startsWith("content-length:")) length = Integer.parseInt(line.substring(15).trim());
            }
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            for (int i = 0; i < length; i++) body.write(in.read());
            String path = head.toString("ISO-8859-1").split(" ")[1];
            String model = path.substring(path.lastIndexOf('/') + 1).replace(":generateContent", "");
            paths.add(model);
            requests.add(new String(body.toByteArray(), StandardCharsets.UTF_8));
            String next = models.apply(model);
            String status = next.startsWith("{") ? "200" : next.substring(0, 3);
            byte[] out = (next.startsWith("{") ? next : next.substring(3)).getBytes(StandardCharsets.UTF_8);
            s.getOutputStream().write(("HTTP/1.1 " + status + " X\r\nContent-Type: application/json\r\nConnection: close\r\n"
                    + "Content-Length: " + out.length + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            s.getOutputStream().write(out);
            s.getOutputStream().flush();
        } catch (Exception closed) {
            // The test ended.
        }
    }
}
