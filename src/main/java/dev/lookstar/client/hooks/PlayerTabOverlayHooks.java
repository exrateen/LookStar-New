package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.RenderTabEvent;
import net.minecraft.client.gui.GuiGraphics;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class PlayerTabOverlayHooks {

    private PlayerTabOverlayHooks() {
    }

    public static void renderStart(@Nullable GuiGraphics guiGraphics, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized() || guiGraphics == null) {
            return;
        }

        RenderTabEvent event = new RenderTabEvent(guiGraphics.pose(), RenderTabEvent.Stage.BEFORE);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static void renderEnd(@Nullable GuiGraphics guiGraphics) {
        if (!LookStarClient.isInitialized() || guiGraphics == null) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new RenderTabEvent(guiGraphics.pose(), RenderTabEvent.Stage.AFTER));
    }
}
