package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.RainLevelEvent;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class LevelHooks {

    private LevelHooks() {
    }

    public static void getRainLevelStart(float delta, boolean clientSide, @NonNull CallbackInfoReturnable<Float> cir) {
        if (!clientSide || !LookStarClient.isInitialized()) {
            return;
        }

        RainLevelEvent event = new RainLevelEvent(delta);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(event.getRainLevel());
        }
    }
}
