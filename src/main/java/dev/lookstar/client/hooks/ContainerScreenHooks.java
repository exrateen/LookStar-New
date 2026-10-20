package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ContainerScreenRenderEvent;
import dev.lookstar.client.event.payload.render.ContainerSlotRenderEvent;
import dev.lookstar.client.event.payload.render.HandledScreenEvent;
import dev.lookstar.client.event.payload.render.RenderTooltipEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

public final class ContainerScreenHooks {

    private ContainerScreenHooks() {
    }

    @Nullable
    public static Slot hoveredSlot(@NonNull AbstractContainerScreen<?> screen, int mouseX, int mouseY) {
        for (Slot slot : screen.getMenu().slots) {
            if (isPointOverSlot(slot, mouseX, mouseY, screen.leftPos, screen.topPos)) {
                return slot;
            }
        }

        return null;
    }

    public static boolean isPointOverSlot(@NonNull Slot slot, int mouseX, int mouseY, int leftPos, int topPos) {
        return mouseX >= slot.x + leftPos - 1 && mouseX < slot.x + leftPos + 17
                && mouseY >= slot.y + topPos - 1 && mouseY < slot.y + topPos + 17;
    }

    public static void slotRenderStart(@NonNull GuiGraphics guiGraphics, @NonNull Slot slot) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new ContainerSlotRenderEvent(guiGraphics, slot));
    }

    public static void containerTickStart(@Nullable Slot hoveredSlot) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new HandledScreenEvent(hoveredSlot));
    }

    public static void renderStart(
            @NonNull GuiGraphics guiGraphics,
            @NonNull AbstractContainerScreen<?> screen,
            int mouseX,
            int mouseY,
            float partialTick,
            @Nullable Slot hoveredSlot
    ) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new ContainerScreenRenderEvent(
                guiGraphics,
                mouseX,
                mouseY,
                partialTick,
                hoveredSlot,
                screen.leftPos,
                screen.topPos,
                screen.imageWidth,
                screen.imageHeight,
                ContainerScreenRenderEvent.Stage.PRE
        ));
    }

    public static void renderEnd(
            @NonNull GuiGraphics guiGraphics,
            @NonNull AbstractContainerScreen<?> screen,
            int mouseX,
            int mouseY,
            float partialTick,
            @Nullable Slot hoveredSlot
    ) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new ContainerScreenRenderEvent(
                guiGraphics,
                mouseX,
                mouseY,
                partialTick,
                hoveredSlot,
                screen.leftPos,
                screen.topPos,
                screen.imageWidth,
                screen.imageHeight,
                ContainerScreenRenderEvent.Stage.POST
        ));
    }

    public static void tooltipStart(@NonNull GuiGraphics guiGraphics, int mouseX, int mouseY, @Nullable Slot hoveredSlot, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        RenderTooltipEvent event = new RenderTooltipEvent(guiGraphics, mouseX, mouseY, hoveredSlot);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }
}
