package br.tv.agente;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Map;

public class UpdatesTest {
    private static boolean newer(String released, long launcher, long assistant, long weather) {
        Map<String, Long> here = Map.of("com.gathin.tvhome", launcher, "br.tv.agente", assistant, "br.tv.clima", weather);
        return Updates.newer(released, here::get);
    }

    @Test public void oneOlderAppIsEnough() {
        String released = "{\"launcher\": 30, \"assistant\": 26, \"weather\": 10}";
        assertTrue(newer(released, 29, 26, 10));
        assertFalse(newer(released, 30, 26, 10));
        assertFalse(newer(released, 31, 27, 11));
    }

    @Test public void anAppThatIsNotOnTheTvDoesNotCount() { assertFalse(newer("{\"assistant\": 26}", 29, 0, 10)); }

    @Test public void anythingElseSaysNothing() {
        for (String s : new String[] {"", "<html>", "{}", "[1]", "{\"launcher\": \"new\"}"}) assertFalse(s, newer(s, 29, 26, 10));
    }
}
