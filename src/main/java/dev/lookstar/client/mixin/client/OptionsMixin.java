package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.GammaEvent;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(Options.class)
public abstract class OptionsMixin {

    @Unique
    private static boolean lookstar$updatingGamma;
    @Shadow
    @Final
    private OptionInstance<Double> gamma;

    @Inject(method = "gamma", at = @At("RETURN"))
    private void hookGamma(CallbackInfoReturnable<OptionInstance<Double>> cir) {

        if (lookstar$updatingGamma) {
            return;
        }

        if (gamma == null) {
            return;
        }

        double baseGamma = gamma.get();

        GammaEvent event = new GammaEvent(baseGamma);

        LookStarClient.getInstance().getEventBus().post(event);

        double targetGamma = event.getGammaValue();

        if (baseGamma == targetGamma) {
            return;
        }

        lookstar$updatingGamma = true;

        gamma.set(targetGamma);

        lookstar$updatingGamma = false;
    }
}