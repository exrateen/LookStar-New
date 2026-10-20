package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.sounds.SoundPlayEvent;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class SoundEngineHooks {

    private SoundEngineHooks() {
    }

    public static void playStart(@Nullable SoundInstance soundInstance, @NonNull CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (!LookStarClient.isInitialized() || soundInstance == null) {
            return;
        }

        SoundPlayEvent event = new SoundPlayEvent(soundInstance);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
            cir.cancel();
        }
    }
}
