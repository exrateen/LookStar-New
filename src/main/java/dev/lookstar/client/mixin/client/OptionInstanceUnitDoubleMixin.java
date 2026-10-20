package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.OptionInstanceUnitDoubleHooks;
import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(OptionInstance.UnitDouble.class)
public abstract class OptionInstanceUnitDoubleMixin {

    @Inject(method = "validateValue(Ljava/lang/Double;)Ljava/util/Optional;", at = @At("RETURN"), cancellable = true)
    private void unlimitValidateValues(Double value, CallbackInfoReturnable<Optional<Double>> cir) {
        OptionInstanceUnitDoubleHooks.validateValueEnd(value, cir);
    }
}
