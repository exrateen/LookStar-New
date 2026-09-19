package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

 
public final class RenderAirEvent extends LookStarEvent {
    private int y;

    public RenderAirEvent(int y) {
        this.y = y;
    }

    public int getY() {
        return this.y;
    }

    public void setY(int y) {
        this.y = y;
    }
}