package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.PlayerTabOverlayHooks;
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
        PlayerTabOverlayHooks.renderStart(guiGraphics, ci);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void lstar$afterRenderTab(GuiGraphics guiGraphics, int width, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
        PlayerTabOverlayHooks.renderEnd(guiGraphics);
    }
}
