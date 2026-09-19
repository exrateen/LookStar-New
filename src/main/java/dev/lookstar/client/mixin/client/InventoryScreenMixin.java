package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ContainerScreenRenderEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {

    @Unique
    private Slot lookstar$hoveredSlot;

    @Inject(method = "render", at = @At("HEAD"))
    private void lookstar$onRenderStart(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        this.lookstar$hoveredSlot = null;
        for (Slot slot : screen.getMenu().slots) {
            if (isPointOverSlot(slot, mouseX, mouseY, screen.leftPos, screen.topPos)) {
                this.lookstar$hoveredSlot = slot;
                break;
            }
        }
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getEventBus().post(new ContainerScreenRenderEvent(guiGraphics, mouseX, mouseY, partialTick, lookstar$hoveredSlot, screen.leftPos, screen.topPos, screen.imageWidth, screen.imageHeight, ContainerScreenRenderEvent.Stage.PRE));
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void lookstar$onRenderTail(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (LookStarClient.isInitialized()) {
            AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
            LookStarClient.getInstance().getEventBus().post(new ContainerScreenRenderEvent(guiGraphics, mouseX, mouseY, partialTick, lookstar$hoveredSlot, screen.leftPos, screen.topPos, screen.imageWidth, screen.imageHeight, ContainerScreenRenderEvent.Stage.POST));
        }
    }

    @Unique
    private boolean isPointOverSlot(Slot slot, int mouseX, int mouseY, int leftPos, int topPos) {
        return mouseX >= slot.x + leftPos - 1 && mouseX < slot.x + leftPos + 17 && mouseY >= slot.y + topPos - 1 && mouseY < slot.y + topPos + 17;
    }
}
