package dev.lookstar.client.hooks;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.module.impl.visual.ItemReplacerModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class ItemStackRenderStateHooks {

    private ItemStackRenderStateHooks() {
    }

    public static void submitStart(
            @NonNull ItemStackRenderState state,
            @NonNull PoseStack poseStack,
            @NonNull SubmitNodeCollector buffer,
            int light,
            int overlay,
            int color,
            @NonNull CallbackInfo ci
    ) {
        if (ItemReplacerModule.renderPending(state, poseStack, buffer, light, overlay)) {
            ci.cancel();
        }
    }
}
