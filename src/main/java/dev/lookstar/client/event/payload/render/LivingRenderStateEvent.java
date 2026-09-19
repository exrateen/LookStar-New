package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;

 
public final class LivingRenderStateEvent extends LookStarEvent {
    private final LivingEntity entity;
    private final LivingEntityRenderState state;
    private final float tickDelta;

    public LivingRenderStateEvent(LivingEntity entity, LivingEntityRenderState state, float tickDelta) {
        this.entity = entity;
        this.state = state;
        this.tickDelta = tickDelta;
    }

    public LivingEntity getEntity() {
        return this.entity;
    }

    public LivingEntityRenderState getState() {
        return this.state;
    }

    public float getTickDelta() {
        return this.tickDelta;
    }
}
