package com.iamsilentyt.cfassistant;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.text.Text;

/** Flat dark/purple button used everywhere in the GUI. */
public class FlatButton extends ButtonWidget {
    public boolean selected;
    public int accent = 0xFF7C3AED;

    public FlatButton(int x, int y, int w, int h, Text label, ButtonWidget.PressAction action, boolean selected) {
        super(x, y, w, h, label, action, DEFAULT_NARRATION_SUPPLIER);
        this.selected = selected;
    }

    @Override
    public void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        boolean hov = isHovered();
        int border = selected ? 0xFFA78BFA : hov ? 0xFF7C3AED : 0xFF3B1F7A;
        c.fill(x, y, x + w, y + h, border);
        if (selected) c.fillGradient(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF6D28D9, 0xFF4C1D95);
        else c.fill(x + 1, y + 1, x + w - 1, y + h - 1, hov ? 0xFF2A1A52 : 0xFF150C2B);
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        Text m = getMessage();
        c.drawText(tr, m, x + (w - tr.getWidth(m)) / 2, y + (h - 8) / 2, selected || hov ? 0xFFFFFFFF : 0xFFC4B5FD, true);
    }

    @Override
    public void playDownSound(SoundManager soundManager) {
        Sfx.click();
    }
}
