package dev.lookstar.client.mixin.common;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.FogEvent;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeSystem.class)
public class EnvironmentAttributeSystemMixin {

    @Unique
    @SuppressWarnings("unchecked")
    private static <T> T cast(Object value) {
        return (T) value;
    }

    @Inject(
            method = "getDimensionValue",
            at = @At("HEAD"),
            cancellable = true
    )
    private <T> void onGetDimensionValue(
            EnvironmentAttribute<T> attribute,
            CallbackInfoReturnable<T> cir
    ) {

        FogEvent event = new FogEvent(attribute, null, null);

        LookStarClient.getInstance()
                .getEventBus()
                .post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(cast(event.getValue()));
        }
    }

    @Inject(
            method = "getValue",
            at = @At("HEAD"),
            cancellable = true
    )
    private <T> void onGetValue(
            EnvironmentAttribute<T> attribute,
            Vec3 pos,
            SpatialAttributeInterpolator interpolator,
            CallbackInfoReturnable<T> cir
    ) {

        FogEvent event =
                new FogEvent(attribute, pos, interpolator);

        LookStarClient.getInstance()
                .getEventBus()
                .post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(cast(event.getValue()));
        }
    }
}
