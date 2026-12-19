package com.iamsilentyt.cfassistant.core;

import java.util.ArrayList;
import java.util.List;

/** Live pattern string + pattern detector. Descriptive only: every coinflip is independent. */
public final class PatternEngine {
    private PatternEngine() {}

    /** Last n results, oldest first, as "WWLWL". */
    public static String seq(List<BetRecord> b, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = Math.max(0, b.size() - n); i < b.size(); i++) sb.append(b.get(i).win ? 'W' : 'L');
        return sb.toString();
    }

    /** Each entry: {title, detail}. */
    public static List<String[]> detect(List<BetRecord> b) {
        List<String[]> out = new ArrayList<>();
        String s = seq(b, 60);
        int n = s.length();
        if (n < 2) { out.add(new String[]{"Not enough data", "Play a few more coinflips."}); return out; }

        char last = s.charAt(n - 1);
        int run = 1;
        while (run < n && s.charAt(n - 1 - run) == last) run++;
        if (run >= 2) out.add(new String[]{(last == 'W' ? "Win" : "Loss") + " streak x" + run, "Current run of identical results."});

        int alt = 1;
        while (alt < n && s.charAt(n - 1 - alt) != s.charAt(n - alt)) alt++;
        if (alt >= 4) out.add(new String[]{"Alternating x" + alt, "W/L flipping every game."});

        if (n >= 4) {
            String t = s.substring(n - 4);
            if (t.charAt(0) == t.charAt(1) && t.charAt(2) == t.charAt(3) && t.charAt(1) != t.charAt(2))
                out.add(new String[]{"Double pairs (2-2)", "Last four were " + t + "."});
        }

        for (int len = 2; len <= 4; len++) {
            if (n < 2 * len) continue;
            String blk = s.substring(n - len);
            if (blk.equals(s.substring(n - 2 * len, n - len)) && blk.chars().distinct().count() > 1) {
                out.add(new String[]{"Repeating block " + blk, "Same " + len + "-game block twice in a row."});
                break;
            }
        }

        if (n >= 10) {
            String t = s.substring(n - 10);
            long w = t.chars().filter(c -> c == 'W').count();
            if (w >= 7) out.add(new String[]{"Hot: " + w + "/10 wins", "Above average over the last 10."});
            else if (w <= 3) out.add(new String[]{"Cold: " + w + "/10 wins", "Below average over the last 10."});
        }

        if (out.isEmpty()) out.add(new String[]{"No clear pattern", "Results look random, as expected for a 50/50."});
        return out;
    }

    /** {winsAfterWin, gamesAfterWin, winsAfterLoss, gamesAfterLoss} over the whole history. */
    public static int[] conditional(List<BetRecord> b) {
        int[] r = new int[4];
        for (int i = 1; i < b.size(); i++) {
            boolean prev = b.get(i - 1).win, cur = b.get(i).win;
            if (prev) { r[1]++; if (cur) r[0]++; } else { r[3]++; if (cur) r[2]++; }
        }
        return r;
    }

    public static String sanitize(String p) {
        return p == null ? "" : p.toUpperCase().replaceAll("[^WL]", "");
    }

    /** Custom patterns (e.g. "LLL") that the history currently ends with. */
    public static List<String> customMatches(List<BetRecord> b, List<String> patterns) {
        List<String> hit = new ArrayList<>();
        String s = seq(b, 40);
        for (String p : patterns) {
            String q = sanitize(p);
            if (q.length() >= 2 && s.endsWith(q)) hit.add(q);
        }
        return hit;
    }
}
