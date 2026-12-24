package io.github.sumyabazar1.weather;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * When the tide turns, from Open-Meteo's hourly sea level. An estimate: the heights are relative to the mean sea level and
 * not to the Navy's tables, so they are never shown, and the hours are rounded to ten minutes.
 */
final class Tide {
    /** Below this difference, in metres, between the highest and the lowest hour there is no tide worth a line. */
    private static final double LEAST = .15;

    static final class Turn {
        /** In the place's own time. */
        final LocalDateTime when;
        final boolean high;

        Turn(LocalDateTime when, boolean high) {
            this.when = when;
            this.high = high;
        }
    }

    private Tide() { }

    /** level has one value an hour from first on, NaN for an hour without one. Empty for a place without sea. */
    static List<Turn> turns(LocalDateTime first, double[] level) {
        List<Turn> out = new ArrayList<>();
        double least = Double.MAX_VALUE, most = -Double.MAX_VALUE;
        for (double v : level) {
            if (Double.isNaN(v)) continue;
            least = Math.min(least, v);
            most = Math.max(most, v);
        }
        if (most - least < LEAST) return out;
        for (int i = 1; i < level.length - 1; i++) {
            double a = level[i - 1], b = level[i], c = level[i + 1];
            // Two equal hours at the top count once. Every comparison with NaN is false.
            boolean high = b > a && b >= c, low = b < a && b <= c;
            if (!high && !low) continue;
            // The top of the parabola through the three hours, at most half an hour from the middle one.
            double hours = i + (a - c) / (2 * (a - 2 * b + c));
            out.add(new Turn(first.plusMinutes(Math.round(hours * 6) * 10), high));
        }
        return out;
    }

    /** The turns still to come. */
    static List<Turn> after(List<Turn> turns, LocalDateTime now) {
        List<Turn> out = new ArrayList<>();
        for (Turn t : turns) if (t.when.isAfter(now)) out.add(t);
        return out;
    }

    /** "das 9h", "da 1h", "das 15h10" in Portuguese; "15:10" in the other languages. */
    static String hour(LocalDateTime t, boolean portuguese) {
        int h = t.getHour(), m = t.getMinute();
        if (!portuguese) return String.format(java.util.Locale.ROOT, "%02d:%02d", h, m);
        return (h == 1 ? "da " : "das ") + h + "h" + (m == 0 ? "" : String.valueOf(m));
    }
}
