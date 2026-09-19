package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

 
public final class DamageOverlayColorEvent extends LookStarEvent {
    private int color;

    public DamageOverlayColorEvent(int color) {
        this.color = color;
    }

    public int getColor() {
        return this.color;
    }

    public void setColor(final int color) {
        this.color = color;
    }
}
