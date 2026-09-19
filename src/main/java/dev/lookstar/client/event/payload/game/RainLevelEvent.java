package dev.lookstar.client.event.payload.game;

import dev.lookstar.client.event.LookStarEvent;

 
public final class RainLevelEvent extends LookStarEvent {
    private final float delta;
    private float rainLevel;

    public RainLevelEvent(float delta) {
        this.delta = delta;
    }

    public float getDelta() {
        return this.delta;
    }

    public float getRainLevel() {
        return this.rainLevel;
    }

    public void setRainLevel(float rainLevel) {
        this.rainLevel = rainLevel;
        cancel();
    }
}
