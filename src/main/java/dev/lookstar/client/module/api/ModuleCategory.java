package dev.lookstar.client.module.api;


 
public enum ModuleCategory {
    VISUAL("Visuals", "V"),
    UTILITIES("Util", "J"),
    HUD("Hud", "A"),
    PVP("Pvp", "A"),
    CLIENT("Client", "G");

    private final String name;
    private final String icon;

    ModuleCategory(final String name, final String icon) {
        this.name = name;
        this.icon = icon;
    }

    public String getName() {
        return this.name;
    }

    public String getIcon() {
        return this.icon;
    }
}
