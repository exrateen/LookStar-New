package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.DebugScreenEvent;
import org.jspecify.annotations.NonNull;

import java.util.List;

public final class DebugScreenOverlayHooks {

    private DebugScreenOverlayHooks() {
    }

    public static void renderLines(@NonNull List<String> left, @NonNull List<String> right) {
        LookStarClient.getInstance().getEventBus().post(new DebugScreenEvent(left, right));
    }
}
