package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

 
public final class EntityNameTagEvent extends LookStarEvent {
    private final Entity entity;
    private final EntityRenderState state;
    private final float tickProgress;

    public EntityNameTagEvent(Entity entity, EntityRenderState state, float tickProgress) {
        this.entity = entity;
        this.state = state;
        this.tickProgress = tickProgress;
    }

    public Entity getEntity() {
        return this.entity;
    }

    public EntityRenderState getState() {
        return this.state;
    }

    public float getTickProgress() {
        return this.tickProgress;
    }
}
