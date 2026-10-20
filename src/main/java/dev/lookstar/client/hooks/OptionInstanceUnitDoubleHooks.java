package dev.lookstar.client.hooks;

import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

public final class OptionInstanceUnitDoubleHooks {

    private OptionInstanceUnitDoubleHooks() {
    }

    public static void validateValueEnd(double value, @NonNull CallbackInfoReturnable<Optional<Double>> cir) {
        cir.setReturnValue(Optional.of(value));
    }
}
