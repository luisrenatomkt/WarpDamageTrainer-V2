package com.warpdmgtrainer.core;

import java.util.Locale;

/** Formatação em português do Brasil (vírgula decimal). */
public final class Fmt {
    private static final Locale PT_BR = new Locale("pt", "BR");

    private Fmt() {}

    /** Converte pontos de vida em corações: 2 -> "1", 3 -> "1,5". */
    public static String hearts(double points) {
        double h = points / 2.0;
        if (Math.abs(h - Math.rint(h)) < 0.0001) {
            return String.format(PT_BR, "%d", (long) Math.rint(h));
        }
        return String.format(PT_BR, "%.1f", h);
    }

    public static String dec1(double v) { return String.format(PT_BR, "%.1f", v); }

    /** 1750 -> "1,75". */
    public static String seconds(int ms) { return String.format(PT_BR, "%.2f", ms / 1000.0); }

    /** mm:ss.cc */
    public static String duration(long ms) {
        if (ms < 0) ms = 0;
        long m = ms / 60000L;
        long s = (ms / 1000L) % 60L;
        long c = (ms % 1000L) / 10L;
        return String.format(PT_BR, "%02d:%02d.%02d", m, s, c);
    }
}
