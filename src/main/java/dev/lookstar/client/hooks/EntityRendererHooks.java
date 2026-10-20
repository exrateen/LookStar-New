package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.EntityNameTagEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.jspecify.annotations.NonNull;

public final class EntityRendererHooks {

    private EntityRendererHooks() {
    }

    public static void extractRenderStateEnd(@NonNull Entity entity, @NonNull EntityRenderState state, float tickProgress) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new EntityNameTagEvent(entity, state, tickProgress));
    }
}
