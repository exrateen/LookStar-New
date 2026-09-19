package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.entity.Entity;

public class EntityGlowEvent extends LookStarEvent {
    private final Entity entity;

    public EntityGlowEvent(Entity entity) {
        this.entity = entity;
    }

    public Entity getEntity() {
        return this.entity;
    }
}
