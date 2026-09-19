package dev.lookstar.client.mixin.common;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.player.StatusEffectQueryEvent;
import dev.lookstar.client.event.payload.render.item.CurrentSwingDurationEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @Unique
    private final Minecraft client = Minecraft.getInstance();

    @Shadow
    public abstract boolean hasEffect(Holder<MobEffect> effect);

    @Shadow
    @Nullable
    public abstract MobEffectInstance getEffect(Holder<MobEffect> effect);

    @Inject(method = "hasEffect", at = @At("HEAD"), cancellable = true)
    private void onHasStatusEffect(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        StatusEffectQueryEvent event = new StatusEffectQueryEvent((LivingEntity) (Object) this, effect);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(event.getResult());
        }
    }

    @SuppressWarnings("ConstantConditions")
    @Inject(method = "getCurrentSwingDuration", at = @At("HEAD"), cancellable = true)
    private void swingProgressHook(CallbackInfoReturnable<Integer> cir) {
        if ((Object) this != client.player) {
            return;
        }

        CurrentSwingDurationEvent event = new CurrentSwingDurationEvent(1.0f);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.getAnimation() != 1.0f) {
            float modifier = event.getAnimation();
            int baseDuration;

            if (MobEffectUtil.hasDigSpeed(client.player)) {
                baseDuration = 6 - (1 + MobEffectUtil.getDigSpeedAmplification(client.player));
            } else {
                MobEffectInstance fatigue = this.getEffect(MobEffects.MINING_FATIGUE);
                if (fatigue != null) {
                    baseDuration = 6 + (1 + fatigue.getAmplifier()) * 2;
                } else {
                    baseDuration = 6;
                }
            }

            int finalDuration = Math.max(1, Math.round((float) baseDuration * modifier));
            cir.setReturnValue(finalDuration);
        }
    }
}
