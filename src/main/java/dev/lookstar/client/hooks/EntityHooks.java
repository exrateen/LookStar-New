package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.player.EntityCollisionEvent;
import dev.lookstar.client.event.payload.player.EntityTurnEvent;
import dev.lookstar.client.event.payload.render.EntityGlowEvent;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class EntityHooks {

    private EntityHooks() {
    }

    public static void canCollideWithStart(@NonNull Entity entity, @Nullable Entity other, @NonNull CallbackInfoReturnable<Boolean> cir) {
        if (!LookStarClient.isInitialized() || other == null) {
            return;
        }

        EntityCollisionEvent event = new EntityCollisionEvent(entity, other);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }

    public static void turnStart(@NonNull Entity entity, double xDelta, double yDelta, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        EntityTurnEvent event = new EntityTurnEvent(entity, xDelta, yDelta);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static void isCurrentlyGlowingStart(@NonNull Entity entity, @NonNull CallbackInfoReturnable<Boolean> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        EntityGlowEvent event = new EntityGlowEvent(entity);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }
}
