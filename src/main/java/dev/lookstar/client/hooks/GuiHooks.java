package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.event.payload.render.HotbarRenderEvent;
import dev.lookstar.client.event.payload.render.RenderAirEvent;
import dev.lookstar.client.event.payload.render.RenderCrosshairEvent;
import dev.lookstar.client.event.payload.render.RenderEffectsEvent;
import dev.lookstar.client.event.payload.render.RenderSelectionEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class GuiHooks {

    @Nullable
    private static RenderSelectionEvent selectionEvent;

    private GuiHooks() {
    }

    public static void renderEnd(@NonNull GuiGraphics guiGraphics, @NonNull DeltaTracker deltaTracker) {
        float tickDelta = deltaTracker.getGameTimeDeltaPartialTick(false);
        guiGraphics.pose().pushMatrix();
        HudRenderEvent event = new HudRenderEvent(guiGraphics, tickDelta, guiGraphics.guiWidth(), guiGraphics.guiHeight());
        LookStarClient.getInstance().getEventBus().post(event);
        guiGraphics.pose().popMatrix();
    }

    public static void selectionBefore(@NonNull GuiGraphics guiGraphics, @NonNull DeltaTracker deltaTracker) {
        selectionEvent = new RenderSelectionEvent(guiGraphics, deltaTracker.getGameTimeDeltaPartialTick(false));
        LookStarClient.getInstance().getEventBus().post(selectionEvent);
    }

    public static void selectionAfter(@NonNull GuiGraphics guiGraphics) {
        if (selectionEvent != null) {
            if (selectionEvent.isPushed()) {
                guiGraphics.pose().popMatrix();
            }
            selectionEvent = null;
        }
    }

    public static void hotbarStart(@NonNull GuiGraphics guiGraphics, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        HotbarRenderEvent event = new HotbarRenderEvent(guiGraphics);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static void effectsStart(@NonNull GuiGraphics guiGraphics, @NonNull DeltaTracker deltaTracker, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        RenderEffectsEvent event = new RenderEffectsEvent(guiGraphics, deltaTracker);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static void crosshairStart(@NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        RenderCrosshairEvent event = new RenderCrosshairEvent();
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static int airBubbles(int originalY) {
        if (!LookStarClient.isInitialized()) {
            return originalY;
        }

        RenderAirEvent event = new RenderAirEvent(originalY);
        LookStarClient.getInstance().getEventBus().post(event);
        return event.getY();
    }
}
