package com.iamsilentyt.cfassistant;

import com.iamsilentyt.cfassistant.core.*;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.regex.Pattern;

/** CoinFlip Assistant - made by IamSilentYT. */
public class CFAssistantClient implements ClientModInitializer {
    public static BetStore store;
    private static final ChatParser parser = new ChatParser();
    private static final Pattern INTERESTING = Pattern.compile("(?i)coin\\s*flip|winner|loser|you\\s+(?:have\\s+)?(?:won|lost)|game summary|amount");
    private static boolean openRequested, keyWasDown;

    @Override
    @SuppressWarnings("deprecation")
    public void onInitializeClient() {
        store = new BetStore();
        store.load();

        // Only system/game messages are parsed - NOT player chat - so other players can't fake a result.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> { if (!overlay) onMessage(message.getString()); });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Sfx.tick();
            boolean down = mc.getWindow() != null && GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_K) == GLFW.GLFW_PRESS;
            if (down && !keyWasDown && mc.currentScreen == null && mc.player != null) openRequested = true;
            keyWasDown = down;
            if (openRequested) {
                openRequested = false;
                Sfx.open();
                mc.setScreen(new CFScreen());
            }
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> renderHud(ctx));
        registerCommands();
    }

    // ---------------------------------------------------------------- tracking
    private static void onMessage(String text) {
        if (store == null || !store.s().autoTrack) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        String me = mc.getSession().getUsername();
        ServerInfo si = mc.getCurrentServerEntry();
        String host = si == null ? "singleplayer" : Fmt.host(si.address);
        Profile prof = Profile.pick(store.profiles, host);
        long now = System.currentTimeMillis();
        for (String line : text.split("\\R")) {
            if (store.s().debug && INTERESTING.matcher(line).find()) debugLog(host + " | " + ChatParser.clean(line));
            ChatParser.Result r = parser.feed(line, me, prof, now);
            if (r != null) record(r, host);
        }
    }

    private static void debugLog(String s) {
        try {
            Files.createDirectories(store.dir);
            Files.writeString(store.dir.resolve("debug.log"), s + System.lineSeparator(),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception ignored) { }
    }

    private static void record(ChatParser.Result r, String host) {
        long now = System.currentTimeMillis();
        List<BetRecord> all = store.data.bets;
        if (!all.isEmpty()) {
            BetRecord l = all.get(all.size() - 1);
            if (l.win == r.win && l.amount == r.amount && l.server.equals(host) && now - l.time < 3000) return; // duplicate line
        }
        all.add(new BetRecord(now, r.win, r.amount, r.opponent, host));
        store.save();

        if (r.win) Sfx.win(); else Sfx.loss();

        List<BetRecord> v = store.view();
        Stats st = new Stats(v, now);
        if (store.s().chatNotify) {
            Text t = Text.literal("[CFA] ").formatted(Formatting.DARK_PURPLE)
                    .append(Text.literal(r.win ? "WIN " : "LOSS ").formatted(r.win ? Formatting.GREEN : Formatting.RED, Formatting.BOLD))
                    .append(Text.literal(Fmt.signedMoney(r.win ? r.amount : -r.amount)).formatted(r.win ? Formatting.GREEN : Formatting.RED))
                    .append(Text.literal("  " + st.wins + "W-" + st.losses + "L  " + Fmt.pct(st.winRate)).formatted(Formatting.GRAY));
            msg(t);
        }
        String seq = PatternEngine.seq(all, 40);
        List<String> hits = PatternEngine.customMatches(all, store.s().patterns);
        for (String h : hits) {
            msg(Text.literal("[CFA] Pattern " + h + " matched").formatted(Formatting.GOLD));
        }
        if (!hits.isEmpty()) Sfx.alert();
        if (!r.win && seq.endsWith("LLL") && store.s().chatNotify)
            msg(Text.literal("[CFA] 3 losses in a row - consider taking a break!").formatted(Formatting.YELLOW));
    }

    private static void msg(Text t) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(t, false);
    }

    // ---------------------------------------------------------------- HUD strip
    private static void renderHud(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (store == null || !store.s().hud || mc.options.hudHidden || mc.currentScreen instanceof CFScreen) return;
        List<BetRecord> v = store.view();
        Stats st = new Stats(v, System.currentTimeMillis());
        String seq = PatternEngine.seq(v, 12);
        String head = "CFA  " + st.wins + "W-" + st.losses + "L  " + Fmt.pct(st.winRate);
        String pat = v.isEmpty() ? "" : PatternEngine.detect(v).get(0)[0];
        int w = Math.max(Math.max(mc.textRenderer.getWidth(head), mc.textRenderer.getWidth(pat)), 12 * 9) + 10;
        int x = 6, y = 6, h = 38;
        c.fill(x, y, x + w, y + h, 0xFF4C2A99);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xC00D0620);
        c.drawText(mc.textRenderer, head, x + 5, y + 4, 0xFFEDE9FE, true);
        for (int i = 0; i < seq.length(); i++) {
            boolean win = seq.charAt(i) == 'W';
            int sx = x + 5 + i * 9;
            c.fill(sx, y + 16, sx + 7, y + 23, win ? 0xFF22C55E : 0xFFEF4444);
        }
        if (!pat.isEmpty()) c.drawText(mc.textRenderer, pat, x + 5, y + 26, 0xFFFACC15, true);
    }

    // ---------------------------------------------------------------- commands
    private static void registerCommands() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
                ClientCommandManager.literal("cfa")
                        .executes(ctx -> { openRequested = true; return 1; })
                        .then(ClientCommandManager.literal("stats").executes(ctx -> {
                            Stats s = new Stats(store.view(), System.currentTimeMillis());
                            ctx.getSource().sendFeedback(Text.literal("[CFA] " + s.wins + "W-" + s.losses + "L | "
                                    + Fmt.pct(s.winRate) + " | streak " + s.streakText() + " | profit " + Fmt.signedMoney(s.profit)
                                    + " | ROI " + Fmt.signedPct(s.roi)).formatted(Formatting.LIGHT_PURPLE));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("debug").executes(ctx -> {
                            store.s().debug = !store.s().debug;
                            store.save();
                            ctx.getSource().sendFeedback(Text.literal("[CFA] Debug log " + (store.s().debug ? "ON" : "OFF")
                                    + " (config/cfassistant/debug.log)").formatted(Formatting.GRAY));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("pattern")
                                .then(ClientCommandManager.literal("list").executes(ctx -> {
                                    ctx.getSource().sendFeedback(Text.literal("[CFA] Alert patterns: "
                                            + (store.s().patterns.isEmpty() ? "none" : String.join(", ", store.s().patterns))).formatted(Formatting.GOLD));
                                    return 1;
                                }))
                                .then(ClientCommandManager.literal("add").then(ClientCommandManager.argument("seq", StringArgumentType.word()).executes(ctx -> {
                                    String p = PatternEngine.sanitize(StringArgumentType.getString(ctx, "seq"));
                                    if (p.length() < 2) {
                                        ctx.getSource().sendFeedback(Text.literal("[CFA] Use W and L, at least 2 letters. Example: /cfa pattern add LLL").formatted(Formatting.RED));
                                    } else {
                                        if (!store.s().patterns.contains(p)) store.s().patterns.add(p);
                                        store.save();
                                        ctx.getSource().sendFeedback(Text.literal("[CFA] Alert pattern added: " + p).formatted(Formatting.GREEN));
                                    }
                                    return 1;
                                })))
                                .then(ClientCommandManager.literal("remove").then(ClientCommandManager.argument("seq", StringArgumentType.word()).executes(ctx -> {
                                    String p = PatternEngine.sanitize(StringArgumentType.getString(ctx, "seq"));
                                    boolean removed = store.s().patterns.remove(p);
                                    store.save();
                                    ctx.getSource().sendFeedback(Text.literal(removed ? "[CFA] Removed " + p : "[CFA] No such pattern: " + p)
                                            .formatted(removed ? Formatting.GREEN : Formatting.RED));
                                    return 1;
                                }))))
        ));
    }
}
