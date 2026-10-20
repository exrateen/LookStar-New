package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.LightColorEvent;
import org.joml.Vector3f;
import org.jspecify.annotations.NonNull;

public final class LightTextureHooks {

    private LightTextureHooks() {
    }

    @NonNull
    public static Vector3f fromRGB24(int skyColorRGB, @NonNull Vector3f fallback) {
        if (!LookStarClient.isInitialized()) {
            return fallback;
        }

        LightColorEvent event = new LightColorEvent(skyColorRGB);
        LookStarClient.getInstance().getEventBus().post(event);

        Vector3f color = event.getColor();

        if (color == null) {
            return fallback;
        }

        return color;
    }
}
