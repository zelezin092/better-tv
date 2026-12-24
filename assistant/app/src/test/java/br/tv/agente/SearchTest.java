package br.tv.agente;

import static org.junit.Assert.*;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** How long the sources of a search are waited for. They are sockets on this PC: /500 fails at once, /200/700 answers after 700 ms. */
public class SearchTest {
    private ServerSocket server;

    @Before public void open() throws Exception {
        server = new ServerSocket(0, 20, InetAddress.getLoopbackAddress());
        Thread t = new Thread(() -> {
            while (true) {
                try {
                    Socket s = server.accept();
                    new Thread(() -> serve(s)).start();
                } catch (Exception closed) {
                    return;
                }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    @After public void close() throws Exception { server.close(); }

    private static void serve(Socket socket) {
        try (Socket s = socket) {
            InputStream in = s.getInputStream();
            StringBuilder head = new StringBuilder();
            while (head.indexOf("\r\n\r\n") < 0) head.append((char) in.read());
            String[] path = head.toString().split(" ")[1].split("/");
            if (path.length > 2) Thread.sleep(Long.parseLong(path[2]));
            byte[] body = ("<item><title>Titulo " + path[path.length - 1] + "</title></item>").getBytes(StandardCharsets.UTF_8);
            s.getOutputStream().write(("HTTP/1.1 " + path[1] + " x\r\nContent-Length: " + body.length + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            s.getOutputStream().write(body);
        } catch (Exception gone) {
            // The client hung up.
        }
    }

    private String ask(String... paths) throws Exception {
        String[] urls = new String[paths.length];
        for (int i = 0; i < urls.length; i++) urls[i] = "http://127.0.0.1:" + server.getLocalPort() + paths[i];
        return Search.ask(urls);
    }

    @Test(timeout = 20_000) public void twoFailuresDoNotHurryTheThird() throws Exception {
        assertTrue(ask("/200/1200", "/500", "/500").contains("Titulo 1200"));
    }

    @Test(timeout = 20_000) public void twoAnswersAreEnough() throws Exception {
        long start = System.nanoTime();
        String all = ask("/200/2500", "/200/1", "/200/2");
        assertTrue(all, all.contains("Titulo 1") && all.contains("Titulo 2") && !all.contains("2500"));
        assertTrue((System.nanoTime() - start) / 1_000_000 < 2_000);
    }

    @Test(timeout = 20_000) public void whenAllFailItSaysSoAtOnce() throws Exception {
        long start = System.nanoTime();
        try {
            ask("/500", "/500", "/500");
        } catch (java.io.IOException none) {
            assertTrue((System.nanoTime() - start) / 1_000_000 < 2_000);
            return;
        }
        fail();
    }
}
