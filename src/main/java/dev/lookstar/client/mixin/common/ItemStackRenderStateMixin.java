package dev.lookstar.client.mixin.common;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.module.impl.visual.ItemReplacerModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(ItemStackRenderState.class)
public class ItemStackRenderStateMixin {

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void lookstar$itemReplacerRender(PoseStack poseStack, SubmitNodeCollector buffer, int light, int overlay, int color, CallbackInfo ci) {
        if (ItemReplacerModule.renderPending((ItemStackRenderState)(Object)this, poseStack, buffer, light, overlay)) {
            ci.cancel();
        }
    }
}
