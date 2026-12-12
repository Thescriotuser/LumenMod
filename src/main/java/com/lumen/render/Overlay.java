package com.lumen.render;

import com.lumen.module.Module;
import com.lumen.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

public final class Overlay {
    private static int frames, fps;
    private static long lastSec = System.nanoTime(), lastFrame = System.nanoTime();

    public static void render(GuiGraphics g, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;

        long now = System.nanoTime();
        float dt = Math.max(0.001f, Math.min(0.1f, (now - lastFrame) / 1e9f));
        lastFrame = now;
        frames++;
        if (now - lastSec >= 1_000_000_000L) { fps = frames; frames = 0; lastSec = now; }
        Stats.pollMouse(mc);

        int w = g.guiWidth(), h = g.guiHeight();
        Font font = mc.font;

        if (Modules.ATMOSPHERE.isEnabled()) atmosphere(g, w, h);
        if (Modules.HEALTH_VIG.isEnabled()) healthVignette(g, mc, w, h);

        Projector.begin(mc, pt, w, h);
        if (Modules.CHUNK_BORDERS.isEnabled()) WorldFx.chunkBorders(g, mc);
        if (Modules.STORAGE_ESP.isEnabled()) WorldFx.storage(g, mc);
        if (Modules.BLOCK_HIGHLIGHT.isEnabled()) WorldFx.blockHighlight(g, mc, font, dt);
        WorldFx.entities(g, mc, font, pt);
        if (Modules.TRAJECTORIES.isEnabled()) WorldFx.trajectories(g, mc, pt);
        if (Modules.WAYPOINTS.isEnabled()) WorldFx.waypoints(g, mc, font);

        Hud.render(g, mc, font, w, h, fps, pt);
        Notifications.render(g, mc, w);
    }

    private static void edges(GuiGraphics g, int w, int h, int n, int rgb, float maxAlpha) {
        for (int i = 0; i < n; i++) {
            int a = (int) (maxAlpha * 255 * Math.pow(1 - i / (double) n, 2));
            if (a <= 0) continue;
            int c = (a << 24) | rgb;
            g.fill(0, i, w, i + 1, c);
            g.fill(0, h - i - 1, w, h - i, c);
            g.fill(i, 0, i + 1, h, c);
            g.fill(w - i - 1, 0, w - i, h, c);
        }
    }

    private static void atmosphere(GuiGraphics g, int w, int h) {
        Module m = Modules.ATMOSPHERE;
        int rgb = m.get("Color").rgb();
        float tint = (float) m.get("Tint").number() / 100f, vig = (float) m.get("Vignette").number() / 100f;
        if (tint > 0.001f) g.fill(0, 0, w, h, Draw.rgba(rgb, tint));
        if (vig > 0.001f) edges(g, w, h, 40, 0x000000, 0.45f * vig);
    }

    private static void healthVignette(GuiGraphics g, Minecraft mc, int w, int h) {
        float hp = mc.player.getHealth();
        if (hp > 8f) return;
        float severity = 1f - hp / 8f;
        float pulse = 0.6f + 0.4f * (float) Math.sin(System.nanoTime() / 2.2e8);
        edges(g, w, h, 50, 0xFF0000, 0.55f * severity * pulse);
    }
    private Overlay() {}
}
