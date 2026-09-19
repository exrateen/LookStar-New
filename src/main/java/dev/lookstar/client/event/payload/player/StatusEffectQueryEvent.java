package dev.lookstar.client.event.payload.player;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;

 
public final class StatusEffectQueryEvent extends LookStarEvent {
    private final LivingEntity entity;
    private final Holder<MobEffect> effect;
    private boolean result;

    public StatusEffectQueryEvent(LivingEntity entity, Holder<MobEffect> effect) {
        this.entity = entity;
        this.effect = effect;
    }

    public boolean getResult() {
        return result;
    }

    public void setResult(boolean result) {
        this.result = result;
        cancel();
    }

    public LivingEntity getEntity() {
        return this.entity;
    }

    public Holder<MobEffect> getEffect() {
        return this.effect;
    }
}
