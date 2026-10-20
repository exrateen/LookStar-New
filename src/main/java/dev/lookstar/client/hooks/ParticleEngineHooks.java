package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ParticleAddEvent;
import net.minecraft.client.particle.Particle;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class ParticleEngineHooks {

    private ParticleEngineHooks() {
    }

    public static void addStart(@Nullable Particle particle, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized() || particle == null) {
            return;
        }

        ParticleAddEvent event = new ParticleAddEvent(particle);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
