package dev.lookstar.client.event.payload.player;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.entity.Entity;

 
public class EntityCollisionEvent extends LookStarEvent {
    private final Entity entity;
    private final Entity collidedWith;

    public EntityCollisionEvent(Entity entity, Entity collidedWith) {
        this.entity = entity;
        this.collidedWith = collidedWith;
    }

    public Entity getEntity() {
        return this.entity;
    }

    public Entity getCollidedWith() {
        return this.collidedWith;
    }
}
