package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.DayTimeUpdateEvent;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class ClientLevelDataHooks {

    private ClientLevelDataHooks() {
    }

    public static void setDayTimeStart(long time, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        DayTimeUpdateEvent event = new DayTimeUpdateEvent(time);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
