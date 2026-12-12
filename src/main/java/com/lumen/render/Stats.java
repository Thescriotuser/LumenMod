package com.lumen.render;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

public final class Stats {
    public static double speed;
    private static double lx, lz;
    private static boolean has, pl, pr;
    private static final ArrayDeque<Long> lmb = new ArrayDeque<>(), rmb = new ArrayDeque<>();

    /** Per client tick: movement speed in blocks/second. */
    public static void tick(Minecraft mc) {
        if (mc.player == null) { has = false; return; }
        double x = mc.player.getX(), z = mc.player.getZ();
        if (has) speed += (Math.hypot(x - lx, z - lz) * 20 - speed) * 0.3;
        lx = x; lz = z; has = true;
    }

    /** Per frame: accurate click counting straight from GLFW. */
    public static void pollMouse(Minecraft mc) {
        long win = GLFW.glfwGetCurrentContext();
        if (win == 0) return;
        boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        long now = System.currentTimeMillis();
        if (mc.screen == null) {
            if (l && !pl) lmb.add(now);
            if (r && !pr) rmb.add(now);
        }
        pl = l; pr = r;
        while (!lmb.isEmpty() && now - lmb.peekFirst() > 1000) lmb.pollFirst();
        while (!rmb.isEmpty() && now - rmb.peekFirst() > 1000) rmb.pollFirst();
    }

    public static int cpsLeft() { return lmb.size(); }
    public static int cpsRight() { return rmb.size(); }
    private Stats() {}
}
