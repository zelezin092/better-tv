package com.gathin.tvhome;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class RowFitTest {
    private static final int INNER = 446, LEAST = 70, MOST = 130;

    /** Names and values in dp, as measured: Turkish and Russian "Never", German's long name, French and Portuguese "Off". */
    @Test public void theWordsAreWholeAndNothingOverlaps() {
        int[][] rows = {{226, 94}, {267, 61}, {300, 58}, {222, 71}, {180, 82}, {198, 64}, {162, 58}, {100, 200}};
        for (int[] r : rows) {
            int value = RowFit.value(INNER, r[0], r[1], LEAST, 110), bar = RowFit.bar(INNER, r[0], value, LEAST, MOST);
            assertEquals(r[1], value);
            assertTrue(bar >= LEAST && bar <= MOST);
            assertTrue(r[0] + value + bar <= INNER);
        }
    }

    @Test public void shortOnesKeepTheWholeBar() { assertEquals(MOST, RowFit.bar(INNER, 162, 58, LEAST, MOST)); }

    @Test public void aNameTooLongStillLeavesTheValueItsPart() {
        assertEquals(110, RowFit.value(INNER, 600, 300, LEAST, 110));
        assertEquals(230, RowFit.value(INNER, 600, 300, 0, 230));
        assertEquals(300, RowFit.value(INNER, 100, 300, 0, 230));   // no longer cut at 230 when there is room
    }
}
