package com.iamsilentyt.cfassistant.core;

import java.util.Locale;

public final class Fmt {
    private Fmt() {}

    private static String trim(double v) {
        String s = String.format(Locale.ROOT, "%.2f", v);
        s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s;
    }

    /** 1490000 -> 1.49M, 1900 -> 1,900 */
    public static String money(double v) {
        double a = Math.abs(v);
        if (a < 10000) return String.format(Locale.ROOT, "%,d", Math.round(a));
        String[] u = {"", "K", "M", "B", "T"};
        int i = 0;
        while (a >= 1000 && i < 4) { a /= 1000; i++; }
        return trim(a) + u[i];
    }

    public static String signedMoney(double v) { return (v >= 0 ? "+$" : "-$") + money(v); }
    public static String signedPlain(double v) { return (v >= 0 ? "+" : "-") + money(v); }
    public static String pct(double v) { return String.format(Locale.ROOT, "%.1f%%", v); }
    public static String signedPct(double v) { return String.format(Locale.ROOT, "%+.1f%%", v); }

    public static String ago(long ms) {
        long s = Math.max(0, ms / 1000);
        if (s < 60) return s + "s ago";
        if (s < 3600) return (s / 60) + "m ago";
        if (s < 86400) return (s / 3600) + "h ago";
        return (s / 86400) + "d ago";
    }

    /** "play.bananasmp.net:25565" -> "play.bananasmp.net" */
    public static String host(String addr) {
        if (addr == null) return "unknown";
        String h = addr.toLowerCase(Locale.ROOT).trim();
        int c = h.lastIndexOf(':');
        if (c > 0 && h.indexOf(':') == c) h = h.substring(0, c);
        return h;
    }

    /** "play.bananasmp.net" -> "bananasmp.net" for tight table columns */
    public static String shortHost(String h) {
        if (h == null) return "";
        return h.startsWith("play.") ? h.substring(5) : h;
    }
}
