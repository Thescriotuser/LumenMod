package com.lumen.module;

import com.lumen.module.Module.Category;
import java.util.ArrayList;
import java.util.List;

public final class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    // ---- RENDER ----
    public static final Module BLOCK_HIGHLIGHT = add("Block Highlight", "Filled glowing highlight on the block you target", Category.RENDER, true,
            Setting.color("Color", 0), Setting.num("Fill", 0, 60, 24), Setting.bool("Outline", true),
            Setting.bool("Glide", true), Setting.bool("Pulse", true), Setting.bool("Info", false));
    public static final Module PLAYER_ESP   = add("Player ESP", "Boxes and health bars on players", Category.RENDER, false,
            Setting.color("Color", 0), Setting.bool("Health Bar", true));
    public static final Module MOB_ESP      = add("Mob ESP", "Boxes around hostile mobs", Category.RENDER, false, Setting.color("Color", 6));
    public static final Module ITEM_ESP     = add("Item ESP", "Boxes around dropped items", Category.RENDER, false);
    public static final Module STORAGE_ESP  = add("Storage ESP", "Wireframes on chests, barrels, shulkers", Category.RENDER, false, Setting.color("Color", 1));
    public static final Module TRACERS      = add("Tracers", "Lines from the screen bottom to entities", Category.RENDER, false,
            Setting.color("Color", 0), Setting.bool("Players", true), Setting.bool("Mobs", false));
    public static final Module GLOW         = add("Glow Outlines", "Glowing outline on players and items", Category.RENDER, false);
    public static final Module LABELS       = add("Labels", "Name, health and distance tags", Category.RENDER, false);
    public static final Module TRAJECTORIES = add("Trajectories", "Flight path of bows, pearls, tridents...", Category.RENDER, false, Setting.color("Color", 0));
    public static final Module WAYPOINTS    = add("Waypoints", "Markers set with /wp add <name>", Category.RENDER, true);
    public static final Module CHUNK_BORDERS= add("Chunk Borders", "Wireframe of the chunk you stand in", Category.RENDER, false, Setting.color("Color", 1));
    public static final Module ATTACK_RING  = add("Attack Ring", "Cooldown ring around the crosshair", Category.RENDER, false, Setting.color("Color", 0));

    // ---- HUD ----
    public static final Module WATERMARK    = add("Watermark", "Name + FPS panel", Category.HUD, true);
    public static final Module COORDS       = add("Coordinates", "XYZ and facing panel", Category.HUD, true);
    public static final Module COMPASS      = add("Compass", "Heading strip at the top", Category.HUD, false);
    public static final Module RADAR        = add("Radar", "Top-down player radar", Category.HUD, false, Setting.num("Range", 20, 100, 40));
    public static final Module KEYSTROKES   = add("Keystrokes", "WASD, mouse buttons and CPS", Category.HUD, false, Setting.bool("CPS", true));
    public static final Module ARMOR        = add("Armor HUD", "Armor pieces with durability", Category.HUD, false);
    public static final Module EFFECTS      = add("Effects HUD", "Active potion effects", Category.HUD, false);
    public static final Module INFO         = add("Info", "Speed, ping and clock", Category.HUD, false);
    public static final Module TARGET_HUD   = add("Target HUD", "Name and health of what you look at", Category.HUD, false);
    public static final Module MODULE_LIST  = add("Module List", "List of enabled modules", Category.HUD, false);

    // ---- WORLD ----
    public static final Module FULLBRIGHT   = add("Fullbright", "Maximum brightness everywhere", Category.WORLD, false);
    public static final Module ATMOSPHERE   = add("Atmosphere", "Color tint and vignette", Category.WORLD, false,
            Setting.color("Color", 0), Setting.num("Tint", 0, 30, 6), Setting.num("Vignette", 0, 100, 60));
    public static final Module HEALTH_VIG   = add("Low Health Warning", "Pulsing red edges when hurt", Category.WORLD, false);
    public static final Module PARTICLES    = add("Particles", "Particle effects around you", Category.WORLD, false,
            Setting.mode("Style", 0, "Helix", "Halo", "Aura"),
            Setting.mode("Type", 0, "End Rod", "Flame", "Soul Flame", "Villager", "Crit"));

    // ---- PLAYER ----
    public static final Module SPRINT       = add("Toggle Sprint", "Sprint automatically while moving forward", Category.PLAYER, false);
    public static final Module ZOOM         = add("Zoom", "Hold C to zoom smoothly", Category.PLAYER, true, Setting.num("FOV", 30, 70, 30));
    public static final Module DEATH_WP     = add("Death Waypoint", "Drops a waypoint where you die", Category.PLAYER, true);

    private static Module add(String n, String d, Category c, boolean def, Setting... s) {
        Module m = new Module(n, d, c, def, s);
        ALL.add(m);
        return m;
    }
    private Modules() {}
}
