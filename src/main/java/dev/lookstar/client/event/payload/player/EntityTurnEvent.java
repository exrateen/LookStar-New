package dev.lookstar.client.event.payload.player;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.entity.Entity;

 
public final class EntityTurnEvent extends LookStarEvent {
    private final Entity entity;
    private final double xDelta;
    private final double yDelta;

    public EntityTurnEvent(Entity entity, double xDelta, double yDelta) {
        this.entity = entity;
        this.xDelta = xDelta;
        this.yDelta = yDelta;
    }

    public Entity getEntity() {
        return this.entity;
    }

    public double getXDelta() {
        return this.xDelta;
    }

    public double getYDelta() {
        return this.yDelta;
    }
}
