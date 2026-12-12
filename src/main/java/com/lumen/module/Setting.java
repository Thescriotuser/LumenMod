package com.lumen.module;

public class Setting {
    public enum Type { BOOL, NUM, MODE }

    public final String name;
    public final Type type;
    public boolean b;
    public double v, min, max;
    public String[] modes;
    public int mode;

    private Setting(String name, Type type) { this.name = name; this.type = type; }

    public static Setting bool(String name, boolean def) { Setting s = new Setting(name, Type.BOOL); s.b = def; return s; }
    public static Setting num(String name, double min, double max, double def) {
        Setting s = new Setting(name, Type.NUM); s.min = min; s.max = max; s.v = def; return s;
    }
    public static Setting mode(String name, int def, String... modes) {
        Setting s = new Setting(name, Type.MODE); s.modes = modes; s.mode = def; return s;
    }
    public static Setting color(String name, int def) { return mode(name, def, Colors.NAMES); }

    public boolean bool() { return b; }
    public double number() { return v; }
    public int rgb() { return Colors.VALUES[Math.floorMod(mode, Colors.VALUES.length)]; }
    public int index() { return mode; }
    public String modeName() { return modes[mode]; }
    public void cycle(int dir) { mode = Math.floorMod(mode + dir, modes.length); }

    public double raw() { return type == Type.BOOL ? (b ? 1 : 0) : type == Type.NUM ? v : mode; }
    public void setRaw(double d) {
        if (type == Type.BOOL) b = d > 0.5;
        else if (type == Type.NUM) v = Math.max(min, Math.min(max, d));
        else mode = Math.floorMod((int) d, modes.length);
    }
}
