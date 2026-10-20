package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.FogEvent;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.SpatialAttributeInterpolator;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@SuppressWarnings("unchecked")
public final class EnvironmentAttributeSystemHooks {

    private EnvironmentAttributeSystemHooks() {
    }

    private static <T> T cast(@Nullable Object value) {
        return (T) value;
    }

    public static <T> void getDimensionValueStart(@NonNull EnvironmentAttribute<T> attribute, @NonNull CallbackInfoReturnable<T> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        FogEvent event = new FogEvent(attribute, null, null);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(cast(event.getValue()));
        }
    }

    public static <T> void getValueStart(
            @NonNull EnvironmentAttribute<T> attribute,
            @Nullable Vec3 pos,
            @Nullable SpatialAttributeInterpolator interpolator,
            @NonNull CallbackInfoReturnable<T> cir
    ) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        FogEvent event = new FogEvent(attribute, pos, interpolator);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(cast(event.getValue()));
        }
    }
}
