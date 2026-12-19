package com.iamsilentyt.cfassistant.core;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

public final class Stats {
    public int total, wins, losses, streakLen, bestWin, bestLoss;
    public boolean streakWin;
    public double winRate, profit, wagered, avg, roi, biggestWin, biggestLoss, avgWin, avgLoss;
    public double rate30 = Double.NaN, rateDelta = Double.NaN;
    public final int[] mWins = new int[12], mLoss = new int[12];
    public final String[] mLabel = new String[12];
    public final double[] daily = new double[10];
    public double[] curve = new double[0];

    public Stats(List<BetRecord> b, long now) {
        double sumW = 0, sumL = 0;
        int run = 0;
        double cum = 0;
        double[] cums = new double[b.size()];
        for (int i = 0; i < b.size(); i++) {
            BetRecord r = b.get(i);
            total++;
            wagered += r.amount;
            if (r.win) { wins++; sumW += r.amount; biggestWin = Math.max(biggestWin, r.amount); }
            else { losses++; sumL += r.amount; biggestLoss = Math.max(biggestLoss, r.amount); }
            profit += r.profit();
            cum += r.profit();
            cums[i] = cum;
            run = (i > 0 && b.get(i - 1).win == r.win) ? run + 1 : 1;
            if (r.win) bestWin = Math.max(bestWin, run); else bestLoss = Math.max(bestLoss, run);
        }
        if (total > 0) { streakLen = run; streakWin = b.get(total - 1).win; }
        winRate = total == 0 ? 0 : 100.0 * wins / total;
        avg = total == 0 ? 0 : wagered / total;
        roi = wagered == 0 ? 0 : 100.0 * profit / wagered;
        avgWin = wins == 0 ? 0 : sumW / wins;
        avgLoss = losses == 0 ? 0 : sumL / losses;

        long day = 86_400_000L;
        int w30 = 0, n30 = 0, wP = 0, nP = 0;
        for (BetRecord r : b) {
            long age = now - r.time;
            if (age >= 0 && age < 30 * day) { n30++; if (r.win) w30++; }
            else if (age >= 30 * day && age < 60 * day) { nP++; if (r.win) wP++; }
        }
        if (n30 > 0) rate30 = 100.0 * w30 / n30;
        if (n30 > 0 && nP > 0) rateDelta = rate30 - 100.0 * wP / nP;

        for (int k = 0; k < 10; k++) {
            long end = now - (long) (9 - k) * 3 * day, start = end - 30 * day;
            int n = 0, w = 0;
            for (BetRecord r : b) if (r.time >= start && r.time <= end) { n++; if (r.win) w++; }
            daily[k] = n == 0 ? Double.NaN : 100.0 * w / n;
        }

        ZoneId z = ZoneId.systemDefault();
        YearMonth cur = YearMonth.from(Instant.ofEpochMilli(now).atZone(z).toLocalDate());
        for (int i = 0; i < 12; i++)
            mLabel[i] = cur.minusMonths(11 - i).getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
        for (BetRecord r : b) {
            LocalDate d = Instant.ofEpochMilli(r.time).atZone(z).toLocalDate();
            int idx = 11 - (int) ChronoUnit.MONTHS.between(YearMonth.from(d), cur);
            if (idx >= 0 && idx < 12) { if (r.win) mWins[idx]++; else mLoss[idx]++; }
        }

        int n = Math.min(40, cums.length);
        curve = new double[n];
        System.arraycopy(cums, cums.length - n, curve, 0, n);
    }

    public String streakText() {
        return total == 0 ? "-" : streakLen + " " + (streakWin ? "W" : "L");
    }

    /** Short advice line for the "Current Strategy" card. */
    public String tip() {
        if (total == 0) return "Play a coinflip to start tracking.";
        if (!streakWin && streakLen >= 3) return "Consider taking a break!";
        if (streakWin && streakLen >= 4) return "Hot streak - stay disciplined.";
        if (total >= 10 && winRate < 45) return "Try smaller bets for a while.";
        return "Stay consistent, keep bets sensible.";
    }

    public String strategyTitle() {
        if (total == 0) return "No bets yet";
        return streakLen + (streakWin ? " Win" : " Loss") + (streakLen == 1 ? "" : (streakWin ? "s" : "es")) + " in a Row";
    }
}
