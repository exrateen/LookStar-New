package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.BossBarEvent;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class BossHealthOverlayHooks {

    private BossHealthOverlayHooks() {
    }

    public static void renderStart(@NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        BossBarEvent event = new BossBarEvent();
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
