package dev.lookstar.client.event.payload.render.item;

import dev.lookstar.client.event.LookStarEvent;

 
public class CurrentSwingDurationEvent extends LookStarEvent {
    private float animation;

    public CurrentSwingDurationEvent(final float animation) {
        this.animation = animation;
    }

    public float getAnimation() {
        return this.animation;
    }

    public void setAnimation(final float animation) {
        this.animation = animation;
    }
}
