package com.lumen.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Small toasts shown when a module is toggled. */
public final class Notifications {
    private record Note(String text, boolean on, long at) {}
    private static final List<Note> NOTES = new ArrayList<>();
    private static final long LIFE = 2200_000_000L;

    public static void push(String module, boolean on) {
        NOTES.add(new Note(module, on, System.nanoTime()));
        if (NOTES.size() > 5) NOTES.remove(0);
    }

    public static void render(GuiGraphics g, Minecraft mc, int w) {
        long now = System.nanoTime();
        NOTES.removeIf(n -> now - n.at > LIFE);
        Font font = mc.font;
        int i = 0;
        for (Note n : NOTES) {
            float age = (now - n.at) / (float) LIFE;
            float in = Math.min(1f, age * 8f), out = Math.min(1f, (1f - age) * 6f);
            float a = Math.min(in, out);
            if (a < 0.1f) { i++; continue; }
            String s = n.text + "  " + (n.on ? "ON" : "OFF");
            int pw = font.width(s) + 26, x = (w - pw) / 2, y = 30 + i * 18 - (int) ((1f - in) * 8);
            g.fill(x, y, x + pw, y + 15, Draw.rgba(0x0C0C0C, 0.85f * a));
            g.fill(x, y, x + 2, y + 15, Draw.rgba(n.on ? Draw.YELLOW : Draw.GREY, a));
            g.fill(x + 8, y + 5, x + 13, y + 10, Draw.rgba(n.on ? Draw.YELLOW : Draw.GREY, a));
            g.drawString(font, s, x + 19, y + 4, Draw.rgba(Draw.WHITE, a));
            i++;
        }
    }
    private Notifications() {}
}
