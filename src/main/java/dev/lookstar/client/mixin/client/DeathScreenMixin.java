package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.DeathScreenHooks;
import net.minecraft.client.gui.screens.DeathScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin {

    @Inject(method = "init", at = @At("HEAD"), cancellable = true)
    private void lookstar$interceptDeath(CallbackInfo ci) {
        DeathScreenHooks.initStart(ci);
    }
}
