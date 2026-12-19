package com.iamsilentyt.cfassistant;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** All UI / result sounds. Uses vanilla sound events so no extra assets are needed. */
public final class Sfx {
    private Sfx() {}

    private record Later(long at, Runnable r) {}

    private static final List<Later> queue = new ArrayList<>();
    private static long tick = 0;

    private static boolean on() { return CFAssistantClient.store != null && CFAssistantClient.store.s().sounds; }

    private static void later(int ticks, Runnable r) { queue.add(new Later(tick + ticks, r)); }

    /** Called every client tick. */
    public static void tick() {
        tick++;
        Iterator<Later> it = queue.iterator();
        List<Runnable> due = new ArrayList<>();
        while (it.hasNext()) {
            Later l = it.next();
            if (l.at() <= tick) { due.add(l.r()); it.remove(); }
        }
        for (Runnable r : due) r.run();
    }

    public static void click() {
        if (!on()) return;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 1.15f));
    }

    public static void open() {
        if (!on()) return;
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK, 0.8f));
    }

    private static void chime(float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_CHIME, pitch));
    }

    private static void bass(float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_BASS, pitch));
    }

    private static void pling(float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_PLING, pitch));
    }

    /** Rising 3-note arpeggio. */
    public static void win() {
        if (!on()) return;
        chime(1.0f);
        later(3, () -> chime(1.26f));
        later(6, () -> chime(1.5f));
    }

    /** Falling 2-note. */
    public static void loss() {
        if (!on()) return;
        bass(0.75f);
        later(4, () -> bass(0.56f));
    }

    /** Custom pattern alert. */
    public static void alert() {
        if (!on()) return;
        pling(1.3f);
        later(3, () -> pling(1.3f));
    }
}
