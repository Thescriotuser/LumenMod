package com.lumen.gui;

import com.lumen.config.Config;
import com.lumen.module.Module;
import com.lumen.module.Modules;
import com.lumen.module.Setting;
import com.lumen.render.Draw;
import com.lumen.render.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ClickGui extends Screen {
    private static final int W = 540, H = 350, SIDE = 116, ROW = 28, GAP = 4, SROW = 20;
    private static final float OPEN_NS = 220e6f, CLOSE_NS = 150e6f;

    private final long openAt = System.nanoTime();
    private long closeAt = -1;
    private Module.Category tab = Module.Category.RENDER;
    private final Map<Object, Float> anim = new HashMap<>();
    private final Set<Module> expanded = new HashSet<>();
    private boolean prevDown = true, prevRight = true;
    private Setting dragging;
    private float scroll, scrollTarget, tabAnim = 1f;

    public ClickGui() { super(Component.literal("Lumen")); }

    @Override public boolean isPauseScreen() { return false; }
    public void beginClose() { if (closeAt < 0) closeAt = System.nanoTime(); }

    @Override public void tick() {
        if (closeAt >= 0 && System.nanoTime() - closeAt > CLOSE_NS) Minecraft.getInstance().setScreen(null);
    }

    // intentionally no @Override: if the signature differs in a future version it simply isn't called
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scrollTarget -= (float) sy * 30f;
        return true;
    }

    private float progress() {
        long now = System.nanoTime();
        float t = Math.min(1f, (now - openAt) / OPEN_NS);
        float a = 1f - (float) Math.pow(1f - t, 3);
        if (closeAt >= 0) {
            float c = Math.min(1f, (now - closeAt) / CLOSE_NS);
            a *= 1f - c * c;
        }
        return a;
    }

    private float approach(Object key, float target, float speed) {
        float v = anim.getOrDefault(key, 0f);
        v += (target - v) * speed;
        anim.put(key, v);
        return v;
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        Font font = Minecraft.getInstance().font;
        float a = progress();

        long win = GLFW.glfwGetCurrentContext();
        boolean down = win != 0 && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = win != 0 && GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean click = down && !prevDown && closeAt < 0, rclick = right && !prevRight && closeAt < 0;
        prevDown = down; prevRight = right;
        if (!down && dragging != null) { dragging = null; Config.save(); }
        if (a <= 0.01f) return;
        boolean text = a > 0.1f;

        int x0 = (width - W) / 2, y0 = (height - H) / 2 + (int) ((1f - a) * 16);

        g.fill(0, 0, width, height, Draw.rgba(Draw.BLACK, 0.40f * a));
        g.fill(x0 - 1, y0 - 1, x0 + W + 1, y0 + H + 1, Draw.rgba(Draw.YELLOW, 0.35f * a));
        g.fill(x0, y0, x0 + W, y0 + H, Draw.rgba(0x0C0C0C, 0.94f * a));
        g.fill(x0, y0, x0 + W, y0 + 2, Draw.rgba(Draw.YELLOW, a));
        g.fill(x0, y0 + 2, x0 + SIDE, y0 + H, Draw.rgba(0x141414, 0.9f * a));

        int active = 0;
        for (Module m : Modules.ALL) if (m.isEnabled()) active++;
        if (text) {
            g.drawString(font, "LUMEN", x0 + 14, y0 + 14, 0xFF000000 | Draw.YELLOW);
            g.drawString(font, active + " active", x0 + 14, y0 + 26, 0xFF000000 | Draw.GREY);
        }

        // --- tabs ---
        int i = 0;
        for (Module.Category c : Module.Category.values()) {
            int tx = x0 + 8, ty = y0 + 52 + i * 26, tw = SIDE - 16, th = 22;
            boolean hover = inside(mx, my, tx, ty, tw, th) && closeAt < 0;
            float hv = approach(c, hover ? 1f : 0f, 0.25f);
            boolean sel = c == tab;
            g.fill(tx, ty, tx + tw, ty + th, sel ? Draw.rgba(Draw.YELLOW, 0.16f * a) : Draw.rgba(Draw.WHITE, 0.08f * hv * a));
            int bar = sel ? 3 : (int) (hv * 3);
            if (bar > 0) g.fill(tx, ty, tx + bar, ty + th, Draw.rgba(Draw.YELLOW, a));
            if (text) {
                int col = sel ? Draw.YELLOW : Draw.lerp(Draw.GREY, Draw.WHITE, hv);
                g.drawString(font, c.label, tx + 10 + (int) (hv * 2), ty + 7, 0xFF000000 | col);
            }
            if (hover && click && c != tab) { tab = c; tabAnim = 0f; scroll = scrollTarget = 0f; }
            i++;
        }

        // --- content ---
        tabAnim += (1f - tabAnim) * 0.18f;
        float ca = a * tabAnim;
        int cx = x0 + SIDE + 12, cw = W - SIDE - 30, top = y0 + 36, bottom = y0 + H - 24, viewH = bottom - top;
        if (text) g.drawString(font, tab.label.toUpperCase(), cx, y0 + 16, 0xFFFFFFFF);

        // total height (for scrolling)
        float total = 0;
        for (Module m : Modules.ALL) {
            if (m.category != tab) continue;
            float ex = anim.getOrDefault(m.name + "#ex", 0f);
            total += ROW + m.settings.size() * SROW * ex + GAP;
        }
        scrollTarget = Math.max(0, Math.min(scrollTarget, Math.max(0, total - viewH)));
        scroll += (scrollTarget - scroll) * 0.25f;

        g.enableScissor(cx - 2, top, cx + cw + 12, bottom);
        float yy = top - scroll + (1f - tabAnim) * 10f;
        for (Module m : Modules.ALL) {
            if (m.category != tab) continue;
            int ry = (int) yy;
            boolean inView = my >= top && my < bottom;
            boolean hover = inView && inside(mx, my, cx, ry, cw, ROW) && closeAt < 0;
            float hv = approach(m, hover ? 1f : 0f, 0.25f);
            float on = approach(m.name + "#on", m.isEnabled() ? 1f : 0f, 0.3f);
            boolean isOpen = expanded.contains(m);
            float ex = approach(m.name + "#ex", isOpen ? 1f : 0f, 0.2f);

            g.fill(cx, ry, cx + cw, ry + ROW, Draw.rgba(Draw.lerp(0x181818, 0x2A2508, hv), 0.85f * ca));
            int bar = (int) (hv * 3) + (m.isEnabled() ? 2 : 0);
            if (bar > 0) g.fill(cx, ry, cx + bar, ry + ROW, Draw.rgba(Draw.YELLOW, ca));
            if (text && ca > 0.1f) {
                g.drawString(font, m.name, cx + 12, ry + 5, Draw.rgba(Draw.lerp(Draw.WHITE, Draw.YELLOW, hv), ca) | 0x01000000);
                g.drawString(font, m.description, cx + 12, ry + 16, Draw.rgba(Draw.GREY, ca) | 0x01000000);
                if (!m.settings.isEmpty()) g.drawString(font, isOpen ? "v" : ">", cx + cw - 52, ry + 10, Draw.rgba(Draw.YELLOW, ca * (0.5f + 0.5f * hv)) | 0x01000000);
            }
            int sx = cx + cw - 38, sy = ry + 8;
            g.fill(sx, sy, sx + 26, sy + 12, Draw.rgba(Draw.lerp(0x2B2B2B, Draw.YELLOW, on), ca));
            int kx = sx + 2 + (int) (on * 14);
            g.fill(kx, sy + 2, kx + 8, sy + 10, Draw.rgba(on > 0.5f ? Draw.BLACK : Draw.WHITE, ca));

            if (hover && click) { m.toggle(); Notifications.push(m.name, m.isEnabled()); Config.save(); }
            if (hover && rclick && !m.settings.isEmpty()) { if (isOpen) expanded.remove(m); else expanded.add(m); }

            // --- settings ---
            if (ex > 0.01f) {
                int sh = (int) (m.settings.size() * SROW * ex);
                int ay = ry + ROW;
                g.fill(cx, ay, cx + cw, ay + sh, Draw.rgba(0x101010, 0.9f * ca));
                g.fill(cx, ay, cx + 1, ay + sh, Draw.rgba(Draw.YELLOW, 0.5f * ca));
                g.enableScissor(cx, ay, cx + cw, ay + sh);
                int k = 0;
                for (Setting s : m.settings) {
                    int sry = ay + k * SROW;
                    boolean interact = ex > 0.9f && my >= top && my < bottom && closeAt < 0;
                    if (text) g.drawString(font, s.name, cx + 14, sry + 6, Draw.rgba(Draw.WHITE, ca * ex) | 0x01000000);
                    if (s.type == Setting.Type.BOOL) {
                        float sv = approach(s, s.bool() ? 1f : 0f, 0.3f);
                        int bx = cx + cw - 36, by = sry + 5;
                        g.fill(bx, by, bx + 22, by + 10, Draw.rgba(Draw.lerp(0x2B2B2B, Draw.YELLOW, sv), ca * ex));
                        int bk = bx + 2 + (int) (sv * 12);
                        g.fill(bk, by + 2, bk + 6, by + 8, Draw.rgba(sv > 0.5f ? Draw.BLACK : Draw.WHITE, ca * ex));
                        if (interact && click && inside(mx, my, cx + 10, sry, cw - 10, SROW)) { s.b = !s.b; Config.save(); }
                    } else if (s.type == Setting.Type.NUM) {
                        int tx = cx + cw - 140, tw = 100, ty = sry + 9;
                        double t = (s.v - s.min) / (s.max - s.min);
                        g.fill(tx, ty, tx + tw, ty + 3, Draw.rgba(Draw.WHITE, 0.2f * ca * ex));
                        g.fill(tx, ty, tx + (int) (tw * t), ty + 3, Draw.rgba(Draw.YELLOW, ca * ex));
                        boolean over = inside(mx, my, tx - 4, sry + 2, tw + 8, SROW - 4);
                        float hv2 = approach(s.name + "#h" + m.name, (over || dragging == s) ? 1f : 0f, 0.3f);
                        int hx = tx + (int) (tw * t);
                        g.fill(hx - 2, ty - 3 - (int) hv2, hx + 3, ty + 6 + (int) hv2, Draw.rgba(Draw.WHITE, ca * ex));
                        if (interact && click && over) dragging = s;
                        if (dragging == s && down) {
                            double nt = Math.max(0, Math.min(1, (mx - tx) / (double) tw));
                            double val = s.min + nt * (s.max - s.min);
                            s.v = (s.max - s.min) >= 10 ? Math.round(val) : Math.round(val * 10) / 10.0;
                        }
                        String vs = (s.max - s.min) >= 10 ? String.valueOf((int) s.v) : String.format("%.1f", s.v);
                        if (text) g.drawString(font, vs, tx + tw + 8, sry + 6, Draw.rgba(Draw.YELLOW, ca * ex) | 0x01000000);
                    } else {
                        int bx = cx + cw - 124, bw = 108;
                        boolean over = inside(mx, my, bx, sry + 2, bw, SROW - 4);
                        float hv2 = approach(s.name + "#m" + m.name, over ? 1f : 0f, 0.3f);
                        g.fill(bx, sry + 2, bx + bw, sry + SROW - 2, Draw.rgba(Draw.lerp(0x1C1C1C, 0x3A3210, hv2), ca * ex));
                        if (text) {
                            int col = s.name.equals("Color") ? s.rgb() : Draw.YELLOW;
                            String ms = "< " + s.modeName() + " >";
                            g.drawString(font, ms, bx + (bw - font.width(ms)) / 2, sry + 6, Draw.rgba(col, ca * ex) | 0x01000000);
                        }
                        if (interact && over && click) { s.cycle(1); Config.save(); }
                        if (interact && over && rclick) { s.cycle(-1); Config.save(); }
                    }
                    k++;
                }
                g.disableScissor();
            }
            yy += ROW + m.settings.size() * SROW * ex + GAP;
        }
        g.disableScissor();

        // scrollbar
        if (total > viewH) {
            int bh = Math.max(20, (int) (viewH * viewH / total));
            int by = top + (int) ((viewH - bh) * (scroll / Math.max(1f, total - viewH)));
            g.fill(cx + cw + 6, top, cx + cw + 8, bottom, Draw.rgba(Draw.WHITE, 0.08f * a));
            g.fill(cx + cw + 6, by, cx + cw + 8, by + bh, Draw.rgba(Draw.YELLOW, 0.8f * a));
        }

        if (text) g.drawString(font, "Click: toggle   Right-click: settings   Scroll: more   RShift: close",
                x0 + SIDE + 14, y0 + H - 14, Draw.rgba(Draw.GREY, a) | 0x01000000);

        glow(g, mx, my, a);
    }

    /** Low-opacity radial glow: stacked translucent discs. */
    private void glow(GuiGraphics g, int mx, int my, float a) {
        int alpha = Math.max(1, (int) (6 * a));
        int color = (alpha << 24) | Draw.YELLOW;
        for (int layer = 0; layer < 14; layer++) {
            int r = 10 + layer * 4;
            for (int dy = -r; dy < r; dy += 2) {
                int hw = (int) Math.sqrt((double) r * r - (double) dy * dy);
                g.fill(mx - hw, my + dy, mx + hw, my + dy + 2, color);
            }
        }
    }
}
