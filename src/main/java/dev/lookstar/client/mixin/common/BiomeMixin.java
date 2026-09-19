package dev.lookstar.client.mixin.common;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.game.BiomePrecipitationEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(Biome.class)
public class BiomeMixin {
    @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
    private void onGetPrecipitation(CallbackInfoReturnable<Biome.Precipitation> cir) {
        if (!Minecraft.getInstance().isSameThread()) {
            return;
        }

        if (!LookStarClient.isInitialized()) {
            return;
        }

        BiomePrecipitationEvent event = new BiomePrecipitationEvent();
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(event.getPrecipitation());
        }
    }
}
