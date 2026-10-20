package dev.lookstar.client.mixin.common;

import dev.lookstar.client.hooks.EnvironmentAttributeSystemHooks;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnvironmentAttributeSystem.class)
public class EnvironmentAttributeSystemMixin {

    @Inject(method = "getDimensionValue", at = @At("HEAD"), cancellable = true)
    private <T> void onGetDimensionValue(EnvironmentAttribute<T> attribute, CallbackInfoReturnable<T> cir) {
        EnvironmentAttributeSystemHooks.getDimensionValueStart(attribute, cir);
    }

    @Inject(method = "getValue", at = @At("HEAD"), cancellable = true)
    private <T> void onGetValue(EnvironmentAttribute<T> attribute, Vec3 pos, SpatialAttributeInterpolator interpolator, CallbackInfoReturnable<T> cir) {
        EnvironmentAttributeSystemHooks.getValueStart(attribute, pos, interpolator, cir);
    }
}
