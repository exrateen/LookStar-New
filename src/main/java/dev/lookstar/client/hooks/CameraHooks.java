package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.CameraSetupEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class CameraHooks {

    private CameraHooks() {
    }

    public interface RotationApplier {
        void apply(float yaw, float pitch);
    }

    public static void setupEnd(
            @NonNull Level area,
            @Nullable Entity focusedEntity,
            boolean thirdPerson,
            boolean inverseView,
            float tickProgress,
            @NonNull RotationApplier rotationApplier
    ) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        CameraSetupEvent event = new CameraSetupEvent(area, focusedEntity, thirdPerson, inverseView, tickProgress);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isRotationOverridden()) {
            rotationApplier.apply(event.getYaw(), event.getPitch());
        }
    }
}
