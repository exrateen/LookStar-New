package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.TitleScreenHooks;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public class TitleScreenMixin {

    @Inject(at = @At("HEAD"), method = "init", cancellable = true)
    private void onInit(CallbackInfo ci) {
        TitleScreenHooks.initStart(ci);
    }
}
