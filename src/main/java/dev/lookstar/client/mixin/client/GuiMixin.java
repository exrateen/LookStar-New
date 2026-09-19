package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.*;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(Gui.class)
public class GuiMixin {

    @Unique
    private RenderSelectionEvent lookStar$selectionEvent;

    @Inject(at = @At("TAIL"), method = "render")
    private void onRender(GuiGraphics context, DeltaTracker deltaTracker, CallbackInfo ci) {
        float tickDelta = deltaTracker.getGameTimeDeltaPartialTick(false);
        if (LookStarClient.getInstance().getEventBus() != null) {
            context.pose().pushMatrix();
            HudRenderEvent event = new HudRenderEvent(context, tickDelta, context.guiWidth(), context.guiHeight());
            LookStarClient.getInstance().getEventBus().post(event);
            context.pose().popMatrix();
        }
    }

    @Inject(method = "renderItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1))
    private void beforeSelection(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (LookStarClient.getInstance().getEventBus() != null) {
            lookStar$selectionEvent = new RenderSelectionEvent(graphics, delta.getGameTimeDeltaPartialTick(false));
            LookStarClient.getInstance().getEventBus().post(lookStar$selectionEvent);
        }
    }

    @Inject(method = "renderItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V", ordinal = 1, shift = At.Shift.AFTER))
    private void afterSelection(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        if (lookStar$selectionEvent != null) {
            if (lookStar$selectionEvent.isPushed()) {
                graphics.pose().popMatrix();
            }
            lookStar$selectionEvent = null;
        }
    }

    @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
    private void onRenderHotbar(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (LookStarClient.isInitialized() && LookStarClient.getInstance().getEventBus() != null) {
            HotbarRenderEvent event = new HotbarRenderEvent(guiGraphics);
            LookStarClient.getInstance().getEventBus().post(event);
            if (event.isCancelled()) {
                ci.cancel();
            }
        }
    }

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void lookstar$renderEffects(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {

        if (!LookStarClient.isInitialized() || LookStarClient.getInstance().getEventBus() == null) {
            return;
        }

        RenderEffectsEvent event = new RenderEffectsEvent(guiGraphics, deltaTracker);
        LookStarClient.getInstance().getEventBus().post(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void lookstar$cancelCrosshair(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        RenderCrosshairEvent event = new RenderCrosshairEvent();
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @ModifyVariable(method = "renderAirBubbles", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int lookstar$modifyAirHeight(int originalY) {
        if (!LookStarClient.isInitialized()) {
            return originalY;
        }

        RenderAirEvent event = new RenderAirEvent(originalY);
        LookStarClient.getInstance().getEventBus().post(event);

        return event.getY();
    }
}

