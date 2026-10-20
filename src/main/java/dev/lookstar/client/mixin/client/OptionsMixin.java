package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.OptionsHooks;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Options.class)
public abstract class OptionsMixin {

    @Shadow
    @Final
    private OptionInstance<Double> gamma;

    @Inject(method = "gamma", at = @At("RETURN"))
    private void hookGamma(CallbackInfoReturnable<OptionInstance<Double>> cir) {
        OptionsHooks.gammaEnd(this.gamma);
    }
}
