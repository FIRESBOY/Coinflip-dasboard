package com.iamsilentyt.cfassistant.core;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns server chat lines into coinflip results. No Minecraft classes, so it is unit-testable. */
public final class ChatParser {

    public static final class Result {
        public boolean win;
        public double amount;
        public String opponent = "";
    }

    private static final Pattern AMOUNT = Pattern.compile("(?i)^[^A-Za-z]*amount\\s*(?:bet|won|lost|wagered)?\\s*:\\s*(.+)$");
    private static final Pattern WINNER = Pattern.compile("(?i)^[^A-Za-z]*winner\\s*:\\s*(\\S+)");
    private static final Pattern LOSER = Pattern.compile("(?i)^[^A-Za-z]*loser\\s*:\\s*(\\S+)");
    private static final Pattern MONEY = Pattern.compile("(\\d[\\d,]*(?:\\.\\d+)?)\\s*([kmbtKMBT])?");

    private boolean active;
    private long activeAt;
    private double amount = Double.NaN;
    private String winner, loser;

    private void reset() { active = false; amount = Double.NaN; winner = null; loser = null; }

    public static String clean(String raw) {
        return raw.replaceAll("[\\p{Cntrl}\\uE000-\\uF8FF\\u00A0]", " ").replaceAll("\\s+", " ").trim();
    }

    public static String norm(String name) {
        return name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("^[.*+]+", "");
    }

    public static double parseMoney(String s) {
        Matcher m = MONEY.matcher(s.replace("$", ""));
        if (!m.find()) return Double.NaN;
        double v;
        try { v = Double.parseDouble(m.group(1).replace(",", "")); } catch (NumberFormatException e) { return Double.NaN; }
        String u = m.group(2);
        if (u != null) {
            switch (u.toLowerCase(Locale.ROOT)) {
                case "k": v *= 1e3; break;
                case "m": v *= 1e6; break;
                case "b": v *= 1e9; break;
                case "t": v *= 1e12; break;
                default: break;
            }
        }
        return v;
    }

    /** Feed one chat line. Returns a Result when a coinflip involving {@code me} has finished. */
    public Result feed(String raw, String me, Profile p, long now) {
        String line = clean(raw);
        if (line.isEmpty()) return null;
        String meN = norm(me);

        if (p.useSummary) {
            String low = line.toLowerCase(Locale.ROOT);
            if (low.contains("game summary")) { reset(); active = true; activeAt = now; return null; }
            if (active && now - activeAt > 8000) reset();
            if (active) {
                Matcher m = AMOUNT.matcher(line);
                if (m.find()) amount = parseMoney(m.group(1));
                m = WINNER.matcher(line);
                if (m.find()) winner = m.group(1);
                m = LOSER.matcher(line);
                if (m.find()) loser = m.group(1);
                if (!Double.isNaN(amount) && winner != null && loser != null) {
                    Result r = null;
                    if (norm(winner).equals(meN)) { r = new Result(); r.win = true; r.opponent = loser; }
                    else if (norm(loser).equals(meN)) { r = new Result(); r.win = false; r.opponent = winner; }
                    if (r != null) r.amount = amount;
                    reset();
                    return r;
                }
                return null;
            }
        }

        for (Pattern pt : p.versus()) {
            Matcher m = pt.matcher(line);
            if (m.find()) {
                double a = parseMoney(m.group("amount"));
                String w = m.group("w"), l = m.group("l");
                Result r = new Result();
                r.amount = Double.isNaN(a) ? 0 : a;
                if (norm(w).equals(meN)) { r.win = true; r.opponent = l; return r; }
                if (norm(l).equals(meN)) { r.win = false; r.opponent = w; return r; }
            }
        }
        for (Pattern pt : p.wins()) {
            Matcher m = pt.matcher(line);
            if (m.find()) return simple(true, m);
        }
        for (Pattern pt : p.losses()) {
            Matcher m = pt.matcher(line);
            if (m.find()) return simple(false, m);
        }
        return null;
    }

    private static Result simple(boolean win, Matcher m) {
        Result r = new Result();
        r.win = win;
        double a = Double.NaN;
        try { a = parseMoney(m.group("amount")); } catch (IllegalArgumentException ignored) { }
        r.amount = Double.isNaN(a) ? 0 : a;
        try { String o = m.group("opponent"); if (o != null) r.opponent = o; } catch (IllegalArgumentException ignored) { }
        return r;
    }
}
