package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.DebugRendererHooks;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

@Mixin(DebugRenderer.class)
public class DebugRendererMixin {

    @Redirect(method = "refreshRendererList", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean onAddRenderer(List<DebugRenderer.SimpleDebugRenderer> list, Object renderer) {
        return DebugRendererHooks.addRenderer(list, renderer);
    }
}
