package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.RenderTabEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void lstar$beforeRenderTab(GuiGraphics guiGraphics, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) return;

        RenderTabEvent event = new RenderTabEvent(guiGraphics.pose(), RenderTabEvent.Stage.BEFORE);
        LookStarClient.getInstance().getEventBus().post(event);


        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void lstar$afterRenderTab(GuiGraphics guiGraphics, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) return;

        RenderTabEvent event = new RenderTabEvent(guiGraphics.pose(), RenderTabEvent.Stage.AFTER);
        LookStarClient.getInstance().getEventBus().post(event);
    }
}