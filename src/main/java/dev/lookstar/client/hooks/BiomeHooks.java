package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.BiomePrecipitationEvent;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class BiomeHooks {

    private BiomeHooks() {
    }

    public static void getPrecipitationAtStart(boolean sameThread, CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (!sameThread || !LookStarClient.isInitialized()) {
            return;
        }

        BiomePrecipitationEvent event = new BiomePrecipitationEvent();
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(event.getPrecipitation());
        }
    }
}
