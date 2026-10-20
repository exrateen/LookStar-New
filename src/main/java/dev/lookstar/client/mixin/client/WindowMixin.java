package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.platform.Window;
import dev.lookstar.client.hooks.WindowHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public class WindowMixin {

    @Inject(method = "setTitle", at = @At("HEAD"), cancellable = true)
    private void onSetTitle(String title, CallbackInfo ci) {
        WindowHooks.setTitleStart((Window) (Object) this, title, ci);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void lookstar$applyDarkWindow(CallbackInfo ci) {
        WindowHooks.constructorEnd((Window) (Object) this);
    }
}
