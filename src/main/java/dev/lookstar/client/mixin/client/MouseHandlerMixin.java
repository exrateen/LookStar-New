package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.MouseHandlerHooks;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void onMouseButtonInject(long window, MouseButtonInfo input, int action, CallbackInfo ci) {
        MouseHandlerHooks.onButtonStart(input.button(), action, ci);
    }
}
