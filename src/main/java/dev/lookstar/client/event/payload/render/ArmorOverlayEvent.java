package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

 
public final class ArmorOverlayEvent extends LookStarEvent {
    private final boolean takingDamage;
    private int overlay;

    public ArmorOverlayEvent(boolean takingDamage, int overlay) {
        this.takingDamage = takingDamage;
        this.overlay = overlay;
    }

    public boolean isTakingDamage() {
        return this.takingDamage;
    }

    public int getOverlay() {
        return this.overlay;
    }

    public void setOverlay(final int overlay) {
        this.overlay = overlay;
    }
}
