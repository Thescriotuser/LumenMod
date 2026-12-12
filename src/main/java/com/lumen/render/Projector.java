package com.lumen.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Projects world positions onto the GUI, with near-plane clipping, so we don't depend on 3D render internals. */
public final class Projector {
    private static final double NEAR = 0.05;
    /** Cube corner i: bit0 = x max, bit1 = y max, bit2 = z max. */
    public static final int[][] EDGES = {{0,1},{2,3},{4,5},{6,7},{0,2},{1,3},{4,6},{5,7},{0,4},{1,5},{2,6},{3,7}};

    private static double ex, ey, ez, fx, fy, fz, rx, ry, rz, ux, uy, uz, f, aspect;
    private static int sw, sh;

    public static Vec3 eye() { return new Vec3(ex, ey, ez); }

    public static void begin(Minecraft mc, float pt, int w, int h) {
        LocalPlayer p = mc.player;
        Vec3 e = p.getEyePosition(pt);
        ex = e.x; ey = e.y; ez = e.z;
        double yaw = Math.toRadians(p.getViewYRot(pt)), pit = Math.toRadians(p.getViewXRot(pt));
        fx = -Math.sin(yaw) * Math.cos(pit); fy = -Math.sin(pit); fz = Math.cos(yaw) * Math.cos(pit);
        rx = -Math.cos(yaw); ry = 0; rz = -Math.sin(yaw);
        ux = ry * fz - rz * fy; uy = rz * fx - rx * fz; uz = rx * fy - ry * fx;
        double fov = Math.toRadians(mc.options.fov().get());
        f = 1.0 / Math.tan(fov / 2);
        aspect = (double) w / h; sw = w; sh = h;
    }

    public static double[] cam(double x, double y, double z) {
        double dx = x - ex, dy = y - ey, dz = z - ez;
        return new double[]{dx * rx + dy * ry + dz * rz, dx * ux + dy * uy + dz * uz, dx * fx + dy * fy + dz * fz};
    }

    private static float[] scr(double[] c) {
        double nx = (c[0] / c[2]) * f / aspect, ny = (c[1] / c[2]) * f;
        return new float[]{(float) ((nx * 0.5 + 0.5) * sw), (float) ((0.5 - ny * 0.5) * sh)};
    }

    /** {x, y} in GUI coords, or null if behind the camera. */
    public static float[] project(double x, double y, double z) {
        double[] c = cam(x, y, z);
        return c[2] < NEAR ? null : scr(c);
    }

    private static double[] clipTo(double[] out, double[] in) {
        double t = (NEAR - out[2]) / (in[2] - out[2]);
        return new double[]{out[0] + (in[0] - out[0]) * t, out[1] + (in[1] - out[1]) * t, NEAR};
    }

    /** Screen-space segment clipped to the near plane: {{x1,y1},{x2,y2}} or null. */
    public static float[][] segment(Vec3 a, Vec3 b) {
        double[] ca = cam(a.x, a.y, a.z), cb = cam(b.x, b.y, b.z);
        if (ca[2] < NEAR && cb[2] < NEAR) return null;
        if (ca[2] < NEAR) ca = clipTo(ca, cb);
        else if (cb[2] < NEAR) cb = clipTo(cb, ca);
        return new float[][]{scr(ca), scr(cb)};
    }

    /** Clips a camera-space polygon against the near plane and projects it. */
    public static List<float[]> polygon(double[][] cs) {
        List<double[]> out = new ArrayList<>();
        int n = cs.length;
        for (int i = 0; i < n; i++) {
            double[] a = cs[i], b = cs[(i + 1) % n];
            boolean ain = a[2] >= NEAR, bin = b[2] >= NEAR;
            if (ain) out.add(a);
            if (ain != bin) out.add(ain ? clipTo(b, a) : clipTo(a, b));
        }
        List<float[]> res = new ArrayList<>();
        for (double[] c : out) res.add(scr(c));
        return res;
    }

    public static Vec3[] corners(AABB b) {
        Vec3[] c = new Vec3[8];
        for (int i = 0; i < 8; i++)
            c[i] = new Vec3((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ);
        return c;
    }

    /** Screen bounds {minX, minY, maxX, maxY} of a box, or null if fully behind the camera. */
    public static float[] bounds(AABB b) {
        Vec3[] c = corners(b);
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        boolean any = false;
        for (int[] e : EDGES) {
            float[][] s = segment(c[e[0]], c[e[1]]);
            if (s == null) continue;
            for (float[] p : s) {
                any = true;
                minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]);
                minY = Math.min(minY, p[1]); maxY = Math.max(maxY, p[1]);
            }
        }
        return any ? new float[]{minX, minY, maxX, maxY} : null;
    }
    private Projector() {}
}
