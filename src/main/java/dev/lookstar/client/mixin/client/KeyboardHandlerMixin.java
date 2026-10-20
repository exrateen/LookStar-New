package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.KeyboardHandlerHooks;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
public class KeyboardHandlerMixin {

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void onKeyInject(long window, int action, KeyEvent input, CallbackInfo ci) {
        KeyboardHandlerHooks.keyPressStart(input, action, ci);
    }
}
