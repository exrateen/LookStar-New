package dev.lookstar.client.hooks;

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
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class LivingEntityHooks {

    private LivingEntityHooks() {
    }

    public static void hasEffectStart(@NonNull LivingEntity entity, @Nullable Holder<MobEffect> effect, @NonNull CallbackInfoReturnable<Boolean> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        StatusEffectQueryEvent event = new StatusEffectQueryEvent(entity, effect);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(event.getResult());
        }
    }

    public static void currentSwingDuration(@NonNull LivingEntity entity, @NonNull CallbackInfoReturnable<Integer> cir) {
        Minecraft client = Minecraft.getInstance();

        if (entity != client.player) {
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
                MobEffectInstance fatigue = entity.getEffect(MobEffects.MINING_FATIGUE);

                if (fatigue != null) {
                    baseDuration = 6 + (1 + fatigue.getAmplifier()) * 2;
                } else {
                    baseDuration = 6;
                }
            }

            cir.setReturnValue(Math.max(1, Math.round((float) baseDuration * modifier)));
        }
    }
}
