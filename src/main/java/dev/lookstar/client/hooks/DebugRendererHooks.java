package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.RegisterDebugRendererEvent;
import net.minecraft.client.renderer.debug.DebugRenderer;
import org.jspecify.annotations.NonNull;

import java.util.List;

public final class DebugRendererHooks {

    private DebugRendererHooks() {
    }

    public static boolean addRenderer(@NonNull List<DebugRenderer.SimpleDebugRenderer> list, @NonNull Object renderer) {
        RegisterDebugRendererEvent event = new RegisterDebugRendererEvent(renderer);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            return false;
        }

        return list.add((DebugRenderer.SimpleDebugRenderer) renderer);
    }
}
