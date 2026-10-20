package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.GuiHooks;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {

    @Inject(at = @At("TAIL"), method = "render")
    private void onRender(GuiGraphics context, DeltaTracker deltaTracker, CallbackInfo ci) {
        GuiHooks.renderEnd(context, deltaTracker);
    }

    @Inject(method = "renderItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1))
    private void beforeSelection(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        GuiHooks.selectionBefore(graphics, delta);
    }

    @Inject(method = "renderItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1, shift = At.Shift.AFTER))
    private void afterSelection(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        GuiHooks.selectionAfter(graphics);
    }

    @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
    private void onRenderHotbar(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        GuiHooks.hotbarStart(guiGraphics, ci);
    }

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void lookstar$renderEffects(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        GuiHooks.effectsStart(guiGraphics, deltaTracker, ci);
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void lookstar$cancelCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        GuiHooks.crosshairStart(ci);
    }

    @ModifyVariable(method = "renderAirBubbles", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int lookstar$modifyAirHeight(int originalY) {
        return GuiHooks.airBubbles(originalY);
    }
}
