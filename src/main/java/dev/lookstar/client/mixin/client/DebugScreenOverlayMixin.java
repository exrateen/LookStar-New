package dev.lookstar.client.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import dev.lookstar.client.hooks.DebugScreenOverlayHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(DebugScreenOverlay.class)
public class DebugScreenOverlayMixin {

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;renderLines(Lnet/minecraft/client/gui/GuiGraphics;Ljava/util/List;Z)V", ordinal = 0))
    private void onRender(GuiGraphics guiGraphics, CallbackInfo ci, @Local(ordinal = 0) List<String> list, @Local(ordinal = 1) List<String> list2) {
        DebugScreenOverlayHooks.renderLines(list, list2);
    }
}
