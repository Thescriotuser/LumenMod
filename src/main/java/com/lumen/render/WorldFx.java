package com.lumen.render;

import com.lumen.config.Config;
import com.lumen.module.Module;
import com.lumen.module.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Everything drawn "in the world" (projected onto the screen). */
public final class WorldFx {
    // ---- cube drawing -------------------------------------------------------------------------
    // face corner indices (see Projector.EDGES for the corner numbering)
    private static final int[][] FACES = {{0,2,6,4},{1,5,7,3},{0,4,5,1},{2,3,7,6},{0,1,3,2},{4,6,7,5}};
    private static final float[] SHADE = {0.75f, 0.75f, 0.55f, 1.0f, 0.85f, 0.85f};

    public static void cube(GuiGraphics g, AABB b, int rgb, float fillAlpha, float lineAlpha, boolean lines) {
        Vec3 eye = Projector.eye();
        Vec3[] c = Projector.corners(b);
        if (fillAlpha > 0.003f) {
            boolean[] vis = {eye.x < b.minX, eye.x > b.maxX, eye.y < b.minY, eye.y > b.maxY, eye.z < b.minZ, eye.z > b.maxZ};
            for (int f = 0; f < 6; f++) {
                if (!vis[f]) continue;
                double[][] cs = new double[4][];
                for (int k = 0; k < 4; k++) cs[k] = Projector.cam(c[FACES[f][k]].x, c[FACES[f][k]].y, c[FACES[f][k]].z);
                Draw.fillPoly(g, Projector.polygon(cs), Draw.rgba(rgb, fillAlpha * SHADE[f]));
            }
        }
        if (lines && lineAlpha > 0.01f) {
            int col = Draw.rgba(rgb, lineAlpha);
            for (int[] e : Projector.EDGES) {
                float[][] s = Projector.segment(c[e[0]], c[e[1]]);
                if (s != null) Draw.line(g, s[0][0], s[0][1], s[1][0], s[1][1], col);
            }
        }
    }

    private static void seg(GuiGraphics g, Vec3 a, Vec3 b, int argb) {
        float[][] s = Projector.segment(a, b);
        if (s != null) Draw.line(g, s[0][0], s[0][1], s[1][0], s[1][1], argb);
    }

    // ---- block highlight ----------------------------------------------------------------------
    private static final double[] cur = new double[6];
    private static boolean curInit;
    private static float fade;

    public static void blockHighlight(GuiGraphics g, Minecraft mc, Font font, float dt) {
        Module m = Modules.BLOCK_HIGHLIGHT;
        AABB target = null;
        BlockPos tp = null;
        BlockState st = null;
        if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
            tp = bhr.getBlockPos();
            st = mc.level.getBlockState(tp);
            VoxelShape shape = st.getShape(mc.level, tp);
            target = shape.isEmpty() ? new AABB(tp) : shape.bounds().move(tp);
        }
        float kMove = 1f - (float) Math.exp(-dt * 22), kFade = 1f - (float) Math.exp(-dt * (target != null ? 16 : 9));
        if (target != null) {
            double[] t = {target.minX, target.minY, target.minZ, target.maxX, target.maxY, target.maxZ};
            if (!curInit || fade < 0.05f || !m.get("Glide").bool()) { System.arraycopy(t, 0, cur, 0, 6); curInit = true; }
            else for (int i = 0; i < 6; i++) cur[i] += (t[i] - cur[i]) * kMove;
            fade += (1f - fade) * kFade;
        } else {
            fade += (0f - fade) * kFade;
        }
        if (fade < 0.02f || !curInit) return;

        int rgb = m.get("Color").rgb();
        float pulse = m.get("Pulse").bool() ? 0.85f + 0.15f * (float) Math.sin(System.nanoTime() / 2.4e8) : 1f;
        AABB box = new AABB(cur[0], cur[1], cur[2], cur[3], cur[4], cur[5]).inflate(0.003);
        float fill = (float) m.get("Fill").number() / 100f * fade * pulse;
        cube(g, box, rgb, fill, 0.95f * fade, m.get("Outline").bool());

        if (m.get("Info").bool() && target != null) {
            float[] s = Projector.project((cur[0] + cur[3]) / 2, cur[4] + 0.45, (cur[2] + cur[5]) / 2);
            if (s != null) {
                String name = st.getBlock().getName().getString();
                Draw.label(g, font, name + "  " + tp.getX() + " " + tp.getY() + " " + tp.getZ(), (int) s[0], (int) s[1], rgb);
            }
        }
    }

    // ---- entity ESP / labels / tracers --------------------------------------------------------
    public static void entities(GuiGraphics g, Minecraft mc, Font font, float pt) {
        boolean pEsp = Modules.PLAYER_ESP.isEnabled(), mEsp = Modules.MOB_ESP.isEnabled(), iEsp = Modules.ITEM_ESP.isEnabled();
        boolean labels = Modules.LABELS.isEnabled(), tracers = Modules.TRACERS.isEnabled();
        if (!pEsp && !mEsp && !iEsp && !labels && !tracers) return;

        int pCol = Modules.PLAYER_ESP.get("Color").rgb(), mCol = Modules.MOB_ESP.get("Color").rgb();
        int tCol = Modules.TRACERS.get("Color").rgb();
        boolean tPlayers = Modules.TRACERS.get("Players").bool(), tMobs = Modules.TRACERS.get("Mobs").bool();
        boolean hpBar = Modules.PLAYER_ESP.get("Health Bar").bool();
        Vec3 eye = Projector.eye();
        int sw = g.guiWidth(), sh = g.guiHeight();

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == mc.player) continue;
            boolean isPlayer = e instanceof Player, isMob = e instanceof Enemy, isItem = e instanceof ItemEntity;
            if (!isPlayer && !isMob && !isItem) continue;
            boolean box = isPlayer ? pEsp : isMob ? mEsp : iEsp;
            boolean tr = tracers && ((isPlayer && tPlayers) || (isMob && tMobs));
            if (!box && !labels && !tr) continue;

            Vec3 ip = e.getPosition(pt);
            double dist = ip.distanceTo(eye);
            if (dist > 128) continue;
            AABB bb = e.getBoundingBox().move(ip.subtract(e.position()));
            int rgb = isPlayer ? pCol : isMob ? mCol : Draw.WHITE;

            if (tr) {
                float[] s = Projector.project(ip.x, ip.y + e.getBbHeight() / 2, ip.z);
                if (s != null) Draw.line(g, sw / 2f, sh, s[0], s[1], Draw.rgba(tCol, (float) Math.max(0.35, 0.95 - dist / 160)));
            }

            float[] r = Projector.bounds(bb);
            if (r == null) continue;
            int x1 = (int) r[0], y1 = (int) r[1], x2 = (int) r[2], y2 = (int) r[3];
            if (box) {
                Draw.outline(g, x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0xAA000000);
                Draw.outline(g, x1, y1, x2, y2, 0xFF000000 | rgb);
                if (hpBar && isPlayer && e instanceof LivingEntity le) {
                    float frac = Math.max(0, Math.min(1, le.getHealth() / Math.max(1f, le.getMaxHealth())));
                    int bx = x1 - 5, bh = y2 - y1;
                    g.fill(bx - 1, y1 - 1, bx + 3, y2 + 1, 0xAA000000);
                    g.fill(bx, y2 - (int) (bh * frac), bx + 2, y2, 0xFF000000 | Draw.YELLOW);
                }
            }
            if (labels) {
                String s;
                if (e instanceof ItemEntity ie) s = ie.getItem().getCount() + "x " + ie.getItem().getHoverName().getString();
                else if (e instanceof LivingEntity le) s = e.getName().getString() + "  " + (int) le.getHealth() + "hp  " + (int) dist + "m";
                else s = e.getName().getString();
                Draw.label(g, font, s, (x1 + x2) / 2, y1 - 14, rgb);
            }
        }
    }

    // ---- storage ESP --------------------------------------------------------------------------
    public static void storage(GuiGraphics g, Minecraft mc) {
        int rgb = Modules.STORAGE_ESP.get("Color").rgb();
        Vec3 eye = Projector.eye();
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            LevelChunk ch = mc.level.getChunkSource().getChunkNow(cx + dx, cz + dz);
            if (ch == null) continue;
            for (BlockEntity be : ch.getBlockEntities().values()) {
                if (!(be instanceof ChestBlockEntity || be instanceof EnderChestBlockEntity
                        || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity)) continue;
                BlockPos p = be.getBlockPos();
                if (eye.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) > 64 * 64) continue;
                cube(g, new AABB(p).deflate(0.05), rgb, 0.10f, 0.95f, true);
            }
        }
    }

    // ---- chunk borders ------------------------------------------------------------------------
    public static void chunkBorders(GuiGraphics g, Minecraft mc) {
        int col = Draw.rgba(Modules.CHUNK_BORDERS.get("Color").rgb(), 0.8f);
        BlockPos pp = mc.player.blockPosition();
        double x0 = (pp.getX() >> 4) << 4, z0 = (pp.getZ() >> 4) << 4, x1 = x0 + 16, z1 = z0 + 16;
        int baseY = (pp.getY() >> 4) << 4;
        double yLo = baseY - 16, yHi = baseY + 32;
        for (double y = yLo; y <= yHi; y += 16) {
            seg(g, new Vec3(x0, y, z0), new Vec3(x1, y, z0), col);
            seg(g, new Vec3(x1, y, z0), new Vec3(x1, y, z1), col);
            seg(g, new Vec3(x1, y, z1), new Vec3(x0, y, z1), col);
            seg(g, new Vec3(x0, y, z1), new Vec3(x0, y, z0), col);
        }
        seg(g, new Vec3(x0, yLo, z0), new Vec3(x0, yHi, z0), col);
        seg(g, new Vec3(x1, yLo, z0), new Vec3(x1, yHi, z0), col);
        seg(g, new Vec3(x1, yLo, z1), new Vec3(x1, yHi, z1), col);
        seg(g, new Vec3(x0, yLo, z1), new Vec3(x0, yHi, z1), col);
    }

    // ---- trajectories -------------------------------------------------------------------------
    public static void trajectories(GuiGraphics g, Minecraft mc, float pt) {
        LocalPlayer p = mc.player;
        Item it = p.getMainHandItem().getItem();
        double speed, grav;
        if (it == Items.BOW) {
            if (!p.isUsingItem()) return;
            float f = p.getTicksUsingItem() / 20f;
            f = (f * f + f * 2f) / 3f;
            if (f < 0.1f) return;
            if (f > 1f) f = 1f;
            speed = f * 3.0; grav = 0.05;
        } else if (it == Items.CROSSBOW) { speed = 3.15; grav = 0.05;
        } else if (it == Items.TRIDENT) { speed = 2.5; grav = 0.05;
        } else if (it == Items.ENDER_PEARL || it == Items.SNOWBALL || it == Items.EGG) { speed = 1.5; grav = 0.03;
        } else if (it == Items.SPLASH_POTION || it == Items.LINGERING_POTION) { speed = 0.5; grav = 0.05;
        } else return;

        int rgb = Modules.TRAJECTORIES.get("Color").rgb();
        double yaw = Math.toRadians(p.getViewYRot(pt)), pit = Math.toRadians(p.getViewXRot(pt));
        Vec3 vel = new Vec3(-Math.sin(yaw) * Math.cos(pit), -Math.sin(pit), Math.cos(yaw) * Math.cos(pit)).scale(speed);
        Vec3 pos = p.getEyePosition(pt).subtract(0, 0.1, 0);

        List<Vec3> pts = new ArrayList<>();
        pts.add(pos);
        Vec3 end = null;
        for (int i = 0; i < 120; i++) {
            Vec3 next = pos.add(vel);
            BlockHitResult hr = mc.level.clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hr.getType() != HitResult.Type.MISS) { end = hr.getLocation(); pts.add(end); break; }
            pts.add(next);
            pos = next;
            vel = vel.scale(0.99).subtract(0, grav, 0);
        }
        for (int i = 1; i < pts.size(); i++) {
            float a = 0.95f - 0.5f * i / pts.size();
            seg(g, pts.get(i - 1), pts.get(i), Draw.rgba(rgb, a));
        }
        if (end != null) cube(g, new AABB(end, end).inflate(0.12), Draw.WHITE, 0.6f, 1f, true);
    }

    // ---- waypoints ----------------------------------------------------------------------------
    public static void waypoints(GuiGraphics g, Minecraft mc, Font font) {
        String dim = mc.level.dimension().toString();
        Vec3 eye = Projector.eye();
        for (Config.Waypoint wp : Config.waypoints()) {
            if (!dim.equals(wp.dim)) continue;
            float[] s = Projector.project(wp.x, wp.y + 1.0, wp.z);
            if (s == null) continue;
            int sx = (int) s[0], sy = (int) s[1];
            for (int i = -4; i <= 4; i++) {
                int half = 4 - Math.abs(i);
                g.fill(sx - half, sy + i, sx + half + 1, sy + i + 1, 0xFFFFD400);
            }
            double d = eye.distanceTo(new Vec3(wp.x, wp.y, wp.z));
            Draw.label(g, font, wp.name + "  " + (int) d + "m", sx, sy - 20, Draw.WHITE);
        }
    }
    private WorldFx() {}
}
