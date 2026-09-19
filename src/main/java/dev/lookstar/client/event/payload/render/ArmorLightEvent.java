package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

 
public final class ArmorLightEvent extends LookStarEvent {
    private int light;

    public ArmorLightEvent(int light) {
        this.light = light;
    }

    public int getLight() {
        return this.light;
    }

    public void setLight(final int light) {
        this.light = light;
    }
}
