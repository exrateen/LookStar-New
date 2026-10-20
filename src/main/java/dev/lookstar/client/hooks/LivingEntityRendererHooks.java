package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.LivingEntitySubmitEvent;
import dev.lookstar.client.event.payload.render.LivingRenderStateEvent;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class LivingEntityRendererHooks {

    @Nullable
    private static LivingEntity currentEntity;

    private LivingEntityRendererHooks() {
    }

    public static void extractRenderStateEnd(@Nullable LivingEntity entity, @NonNull LivingEntityRenderState state, float tickDelta) {
        currentEntity = entity;

        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new LivingRenderStateEvent(entity, state, tickDelta));
    }

    public static void submitStart(@NonNull LivingEntityRenderState state) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LivingEntitySubmitEvent event = new LivingEntitySubmitEvent(currentEntity, state);
        LookStarClient.getInstance().getEventBus().post(event);
    }
}
