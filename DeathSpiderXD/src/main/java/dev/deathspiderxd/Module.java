package dev.deathspiderxd;

public enum Module {
    KILL_AURA("Kill Aura", "Combat", true), AIM_ASSIST("Aim Assist", "Combat", true),
    AUTO_TOTEM("Auto Totem", "Combat", true), TARGET_HUD("Target HUD", "Combat", false),
    XRAY("X-Ray", "Render", true), BLOCK_ESP("Block ESP", "Render", false),
    PLAYER_ESP("Player ESP", "Render", true),
    ENTITY_ESP("Entity ESP", "Render", true), FULLBRIGHT("Fullbright", "Render", true),
    AUTO_SPRINT("Auto Sprint", "Movement", true), AUTO_WALK("Auto Walk", "Movement", true),
    FLY("Fly", "Movement", true), FAST_PLACE("Fast Place", "Movement", true),
    FAST_BREAK("Fast Break", "Movement", true),
    INVENTORY_HUD("Inventory HUD", "Player", false), ARMOR_HUD("Armor HUD", "Player", false),
    POTION_HUD("Potion HUD", "Player", false), COORDS("Coordinates", "Player", false),
    KEYSTROKES("Keystrokes", "Player", false), FPS("FPS Counter", "Player", false),
    CPS("CPS Counter", "Player", false),
    ZOOM("Zoom (hold C)", "Misc", false), CROSSHAIR("Custom Crosshair", "Misc", false),
    NOTIFICATIONS("Notifications", "Misc", false);

    public final String title, category;
    public final boolean localOnly;
    public boolean enabled;
    public int level = 2;

    Module(String title, String category, boolean localOnly) {
        this.title = title; this.category = category; this.localOnly = localOnly;
    }

    /** Enabled AND permitted here. Cheats require an unpublished single-player world. */
    public boolean active() {
        return enabled && (!localOnly || Client.isLocal());
    }
}
