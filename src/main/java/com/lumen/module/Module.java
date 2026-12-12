package com.lumen.module;

import java.util.ArrayList;
import java.util.List;

public class Module {
    public enum Category {
        RENDER("Render"), HUD("HUD"), WORLD("World"), PLAYER("Player");
        public final String label;
        Category(String label) { this.label = label; }
    }

    public final String name, description;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    private boolean enabled;

    public Module(String name, String description, Category category, boolean enabled, Setting... s) {
        this.name = name; this.description = description; this.category = category; this.enabled = enabled;
        for (Setting x : s) settings.add(x);
    }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean e) { enabled = e; }
    public void toggle() { enabled = !enabled; }

    public Setting get(String n) {
        for (Setting s : settings) if (s.name.equals(n)) return s;
        throw new IllegalArgumentException("No setting " + n + " on " + name);
    }
}
