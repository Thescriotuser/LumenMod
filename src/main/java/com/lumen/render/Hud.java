package com.lumen.render;

import com.lumen.module.Module;
import com.lumen.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class Hud {
    private static final Map<String, Float> keyAnim = new HashMap<>();
    private static int targetId = -1;
    private static float targetHp;


    public static void render(GuiGraphics g, Minecraft mc, Font font, int w, int h, int fps, float pt) {
        LocalPlayer p = mc.player;
        int leftY = 4;

        if (Modules.WATERMARK.isEnabled()) {
            String t = "LUMEN", s = "  |  " + fps + " FPS";
            Draw.panel(g, 4, leftY, font.width(t) + font.width(s) + 12, 16);
            g.drawString(font, t, 10, leftY + 4, 0xFF000000 | Draw.YELLOW);
            g.drawString(font, s, 10 + font.width(t), leftY + 4, 0xFFFFFFFF);
            leftY += 20;
        }
        if (Modules.EFFECTS.isEnabled()) {
            for (MobEffectInstance ef : p.getActiveEffects()) {
                String name = ef.getEffect().value().getDisplayName().getString();
                if (ef.getAmplifier() > 0) name += " " + (ef.getAmplifier() + 1);
                int secs = ef.getDuration() / 20;
                String time = ef.getDuration() < 0 ? "**" : String.format("%d:%02d", secs / 60, secs % 60);
                String s = name + "  " + time;
                Draw.panel(g, 4, leftY, font.width(s) + 12, 14);
                g.drawString(font, s, 10, leftY + 3, 0xFFFFFFFF);
                leftY += 16;
            }
        }
        if (Modules.INFO.isEnabled()) {
            int ping = -1;
            var conn = mc.getConnection();
            if (conn != null) { var pi = conn.getPlayerInfo(p.getUUID()); if (pi != null) ping = pi.getLatency(); }
            String s = String.format("%.1f b/s   %s   %s", Stats.speed, ping >= 0 ? ping + " ms" : "-- ms",
                    LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
            Draw.panel(g, 4, leftY, font.width(s) + 12, 16);
            g.drawString(font, s, 10, leftY + 4, 0xFFFFFFFF);
        }
        if (Modules.COORDS.isEnabled()) {
            String s = String.format("XYZ  %d  %d  %d   %s", (int) Math.floor(p.getX()), (int) Math.floor(p.getY()),
                    (int) Math.floor(p.getZ()), p.getDirection().getName());
            Draw.panel(g, 4, h - 40, font.width(s) + 12, 16);
            g.drawString(font, s, 10, h - 36, 0xFFFFFFFF);
        }
        if (Modules.COMPASS.isEnabled()) compass(g, font, w, p.getViewYRot(pt));
        int rightY = 4;
        if (Modules.RADAR.isEnabled()) { radar(g, mc, w, pt); rightY += 94; }
        if (Modules.MODULE_LIST.isEnabled()) moduleList(g, font, w, rightY);
        if (Modules.KEYSTROKES.isEnabled()) keystrokes(g, mc, font, w, h);
        if (Modules.ARMOR.isEnabled()) armor(g, mc, font, w, h);
        if (Modules.TARGET_HUD.isEnabled()) targetHud(g, mc, font, w, h);
        if (Modules.ATTACK_RING.isEnabled()) {
            float s = p.getAttackStrengthScale(0f);
            if (s < 1f) {
                int rgb = Modules.ATTACK_RING.get("Color").rgb();
                Draw.circle(g, w / 2, h / 2, 10, 40, 1f, Draw.rgba(Draw.WHITE, 0.15f));
                Draw.circle(g, w / 2, h / 2, 10, 40, s, Draw.rgba(rgb, 0.95f));
            }
        }
    }

    private static void compass(GuiGraphics g, Font font, int w, float yawDeg) {
        int cx = w / 2, y = 4, half = 100;
        g.fill(cx - half, y, cx + half, y + 18, Draw.rgba(0x0C0C0C, 0.7f));
        g.fill(cx - half, y, cx + half, y + 1, Draw.rgba(Draw.YELLOW, 1f));
        g.enableScissor(cx - half, y, cx + half, y + 18);
        int start = (int) Math.floor((yawDeg - 100) / 15) * 15;
        for (int a = start; a <= yawDeg + 100; a += 15) {
            int x = cx + (int) ((a - yawDeg) / 90f * half);
            int norm = ((a % 360) + 360) % 360;
            String c = norm == 0 ? "S" : norm == 90 ? "W" : norm == 180 ? "N" : norm == 270 ? "E" : null;
            if (c != null) g.drawString(font, c, x - font.width(c) / 2, y + 5, 0xFF000000 | Draw.YELLOW);
            else g.fill(x, y + 7, x + 1, y + (norm % 45 == 0 ? 13 : 11), 0x88FFFFFF);
        }
        g.disableScissor();
        g.fill(cx - 1, y + 14, cx + 2, y + 18, 0xFFFFFFFF);
    }

    private static void radar(GuiGraphics g, Minecraft mc, int w, float pt) {
        int size = 90, x0 = w - size - 4, y0 = 4, cx = x0 + size / 2, cy = y0 + size / 2;
        Draw.panel(g, x0, y0, size, size);
        g.fill(cx, y0 + 1, cx + 1, y0 + size, 0x33FFFFFF);
        g.fill(x0, cy, x0 + size, cy + 1, 0x33FFFFFF);
        g.fill(cx - 1, cy - 1, cx + 2, cy + 2, 0xFFFFFFFF);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt));
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw), fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double range = Modules.RADAR.get("Range").number(), half = size / 2.0 - 3;
        Vec3 me = mc.player.getPosition(pt);
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Player) || e == mc.player) continue;
            Vec3 d = e.getPosition(pt).subtract(me);
            double sx = (d.x * rx + d.z * rz) / range * half, sy = -(d.x * fx + d.z * fz) / range * half;
            double len = Math.hypot(sx, sy);
            if (len > half) { sx *= half / len; sy *= half / len; }
            int px = cx + (int) sx, py = cy + (int) sy;
            g.fill(px - 1, py - 1, px + 2, py + 2, 0xFFFFD400);
        }
    }

    private static void moduleList(GuiGraphics g, Font font, int w, int y) {
        List<Module> on = new ArrayList<>();
        for (Module m : Modules.ALL) if (m.isEnabled()) on.add(m);
        on.sort((a, b) -> font.width(b.name) - font.width(a.name));
        for (Module m : on) {
            int tw = font.width(m.name);
            g.fill(w - tw - 12, y, w - 2, y + 12, Draw.rgba(0x0C0C0C, 0.7f));
            g.fill(w - 3, y, w - 1, y + 12, 0xFFFFD400);
            g.drawString(font, m.name, w - tw - 8, y + 2, 0xFFFFFFFF);
            y += 12;
        }
    }

    private static void keyBox(GuiGraphics g, Font font, String id, String label, int x, int y, int bw, int bh, boolean down) {
        float v = keyAnim.getOrDefault(id, 0f);
        v += ((down ? 1f : 0f) - v) * 0.35f;
        keyAnim.put(id, v);
        g.fill(x, y, x + bw, y + bh, Draw.rgba(Draw.lerp(0x0C0C0C, Draw.YELLOW, v), 0.55f + 0.4f * v));
        Draw.outline(g, x, y, x + bw, y + bh, Draw.rgba(Draw.YELLOW, 0.5f));
        int col = Draw.lerp(Draw.WHITE, Draw.BLACK, v);
        g.drawString(font, label, x + (bw - font.width(label)) / 2, y + (bh - 8) / 2, 0xFF000000 | col);
    }

    private static void keystrokes(GuiGraphics g, Minecraft mc, Font font, int w, int h) {
        var o = mc.options;
        int k = 22, gap = 2, x = w - 4 - (k * 3 + gap * 2), y = h - 4 - (k * 4 + gap * 3);
        keyBox(g, font, "w", "W", x + k + gap, y, k, k, o.keyUp.isDown());
        keyBox(g, font, "a", "A", x, y + k + gap, k, k, o.keyLeft.isDown());
        keyBox(g, font, "s", "S", x + k + gap, y + k + gap, k, k, o.keyDown.isDown());
        keyBox(g, font, "d", "D", x + 2 * (k + gap), y + k + gap, k, k, o.keyRight.isDown());
        boolean cps = Modules.KEYSTROKES.get("CPS").bool();
        int mw = (k * 3 + gap * 2 - gap) / 2, my = y + 2 * (k + gap);
        keyBox(g, font, "l", cps ? "LMB " + Stats.cpsLeft() : "LMB", x, my, mw, k, o.keyAttack.isDown());
        keyBox(g, font, "r", cps ? "RMB " + Stats.cpsRight() : "RMB", x + mw + gap, my, mw, k, o.keyUse.isDown());
        keyBox(g, font, "sp", "SPACE", x, y + 3 * (k + gap), k * 3 + gap * 2, k - 8, o.keyJump.isDown());
    }

    private static void armor(GuiGraphics g, Minecraft mc, Font font, int w, int h) {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int x = w - 22, y = h / 2 - 40;
        for (EquipmentSlot s : slots) {
            ItemStack st = mc.player.getItemBySlot(s);
            if (!st.isEmpty()) {
                g.fill(x - 2, y - 1, x + 18, y + 17, Draw.rgba(0x0C0C0C, 0.6f));
                g.renderItem(st, x, y);
                if (st.isDamageableItem()) {
                    int pct = (st.getMaxDamage() - st.getDamageValue()) * 100 / Math.max(1, st.getMaxDamage());
                    String t = pct + "%";
                    int col = Draw.lerp(0xFF4040, Draw.YELLOW, pct / 100f);
                    g.drawString(font, t, x - font.width(t) - 4, y + 4, 0xFF000000 | col);
                }
            }
            y += 20;
        }
    }

    private static void targetHud(GuiGraphics g, Minecraft mc, Font font, int w, int h) {
        if (!(mc.hitResult instanceof EntityHitResult ehr) || !(ehr.getEntity() instanceof LivingEntity le)) return;
        if (le.getId() != targetId) { targetId = le.getId(); targetHp = le.getHealth(); }
        targetHp += (le.getHealth() - targetHp) * 0.15f;
        int x = w / 2 + 22, y = h / 2 + 26, pw = 110;
        Draw.panel(g, x, y, pw, 30);
        g.drawString(font, le.getName().getString(), x + 6, y + 5, 0xFFFFFFFF);
        float frac = Math.max(0, Math.min(1, targetHp / Math.max(1f, le.getMaxHealth())));
        g.fill(x + 6, y + 18, x + pw - 6, y + 22, 0x66FFFFFF);
        g.fill(x + 6, y + 18, x + 6 + (int) ((pw - 12) * frac), y + 22, 0xFFFFD400);
        String hp = (int) Math.ceil(le.getHealth()) + " HP";
        g.drawString(font, hp, x + pw - 6 - font.width(hp), y + 5, 0xFF000000 | Draw.YELLOW);
    }
    private Hud() {}
}
