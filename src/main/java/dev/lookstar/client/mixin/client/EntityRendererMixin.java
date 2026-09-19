package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.EntityNameTagEvent;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void onUpdateRenderState(T entity, S state, float tickProgress, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new EntityNameTagEvent(entity, state, tickProgress));
    }
}
