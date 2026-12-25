package com.gathin.tvhome;

/** Local change: how an option of the settings shares its width. Words in another language may be twice as long. */
final class RowFit {
    private RowFit() { }

    /** The value has all that the name and the least of a slider's bar leave, and never less than its fair part. */
    static int value(int inner, int name, int wanted, int bar, int fair) { return Math.min(wanted, Math.max(fair, inner - name - bar)); }

    /** The bar gives way to the words, down to the least it can be. */
    static int bar(int inner, int name, int value, int least, int most) { return Math.max(least, Math.min(most, inner - name - value)); }
}
