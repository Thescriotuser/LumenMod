package com.lumen;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.lumen.config.Config;
import com.lumen.gui.ClickGui;
import com.lumen.module.Modules;
import com.lumen.render.Overlay;
import com.lumen.render.Stats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

import java.util.HashSet;
import java.util.Set;

public class LumenClient implements ClientModInitializer {
    private static boolean prevKey, fullbrightApplied, sprintForced, deathHandled;
    private static Integer zoomBackup;
    private static final Set<Integer> glowed = new HashSet<>();

    @Override
    public void onInitializeClient() {
        Config.load();
        ClientTickEvents.END_CLIENT_TICK.register(LumenClient::tick);
        HudRenderCallback.EVENT.register((g, delta) -> Overlay.render(g, delta.getGameTimeDeltaPartialTick(true)));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
            ClientCommandManager.literal("wp")
                .then(ClientCommandManager.literal("add")
                    .then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
                        Minecraft mc = Minecraft.getInstance();
                        String n = StringArgumentType.getString(ctx, "name");
                        Config.addWaypoint(n, mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.level.dimension().toString());
                        ctx.getSource().sendFeedback(Component.literal("Waypoint '" + n + "' added"));
                        return 1;
                    })))
                .then(ClientCommandManager.literal("del")
                    .then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
                        String n = StringArgumentType.getString(ctx, "name");
                        boolean ok = Config.removeWaypoint(n);
                        ctx.getSource().sendFeedback(Component.literal(ok ? "Removed '" + n + "'" : "No waypoint '" + n + "'"));
                        return 1;
                    })))
                .then(ClientCommandManager.literal("list").executes(ctx -> {
                    for (Config.Waypoint w : Config.waypoints())
                        ctx.getSource().sendFeedback(Component.literal(w.name + "  " + (int) w.x + " " + (int) w.y + " " + (int) w.z));
                    return 1;
                }))));
    }

    private static ParticleOptions particle(int i) {
        return switch (i) {
            case 1 -> ParticleTypes.FLAME;
            case 2 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 3 -> ParticleTypes.HAPPY_VILLAGER;
            case 4 -> ParticleTypes.CRIT;
            default -> ParticleTypes.END_ROD;
        };
    }

    private static void tick(Minecraft mc) {
        Stats.tick(mc);

        // Right Shift opens/closes the GUI (polled directly: independent of key-binding API changes)
        long win = GLFW.glfwGetCurrentContext();
        boolean down = win != 0 && GLFW.glfwGetKey(win, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
        if (down && !prevKey) {
            if (mc.screen instanceof ClickGui gui) gui.beginClose();
            else if (mc.screen == null && mc.player != null) mc.setScreen(new ClickGui());
        }
        prevKey = down;

        if (mc.level == null || mc.player == null) { glowed.clear(); fullbrightApplied = false; zoomBackup = null; return; }

        // Fullbright: hidden client-side night vision, refreshed before it can flicker
        if (Modules.FULLBRIGHT.isEnabled()) {
            MobEffectInstance cur = mc.player.getEffect(MobEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false, false));
                fullbrightApplied = true;
            }
        } else if (fullbrightApplied) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            fullbrightApplied = false;
        }

        // Toggle sprint: hold the vanilla sprint key for you while moving forward
        if (Modules.SPRINT.isEnabled() && mc.screen == null && mc.options.keyUp.isDown()) {
            mc.options.keySprint.setDown(true);
            sprintForced = true;
        } else if (sprintForced) {
            mc.options.keySprint.setDown(false);
            sprintForced = false;
        }

        // Smooth zoom (hold C)
        boolean zoomHeld = Modules.ZOOM.isEnabled() && mc.screen == null && win != 0
                && GLFW.glfwGetKey(win, GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
        int curFov = mc.options.fov().get();
        if (zoomHeld) {
            if (zoomBackup == null) zoomBackup = curFov;
            int target = (int) Modules.ZOOM.get("FOV").number();
            int next = (int) Math.round(curFov + (target - curFov) * 0.35);
            if (next == curFov && curFov != target) next += Integer.compare(target, curFov);
            mc.options.fov().set(next);
        } else if (zoomBackup != null) {
            int next = (int) Math.round(curFov + (zoomBackup - curFov) * 0.35);
            if (next == curFov && curFov != zoomBackup) next += Integer.compare(zoomBackup, curFov);
            mc.options.fov().set(next);
            if (next == zoomBackup) zoomBackup = null;
        }

        // Death waypoint
        if (!mc.player.isAlive()) {
            if (Modules.DEATH_WP.isEnabled() && !deathHandled) {
                Config.addWaypoint("Death", mc.player.getX(), mc.player.getY(), mc.player.getZ(), mc.level.dimension().toString());
                deathHandled = true;
            }
        } else deathHandled = false;

        // Glow outlines (client-side glowing flag; vanilla draws it through walls)
        if (Modules.GLOW.isEnabled()) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == mc.player) continue;
                if (e instanceof Player || e instanceof ItemEntity) { e.setGlowingTag(true); glowed.add(e.getId()); }
            }
        } else if (!glowed.isEmpty()) {
            for (int id : glowed) { Entity e = mc.level.getEntity(id); if (e != null) e.setGlowingTag(false); }
            glowed.clear();
        }

        // Particles
        if (Modules.PARTICLES.isEnabled()) {
            long t = mc.level.getGameTime();
            ParticleOptions type = particle(Modules.PARTICLES.get("Type").index());
            int style = Modules.PARTICLES.get("Style").index();
            double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
            if (style == 0) {
                double ang = t * 0.25, y = py + (t % 40) / 40.0 * 1.9;
                for (int k = 0; k < 2; k++) {
                    double a = ang + k * Math.PI;
                    mc.level.addParticle(type, px + Math.cos(a) * 0.8, y, pz + Math.sin(a) * 0.8, 0, 0.01, 0);
                }
            } else if (style == 1) {
                for (int k = 0; k < 3; k++) {
                    double a = t * 0.3 + k * (Math.PI * 2 / 3);
                    mc.level.addParticle(type, px + Math.cos(a) * 0.45, py + mc.player.getBbHeight() + 0.25, pz + Math.sin(a) * 0.45, 0, 0, 0);
                }
            } else {
                for (int k = 0; k < 2; k++) {
                    double a = Math.random() * Math.PI * 2, r = 0.5 + Math.random() * 0.7;
                    mc.level.addParticle(type, px + Math.cos(a) * r, py + Math.random() * 1.9, pz + Math.sin(a) * r, 0, 0.02, 0);
                }
            }
        }
    }
}
