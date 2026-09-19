package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.platform.Window;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.WindowTitleEvent;
import dev.lookstar.client.util.dwm.DarkWindowUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(Window.class)
public class WindowMixin {

    @Inject(method = "setTitle", at = @At("HEAD"), cancellable = true)
    private void onSetTitle(String title, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        WindowTitleEvent event = new WindowTitleEvent(title);
        LookStarClient.getInstance().getEventBus().post(event);

        if (!title.equals(event.getTitle())) {
            ((Window) (Object) this).setTitle(event.getTitle());
            ci.cancel();
        }
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void lookstar$applyDarkWindow(CallbackInfo ci) {
        Window window = (Window) (Object) this;
        DarkWindowUtil.applyDarkMode(window);
    }
}
