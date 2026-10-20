package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ScreenOverlayEvent;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class ScreenEffectRendererHooks {

    private ScreenEffectRendererHooks() {
    }

    public static void renderScreenEffectStart(@NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ScreenOverlayEvent event = new ScreenOverlayEvent();
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
