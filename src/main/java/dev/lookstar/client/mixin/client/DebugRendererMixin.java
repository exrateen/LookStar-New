package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.RegisterDebugRendererEvent;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

 
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {

    @Redirect(method = "refreshRendererList", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean onAddRenderer(List<DebugRenderer.SimpleDebugRenderer> list, Object renderer) {
        RegisterDebugRendererEvent event = new RegisterDebugRendererEvent(renderer);
        LookStarClient.getInstance().getEventBus().post(event);
        if (event.isCancelled()) {
            return false;
        }

        return list.add((DebugRenderer.SimpleDebugRenderer) renderer);
    }
}