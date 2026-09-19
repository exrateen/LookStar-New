package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;

 
public final class LivingEntitySubmitEvent extends LookStarEvent {
    private final LivingEntity entity;
    private final LivingEntityRenderState state;

    public LivingEntitySubmitEvent(LivingEntity entity, LivingEntityRenderState state) {
        this.entity = entity;
        this.state = state;
    }

    public LivingEntity getEntity() {
        return this.entity;
    }

    public LivingEntityRenderState getState() {
        return this.state;
    }
}
