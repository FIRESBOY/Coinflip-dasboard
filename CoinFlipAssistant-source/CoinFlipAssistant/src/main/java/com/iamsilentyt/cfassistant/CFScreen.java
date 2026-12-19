package com.iamsilentyt.cfassistant;

import com.iamsilentyt.cfassistant.core.BetRecord;
import com.iamsilentyt.cfassistant.core.Fmt;
import com.iamsilentyt.cfassistant.core.PatternEngine;
import com.iamsilentyt.cfassistant.core.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayList;
import java.util.List;

/** CoinFlip Assistant main window. Everything is drawn with plain fills + text (no textures). */
public class CFScreen extends Screen {
    static int page = 0, histPage = 0;
    static boolean confirmReset = false;
    static final String[] NAV = {"Dashboard", "History", "Stats", "Patterns", "Settings", "About"};

    static final int PANEL = 0xFF160C2C, EDGE = 0xFF3B1F7A, ACC = 0xFFA78BFA, GREEN = 0xFF22C55E, RED = 0xFFEF4444,
            TXT = 0xFFEDE9FE, MUTED = 0xFF9A8FB8, GOLD = 0xFFFACC15, GRID = 0xFF2A1A52;

    int px, py, pw, ph, sw = 106, cx, cw, chartW, portX, portW, row2Y, row3Y, bottom, perPage = 5;
    Stats st;
    List<BetRecord> view;
    long now;

    /** A real (invisible) vanilla button for clicks + our own flat drawing on top. */
    private record Flat(ButtonWidget w, String label, boolean selected) {}
    private final List<Flat> flats = new ArrayList<>();

    private ButtonWidget flat(int x, int y, int w, int h, Text label, ButtonWidget.PressAction action, boolean selected) {
        ButtonWidget bw = ButtonWidget.builder(Text.empty(), action).dimensions(x, y, w, h).build();
        bw.setAlpha(0f);
        flats.add(new Flat(bw, label.getString(), selected));
        return bw;
    }

    private void drawFlats(DrawContext c) {
        for (Flat f : flats) {
            ButtonWidget bw = f.w();
            int x = bw.getX(), y = bw.getY(), w = bw.getWidth(), h = bw.getHeight();
            boolean hov = bw.isHovered();
            c.fill(x, y, x + w, y + h, f.selected() ? 0xFFA78BFA : hov ? 0xFF7C3AED : 0xFF3B1F7A);
            if (f.selected()) c.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF6D28D9, 0xFF4C1D95);
            else c.fill(x + 1, y + 1, x + w - 1, y + h - 1, hov ? 0xFF2A1A52 : 0xFF150C2B);
            String label = f.label();
            c.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + (h - 8) / 2,
                    f.selected() || hov ? 0xFFFFFFFF : 0xFFC4B5FD, true);
        }
    }

    public CFScreen() { super(Text.literal("CoinFlip Assistant")); }

    @Override public boolean shouldPause() { return false; }

    static void refresh() { MinecraftClient.getInstance().setScreen(new CFScreen()); }

    // ------------------------------------------------------------------ layout + widgets
    @Override
    protected void init() {
        flats.clear();
        BetStore store = CFAssistantClient.store;
        pw = Math.min(width - 12, 610);
        ph = Math.min(height - 12, 340);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cx = px + sw + 8;
        cw = pw - sw - 14;
        bottom = py + ph - 4;
        chartW = (int) (cw * 0.63);
        portX = cx + chartW + 6;
        portW = cw - chartW - 6;
        row2Y = py + 38 + 38 + 6 + 100 + 6;
        row3Y = row2Y + 62 + 6;
        view = store.view();
        now = System.currentTimeMillis();
        st = new Stats(view, now);

        for (int i = 0; i < NAV.length; i++) {
            final int idx = i;
            addDrawableChild(flat(px + 8, py + 62 + i * 21, sw - 16, 18, Text.literal(NAV[i]),
                    b -> { page = idx; confirmReset = false; refresh(); }, page == i));
        }

        String f = store.s().filter;
        String scope = "Scope: " + (f == null || f.isEmpty() ? "All servers" : Fmt.shortHost(f));
        addDrawableChild(flat(px + pw - 8 - 140, py + 18, 140, 13, Text.literal(scope),
                b -> { store.cycleFilter(); refresh(); }, false));

        switch (page) {
            case 0 -> {
                if (row3Y + 44 <= bottom) {
                    addDrawableChild(flat(portX + 6, row3Y + 8, portW - 12, 18,
                            Text.literal(confirmReset ? "Click again to confirm" : "Reset Stats"), b -> {
                        if (!confirmReset) confirmReset = true;
                        else { store.data.bets.clear(); store.save(); confirmReset = false; }
                        refresh();
                    }, confirmReset));
                    addDrawableChild(flat(portX + 6, row3Y + 30, portW - 12, 18, Text.literal("Settings"),
                            b -> { page = 4; refresh(); }, false));
                }
            }
            case 1 -> {
                int ay = py + 40, ah = bottom - ay;
                perPage = Math.max(3, (ah - 20 - 26) / 11);
                int pages = Math.max(1, (view.size() + perPage - 1) / perPage);
                histPage = Math.max(0, Math.min(histPage, pages - 1));
                addDrawableChild(flat(cx + 6, ay + ah - 18, 56, 14, Text.literal("< Prev"),
                        b -> { histPage = Math.max(0, histPage - 1); refresh(); }, false));
                addDrawableChild(flat(cx + 66, ay + ah - 18, 56, 14, Text.literal("Next >"),
                        b -> { histPage++; refresh(); }, false));
            }
            case 4 -> {
                BetStore.Settings s = store.s();
                String[] names = {"Auto tracking", "Sounds", "HUD pattern strip", "Chat notifications", "Debug log (find chat formats)"};
                boolean[] vals = {s.autoTrack, s.sounds, s.hud, s.chatNotify, s.debug};
                for (int i = 0; i < names.length; i++) {
                    final int idx = i;
                    addDrawableChild(flat(cx + 10, py + 46 + i * 22, 250, 18,
                            Text.literal(names[i] + ": " + (vals[i] ? "ON" : "OFF")), b -> {
                        switch (idx) {
                            case 0 -> s.autoTrack = !s.autoTrack;
                            case 1 -> s.sounds = !s.sounds;
                            case 2 -> s.hud = !s.hud;
                            case 3 -> s.chatNotify = !s.chatNotify;
                            default -> s.debug = !s.debug;
                        }
                        store.save();
                        refresh();
                    }, vals[i]));
                }
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ draw helpers
    void box(DrawContext c, int x, int y, int w, int h) { box(c, x, y, w, h, PANEL, EDGE); }

    void box(DrawContext c, int x, int y, int w, int h, int fill, int border) {
        c.fill(x, y, x + w, y + h, border);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    void t(DrawContext c, String s, int x, int y, int col) { c.drawText(textRenderer, s, x, y, col, true); }

    void b(DrawContext c, String s, int x, int y, int col) {
        c.drawText(textRenderer, Text.literal(s).formatted(Formatting.BOLD), x, y, col, true);
    }

    void tr(DrawContext c, String s, int right, int y, int col) { t(c, s, right - textRenderer.getWidth(s), y, col); }

    void fit(DrawContext c, String s, int x, int y, int maxW, int col) { t(c, textRenderer.trimToWidth(s, maxW), x, y, col); }

    void line(DrawContext c, int x1, int y1, int x2, int y2, int col) {
        int steps = Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1));
        if (steps == 0) { c.fill(x1, y1, x1 + 1, y1 + 1, col); return; }
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / steps, y = y1 + (y2 - y1) * i / steps;
            c.fill(x, y, x + 1, y + 2, col);
        }
    }

    void donut(DrawContext c, int cx0, int cy0, int rOut, int rIn, double fracGreen, boolean empty) {
        for (int deg = 0; deg < 360; deg++) {
            double a = Math.toRadians(deg - 90);
            int col = empty ? GRID : (deg < fracGreen * 360 ? GREEN : RED);
            for (int r = rIn; r <= rOut; r++) {
                int x = cx0 + (int) Math.round(Math.cos(a) * r), y = cy0 + (int) Math.round(Math.sin(a) * r);
                c.fill(x, y, x + 1, y + 1, col);
            }
        }
    }

    void spark(DrawContext c, int x, int y, int w, int h, double[] v, int col) {
        if (v.length < 2) { t(c, "no data yet", x, y + h / 2 - 4, MUTED); return; }
        double mn = v[0], mx = v[0];
        for (double d : v) { mn = Math.min(mn, d); mx = Math.max(mx, d); }
        if (mx - mn < 1e-9) { mx = mn + 1; }
        int px0 = 0, py0 = 0;
        for (int i = 0; i < v.length; i++) {
            int X = x + (int) ((long) w * i / (v.length - 1));
            int Y = y + h - (int) ((v[i] - mn) / (mx - mn) * h);
            if (i > 0) line(c, px0, py0, X, Y, col);
            px0 = X; py0 = Y;
        }
        c.fill(px0 - 1, py0 - 1, px0 + 3, py0 + 3, 0xFFFFFFFF);
    }

    void card(DrawContext c, int x, int y, int w, int h, String label, String value, int vCol, String sub, int sCol) {
        box(c, x, y, w, h);
        c.fill(x + 1, y + 1, x + 4, y + h - 1, 0xFF7C3AED);
        t(c, label, x + 10, y + 5, MUTED);
        b(c, value, x + 10, y + 16, vCol);
        fit(c, sub, x + 10, y + 28, w - 14, sCol);
    }

    void chip(DrawContext c, int x, int y, boolean win) {
        c.fill(x, y - 1, x + 32, y + 9, win ? 0xFF14532D : 0xFF7F1D1D);
        String s = win ? "Win" : "Loss";
        t(c, s, x + (32 - textRenderer.getWidth(s)) / 2, y, win ? GREEN : RED);
    }

    // ------------------------------------------------------------------ rendering
    /** Overridden so the whole window is drawn BEFORE the button widgets (and without vanilla blur). */
    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0xC0000000);
        box(c, px, py, pw, ph, 0xFF0D0620, 0xFF4C2A99);
        c.fillGradient(px + 1, py + 1, px + sw, py + ph - 1, 0xFF1E0F42, 0xFF0A0516);
        c.fill(px + sw, py + 1, px + sw + 1, py + ph - 1, EDGE);

        sidebar(c);
        header(c);
        switch (page) {
            case 0 -> dashboard(c);
            case 1 -> history(c);
            case 2 -> statsPage(c);
            case 3 -> patterns(c);
            case 4 -> settings(c);
            default -> about(c);
        }
        drawFlats(c);
    }

    void sidebar(DrawContext c) {
        int mid = px + sw / 2;
        c.fillGradient(mid - 15, py + 8, mid + 15, py + 28, 0xFF8B5CF6, 0xFF5B21B6);
        c.fill(mid - 15, py + 8, mid + 15, py + 9, ACC);
        String cf = "CF";
        b(c, cf, mid - textRenderer.getWidth(cf) / 2 - 1, py + 14, 0xFFFFFFFF);
        String a = "CoinFlip", d = "Assistant";
        b(c, a, mid - textRenderer.getWidth(a) / 2 - 1, py + 33, 0xFFFFFFFF);
        b(c, d, mid - textRenderer.getWidth(d) / 2 - 1, py + 44, ACC);

        // watermark
        int wy = py + ph - 34;
        box(c, px + 6, wy, sw - 12, 28, 0xFF120A26, EDGE);
        c.fill(px + 11, wy + 9, px + 27, wy + 20, 0xFFFF0033);
        for (int k = 0; k < 4; k++) c.fill(px + 17 + k, wy + 11 + k, px + 18 + k, wy + 18 - k, 0xFFFFFFFF);
        t(c, "Made by", px + 31, wy + 5, MUTED);
        b(c, "IamSilentYT", px + 31, wy + 15, 0xFFFFFFFF);
    }

    void header(DrawContext c) {
        int x = cx;
        b(c, "CoinFlip ", x, py + 7, 0xFFFFFFFF);
        b(c, "Assistant", x + textRenderer.getWidth("CoinFlip ") + 1, py + 7, ACC);
        t(c, "Track · Analyze · Improve", x, py + 20, MUTED);

        boolean on = CFAssistantClient.store.s().autoTrack;
        String bets = view.size() + " bets";
        int r = px + pw - 8;
        tr(c, bets, r, py + 6, TXT);
        int bx = r - textRenderer.getWidth(bets) - 8;
        c.fill(bx, py + 5, bx + 1, py + 15, EDGE);
        String s = on ? "Online" : "Paused";
        int sx = bx - 6 - textRenderer.getWidth(s);
        t(c, s, sx, py + 6, TXT);
        c.fill(sx - 9, py + 8, sx - 4, py + 13, on ? GREEN : RED);
    }

    // ------------------------------------------------------------------ pages
    void dashboard(DrawContext c) {
        int cardsY = py + 38, cardH = 38, cwid = (cw - 15) / 4;
        String delta = Double.isNaN(st.rateDelta) ? "not enough 30d data" : Fmt.signedPct(st.rateDelta) + " vs last 30d";
        int dCol = Double.isNaN(st.rateDelta) ? MUTED : st.rateDelta >= 0 ? GREEN : RED;
        card(c, cx, cardsY, cwid, cardH, "Win Rate", Fmt.pct(st.winRate), 0xFFFFFFFF, delta, dCol);
        card(c, cx + (cwid + 5), cardsY, cwid, cardH, "Streak", st.streakText(), st.streakWin ? GREEN : RED,
                "Best: W " + st.bestWin + " / L " + st.bestLoss, MUTED);
        card(c, cx + 2 * (cwid + 5), cardsY, cwid, cardH, "Record", st.wins + "W - " + st.losses + "L", 0xFFFFFFFF,
                st.total + " bets", MUTED);
        card(c, cx + 3 * (cwid + 5), cardsY, cwid, cardH, "Profit", Fmt.signedMoney(st.profit),
                st.profit >= 0 ? GREEN : RED, "ROI: " + Fmt.signedPct(st.roi), st.roi >= 0 ? GREEN : RED);

        int midY = cardsY + cardH + 6;
        trendChart(c, cx, midY, chartW, 100);
        portfolio(c, portX, midY, portW, 100);

        if (row2Y + 62 <= bottom) {
            int aW = (int) (chartW * 0.42);
            analysis(c, cx, row2Y, aW, 62);
            winRateLine(c, cx + aW + 6, row2Y, chartW - aW - 6, 62);
            strategy(c, portX, row2Y, portW, 62);
        }
        if (row3Y + 44 <= bottom) recent(c, cx, row3Y, chartW, bottom - row3Y);
    }

    void trendChart(DrawContext c, int x, int y, int w, int h) {
        box(c, x, y, w, h);
        b(c, "Win/Loss Trend", x + 8, y + 5, 0xFFFFFFFF);
        tr(c, "Last 12 months", x + w - 8, y + 5, MUTED);
        int ox = x + 22, oy = y + 20, pw2 = w - 30, ph2 = h - 36, base = oy + ph2;
        int max = 5;
        for (int i = 0; i < 12; i++) max = Math.max(max, st.mWins[i] + st.mLoss[i]);
        max = ((max + 4) / 5) * 5;
        for (int g = 0; g <= 2; g++) {
            int gy = base - ph2 * g / 2;
            c.fill(ox, gy, ox + pw2, gy + 1, GRID);
            String lbl = String.valueOf(max * g / 2);
            t(c, lbl, ox - 3 - textRenderer.getWidth(lbl), gy - 4, MUTED);
        }
        int slot = pw2 / 12, bw = Math.max(3, slot - 6);
        for (int i = 0; i < 12; i++) {
            int bx = ox + i * slot + 3;
            int wh = ph2 * st.mWins[i] / max, lh = ph2 * st.mLoss[i] / max;
            if (st.mWins[i] > 0) wh = Math.max(1, wh);
            if (st.mLoss[i] > 0) lh = Math.max(1, lh);
            c.fill(bx, base - wh, bx + bw, base, GREEN);
            c.fill(bx, base - wh - lh, bx + bw, base - wh, RED);
            String m = st.mLabel[i];
            t(c, m, bx + bw / 2 - textRenderer.getWidth(m) / 2, base + 3, MUTED);
        }
        int lx = x + w - 120;
        c.fill(lx, y + 16, lx + 4, y + 20, GREEN);
        t(c, "Wins", lx + 7, y + 14, MUTED);
        c.fill(lx + 44, y + 16, lx + 48, y + 20, RED);
        t(c, "Losses", lx + 51, y + 14, MUTED);
    }

    void portfolio(DrawContext c, int x, int y, int w, int h) {
        box(c, x, y, w, h);
        b(c, "Portfolio", x + 8, y + 5, 0xFFFFFFFF);
        t(c, "Net Profit", x + 8, y + 17, MUTED);
        tr(c, "ROI", x + w - 8, y + 17, MUTED);
        b(c, Fmt.signedMoney(st.profit), x + 8, y + 27, st.profit >= 0 ? GREEN : RED);
        tr(c, Fmt.signedPct(st.roi), x + w - 8, y + 27, st.roi >= 0 ? GREEN : RED);
        spark(c, x + 8, y + 42, w - 18, 26, st.curve, st.profit >= 0 ? 0xFF38BDF8 : RED);
        t(c, "Wagered", x + 8, y + 76, MUTED);
        t(c, "$" + Fmt.money(st.wagered), x + 8, y + 87, TXT);
        t(c, "Avg Bet", x + w / 2 + 2, y + 76, MUTED);
        t(c, "$" + Fmt.money(st.avg), x + w / 2 + 2, y + 87, TXT);
    }

    void analysis(DrawContext c, int x, int y, int w, int h) {
        box(c, x, y, w, h);
        b(c, "Win/Loss Analysis", x + 8, y + 4, 0xFFFFFFFF);
        int ccx = x + 32, ccy = y + 37;
        donut(c, ccx, ccy, 20, 14, st.total == 0 ? 0 : (double) st.wins / st.total, st.total == 0);
        String p = Math.round(st.winRate) + "%";
        t(c, p, ccx - textRenderer.getWidth(p) / 2, ccy - 4, 0xFFFFFFFF);
        int lx = x + 62;
        c.fill(lx, y + 26, lx + 5, y + 31, GREEN);
        fit(c, "Won   " + st.wins + " (" + Math.round(st.winRate) + "%)", lx + 9, y + 24, w - 72, TXT);
        c.fill(lx, y + 42, lx + 5, y + 47, RED);
        fit(c, "Lost  " + st.losses + " (" + (st.total == 0 ? 0 : 100 - Math.round(st.winRate)) + "%)", lx + 9, y + 40, w - 72, TXT);
    }

    void winRateLine(DrawContext c, int x, int y, int w, int h) {
        box(c, x, y, w, h);
        b(c, "Win Rate (Last 30 Days)", x + 8, y + 4, 0xFFFFFFFF);
        int ox = x + 26, oy = y + 20, pw2 = w - 80, ph2 = h - 28;
        String[] ticks = {"100%", "50%", "0%"};
        for (int g = 0; g < 3; g++) {
            int gy = oy + ph2 * g / 2;
            c.fill(ox, gy, ox + pw2, gy + 1, GRID);
            t(c, ticks[g], ox - 3 - textRenderer.getWidth(ticks[g]), gy - 4, MUTED);
        }
        int lastX = -1, lastY = -1;
        for (int i = 0; i < 10; i++) {
            if (Double.isNaN(st.daily[i])) { continue; }
            int X = ox + pw2 * i / 9, Y = oy + ph2 - (int) (ph2 * st.daily[i] / 100.0);
            if (lastX >= 0) line(c, lastX, lastY, X, Y, ACC);
            c.fill(X - 1, Y - 1, X + 2, Y + 2, 0xFFFFFFFF);
            lastX = X; lastY = Y;
        }
        String r = Double.isNaN(st.rate30) ? "--" : Math.round(st.rate30) + "%";
        b(c, r, x + w - 8 - textRenderer.getWidth(r), y + h / 2 - 4, 0xFFFFFFFF);
    }

    void strategy(DrawContext c, int x, int y, int w, int h) {
        box(c, x, y, w, h);
        b(c, "Current Strategy", x + 8, y + 5, 0xFFFFFFFF);
        fit(c, st.strategyTitle(), x + 8, y + 22, w - 14, TXT);
        c.fill(x + 8, y + 38, x + 12, y + 42, GOLD);
        fit(c, st.tip(), x + 16, y + 36, w - 24, 0xFFC4B5FD);
    }

    void recent(DrawContext c, int x, int y, int w, int h) {
        box(c, x, y, w, h);
        b(c, "Recent Bets", x + 8, y + 4, 0xFFFFFFFF);
        int hy = y + 16;
        t(c, "#", x + 8, hy, MUTED);
        t(c, "Result", x + 34, hy, MUTED);
        t(c, "Coins", x + 84, hy, MUTED);
        t(c, "Time", x + 150, hy, MUTED);
        t(c, "Server", x + 210, hy, MUTED);
        int rows = Math.min(4, Math.max(0, (h - 26) / 11));
        for (int i = 0; i < rows && i < view.size(); i++) {
            int idx = view.size() - 1 - i;
            BetRecord r = view.get(idx);
            int ry = y + 27 + i * 11;
            t(c, String.valueOf(idx + 1), x + 8, ry, TXT);
            chip(c, x + 30, ry, r.win);
            t(c, Fmt.signedPlain(r.profit()), x + 84, ry, r.win ? GREEN : RED);
            t(c, Fmt.ago(now - r.time), x + 150, ry, MUTED);
            fit(c, Fmt.shortHost(r.server), x + 210, ry, w - 218, MUTED);
        }
        if (view.isEmpty()) t(c, "No bets yet - flip a coin on a supported server.", x + 8, y + 30, MUTED);
    }

    void history(DrawContext c) {
        int ax = cx, ay = py + 40, aw = cw, ah = bottom - ay;
        box(c, ax, ay, aw, ah);
        t(c, "#", ax + 8, ay + 6, MUTED);
        t(c, "Result", ax + 36, ay + 6, MUTED);
        t(c, "Coins", ax + 86, ay + 6, MUTED);
        t(c, "Opponent", ax + 160, ay + 6, MUTED);
        t(c, "Server", ax + 280, ay + 6, MUTED);
        tr(c, "Time", ax + aw - 8, ay + 6, MUTED);
        c.fill(ax + 4, ay + 16, ax + aw - 4, ay + 17, GRID);
        int total = view.size();
        for (int i = 0; i < perPage; i++) {
            int idx = total - 1 - (histPage * perPage + i);
            if (idx < 0) break;
            BetRecord r = view.get(idx);
            int ry = ay + 22 + i * 11;
            t(c, String.valueOf(idx + 1), ax + 8, ry, TXT);
            chip(c, ax + 32, ry, r.win);
            t(c, Fmt.signedPlain(r.profit()), ax + 86, ry, r.win ? GREEN : RED);
            fit(c, r.opponent, ax + 160, ry, 110, TXT);
            fit(c, Fmt.shortHost(r.server), ax + 280, ry, aw - 350, MUTED);
            tr(c, Fmt.ago(now - r.time), ax + aw - 8, ry, MUTED);
        }
        int pages = Math.max(1, (total + perPage - 1) / perPage);
        t(c, "Page " + (histPage + 1) + "/" + pages, ax + 130, ay + ah - 15, MUTED);
        if (total == 0) t(c, "No bets recorded yet.", ax + 8, ay + 24, MUTED);
    }

    void kv(DrawContext c, int x, int y, int w, String k, String v, int col) {
        t(c, k, x, y, MUTED);
        tr(c, v, x + w, y, col);
    }

    void statsPage(DrawContext c) {
        int ax = cx, ay = py + 40, aw = cw, ah = bottom - ay;
        box(c, ax, ay, aw, ah);
        b(c, "Detailed Stats", ax + 8, ay + 5, 0xFFFFFFFF);
        int colW = aw / 2 - 16;
        int x1 = ax + 8, x2 = ax + aw / 2 + 8, y0 = ay + 22, rh = 14;
        kv(c, x1, y0, colW, "Total bets", String.valueOf(st.total), TXT);
        kv(c, x1, y0 + rh, colW, "Wins / Losses", st.wins + " / " + st.losses, TXT);
        kv(c, x1, y0 + 2 * rh, colW, "Win rate", Fmt.pct(st.winRate), TXT);
        kv(c, x1, y0 + 3 * rh, colW, "Current streak", st.streakText(), st.streakWin ? GREEN : RED);
        kv(c, x1, y0 + 4 * rh, colW, "Best win streak", String.valueOf(st.bestWin), GREEN);
        kv(c, x1, y0 + 5 * rh, colW, "Worst loss streak", String.valueOf(st.bestLoss), RED);
        kv(c, x1, y0 + 6 * rh, colW, "ROI", Fmt.signedPct(st.roi), st.roi >= 0 ? GREEN : RED);
        kv(c, x2, y0, colW, "Net profit", Fmt.signedMoney(st.profit), st.profit >= 0 ? GREEN : RED);
        kv(c, x2, y0 + rh, colW, "Total wagered", "$" + Fmt.money(st.wagered), TXT);
        kv(c, x2, y0 + 2 * rh, colW, "Average bet", "$" + Fmt.money(st.avg), TXT);
        kv(c, x2, y0 + 3 * rh, colW, "Biggest win", "$" + Fmt.money(st.biggestWin), GREEN);
        kv(c, x2, y0 + 4 * rh, colW, "Biggest loss", "$" + Fmt.money(st.biggestLoss), RED);
        kv(c, x2, y0 + 5 * rh, colW, "Average win", "$" + Fmt.money(st.avgWin), TXT);
        kv(c, x2, y0 + 6 * rh, colW, "Average loss", "$" + Fmt.money(st.avgLoss), TXT);

        int sy = y0 + 7 * rh + 8;
        if (sy + 24 < ay + ah) {
            c.fill(ax + 6, sy - 4, ax + aw - 6, sy - 3, GRID);
            b(c, "Per server", ax + 8, sy, 0xFFFFFFFF);
            sy += 13;
            for (String srv : CFAssistantClient.store.servers()) {
                if (sy + 10 > ay + ah) break;
                int w = 0, l = 0;
                double pr = 0;
                for (BetRecord r : CFAssistantClient.store.data.bets) if (srv.equals(r.server)) { if (r.win) w++; else l++; pr += r.profit(); }
                t(c, Fmt.shortHost(srv), ax + 8, sy, TXT);
                tr(c, w + "W-" + l + "L  " + Fmt.pct(100.0 * w / Math.max(1, w + l)) + "  " + Fmt.signedMoney(pr), ax + aw - 8, sy, pr >= 0 ? GREEN : RED);
                sy += 11;
            }
        }
    }

    void patterns(DrawContext c) {
        int ax = cx, ay = py + 40, aw = cw;
        box(c, ax, ay, aw, 56);
        b(c, "Live pattern", ax + 8, ay + 5, 0xFFFFFFFF);
        int maxSq = Math.max(4, (aw - 16) / 17);
        String seq = PatternEngine.seq(view, maxSq);
        for (int i = 0; i < seq.length(); i++) {
            boolean w = seq.charAt(i) == 'W';
            int sx = ax + 8 + i * 17, sy = ay + 20;
            c.fill(sx, sy, sx + 15, sy + 15, w ? 0xFF14532D : 0xFF7F1D1D);
            c.fill(sx, sy + 14, sx + 15, sy + 15, w ? GREEN : RED);
            t(c, w ? "W" : "L", sx + 5, sy + 4, w ? GREEN : RED);
        }
        if (seq.isEmpty()) t(c, "Waiting for your first coinflip...", ax + 8, ay + 24, MUTED);
        t(c, "Newest on the right", ax + 8, ay + 42, MUTED);

        int by = ay + 62, bh = bottom - by, half = aw / 2 - 3;
        box(c, ax, by, half, bh);
        b(c, "Pattern detector", ax + 8, by + 5, 0xFFFFFFFF);
        int dy = by + 19;
        for (String[] d : PatternEngine.detect(view)) {
            if (dy + 20 > by + bh) break;
            fit(c, d[0], ax + 8, dy, half - 14, GOLD);
            fit(c, d[1], ax + 8, dy + 10, half - 14, MUTED);
            dy += 24;
        }

        int rx = ax + half + 6;
        box(c, rx, by, half, bh);
        b(c, "Odds so far", rx + 8, by + 5, 0xFFFFFFFF);
        int[] cd = PatternEngine.conditional(view);
        t(c, "After a win:  " + (cd[1] == 0 ? "--" : Fmt.pct(100.0 * cd[0] / cd[1])) + " wins (" + cd[1] + ")", rx + 8, by + 19, TXT);
        t(c, "After a loss: " + (cd[3] == 0 ? "--" : Fmt.pct(100.0 * cd[2] / cd[3])) + " wins (" + cd[3] + ")", rx + 8, by + 30, TXT);
        int yy = by + 46;
        if (yy + 40 < by + bh) {
            b(c, "Alert patterns", rx + 8, yy, 0xFFFFFFFF);
            List<String> hits = PatternEngine.customMatches(view, CFAssistantClient.store.s().patterns);
            int ly = yy + 12;
            for (String p : CFAssistantClient.store.s().patterns) {
                if (ly + 10 > by + bh - 22) break;
                String q = PatternEngine.sanitize(p);
                t(c, q, rx + 8, ly, hits.contains(q) ? GOLD : TXT);
                if (hits.contains(q)) tr(c, "ACTIVE", rx + half - 8, ly, GOLD);
                ly += 10;
            }
            fit(c, "/cfa pattern add LLL", rx + 8, by + bh - 20, half - 14, MUTED);
            fit(c, "Each flip is independent 50/50.", rx + 8, by + bh - 10, half - 14, MUTED);
        }
    }

    void settings(DrawContext c) {
        int ax = cx, ay = py + 40, aw = cw, ah = bottom - ay;
        box(c, ax, ay, aw, ah);
        b(c, "Settings", ax + 8, ay + 3, 0xFFFFFFFF);
        int ty = py + 46 + 5 * 22 + 4;
        fit(c, "Server rules: config/cfassistant/servers.json", ax + 10, ty, aw - 20, MUTED);
        fit(c, "Chat commands: /cfa, /cfa stats, /cfa pattern add|remove|list, /cfa debug", ax + 10, ty + 11, aw - 20, MUTED);
        fit(c, "Bet history: config/cfassistant/data.json", ax + 10, ty + 22, aw - 20, MUTED);
    }

    void about(DrawContext c) {
        int ax = cx, ay = py + 40, aw = cw, ah = bottom - ay;
        box(c, ax, ay, aw, ah);
        b(c, "CoinFlip Assistant", ax + 10, ay + 8, ACC);
        t(c, "Made by IamSilentYT", ax + 10, ay + 22, 0xFFFFFFFF);
        String[] l = {
                "Auto-tracks your coinflip wins and losses from server chat.",
                "Works on BananaSMP, BlockFun, AppleMC and FireMC (edit servers.json to tweak).",
                "Tracks profit, ROI, streaks, monthly trend and a live W/L pattern.",
                "Press K to open this window, or use /cfa.",
                "",
                "Patterns are descriptive only - each coinflip is an independent 50/50.",
                "Gamble responsibly."
        };
        for (int i = 0; i < l.length; i++) fit(c, l[i], ax + 10, ay + 42 + i * 12, aw - 20, i >= 5 ? MUTED : TXT);
    }
}
