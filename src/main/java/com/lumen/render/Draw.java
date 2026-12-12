package com.lumen.render;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

public final class Draw {
    public static final int YELLOW = 0xFFD400, WHITE = 0xFFFFFF, BLACK = 0x000000, GREY = 0x9A9A9A;

    public static int rgba(int rgb, float a) {
        int al = Math.max(0, Math.min(255, (int) (a * 255)));
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    public static int lerp(int c1, int c2, float t) {
        t = Math.max(0, Math.min(1, t));
        int r = (int) (((c1 >> 16) & 255) * (1 - t) + ((c2 >> 16) & 255) * t);
        int g = (int) (((c1 >> 8) & 255) * (1 - t) + ((c2 >> 8) & 255) * t);
        int b = (int) ((c1 & 255) * (1 - t) + (c2 & 255) * t);
        return (r << 16) | (g << 8) | b;
    }

    public static void outline(GuiGraphics g, int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y1 + 1, argb);
        g.fill(x1, y2 - 1, x2, y2, argb);
        g.fill(x1, y1, x1 + 1, y2, argb);
        g.fill(x2 - 1, y1, x2, y2, argb);
    }

    /** 2px line, clipped to the screen (Liang-Barsky). */
    public static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int argb) {
        int W = g.guiWidth(), H = g.guiHeight();
        float dx = x2 - x1, dy = y2 - y1, t0 = 0, t1 = 1;
        float[] p = {-dx, dx, -dy, dy};
        float[] q = {x1, W - x1, y1, H - y1};
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0) { if (q[i] < 0) return; }
            else {
                float t = q[i] / p[i];
                if (p[i] < 0) { if (t > t1) return; if (t > t0) t0 = t; }
                else { if (t < t0) return; if (t < t1) t1 = t; }
            }
        }
        float ax = x1 + t0 * dx, ay = y1 + t0 * dy, bx = x1 + t1 * dx, by = y1 + t1 * dy;
        float len = (float) Math.hypot(bx - ax, by - ay);
        int n = Math.max(1, (int) (len / 2f));
        for (int i = 0; i <= n; i++) {
            int x = (int) (ax + (bx - ax) * i / n), y = (int) (ay + (by - ay) * i / n);
            g.fill(x, y, x + 2, y + 2, argb);
        }
    }

    /** Fills a convex polygon with 1px scanlines. */
    public static void fillPoly(GuiGraphics g, List<float[]> pts, int argb) {
        int n = pts.size();
        if (n < 3) return;
        int W = g.guiWidth(), H = g.guiHeight();
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (float[] p : pts) { minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]); }
        int y0 = Math.max(0, (int) Math.ceil(minY)), y1 = Math.min(H - 1, (int) Math.floor(maxY));
        for (int y = y0; y <= y1; y++) {
            float yy = y + 0.5f, xmin = Float.MAX_VALUE, xmax = -Float.MAX_VALUE;
            for (int i = 0; i < n; i++) {
                float[] a = pts.get(i), b = pts.get((i + 1) % n);
                if ((a[1] <= yy && b[1] > yy) || (b[1] <= yy && a[1] > yy)) {
                    float t = (yy - a[1]) / (b[1] - a[1]);
                    float x = a[0] + t * (b[0] - a[0]);
                    xmin = Math.min(xmin, x); xmax = Math.max(xmax, x);
                }
            }
            if (xmax >= xmin) {
                int xa = Math.max(0, (int) xmin), xb = Math.min(W, (int) Math.ceil(xmax));
                if (xb > xa) g.fill(xa, y, xb, y + 1, argb);
            }
        }
    }

    public static void circle(GuiGraphics g, int cx, int cy, int r, int dots, float fraction, int argb) {
        int n = (int) (dots * fraction);
        for (int i = 0; i < n; i++) {
            double a = -Math.PI / 2 + i * (2 * Math.PI / dots);
            int x = cx + (int) Math.round(Math.cos(a) * r), y = cy + (int) Math.round(Math.sin(a) * r);
            g.fill(x, y, x + 2, y + 2, argb);
        }
    }

    /** Black pill with a yellow underline and colored text, centered on cx. */
    public static void label(GuiGraphics g, Font f, String s, int cx, int y, int rgb) {
        int w = f.width(s);
        g.fill(cx - w / 2 - 3, y - 2, cx + w / 2 + 3, y + 10, rgba(BLACK, 0.65f));
        g.fill(cx - w / 2 - 3, y + 10, cx + w / 2 + 3, y + 11, rgba(YELLOW, 0.9f));
        g.drawString(f, s, cx - w / 2, y, 0xFF000000 | rgb);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, rgba(0x0C0C0C, 0.75f));
        g.fill(x, y, x + w, y + 1, rgba(YELLOW, 1f));
    }
    private Draw() {}
}
