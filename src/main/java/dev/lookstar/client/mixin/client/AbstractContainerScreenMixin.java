package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ContainerScreenRenderEvent;
import dev.lookstar.client.event.payload.render.ContainerSlotRenderEvent;
import dev.lookstar.client.event.payload.render.HandledScreenEvent;
import dev.lookstar.client.event.payload.render.RenderTooltipEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

 
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Shadow
    @Nullable
    protected Slot hoveredSlot;

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    protected int imageWidth;

    @Shadow
    protected int imageHeight;

    @Unique
    private Slot lookstar$hoveredSlot;

    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void onRenderSlot(GuiGraphics guiGraphics, Slot slot, int i, int j, CallbackInfo ci) {
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getEventBus().post(new ContainerSlotRenderEvent(guiGraphics, slot));
        }
    }

    @Inject(method = "containerTick", at = @At("HEAD"))
    private void onContainerTick(CallbackInfo ci) {
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getEventBus().post(new HandledScreenEvent(hoveredSlot));
        }
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderStart(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        this.lookstar$hoveredSlot = null;
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        for (Slot slot : screen.getMenu().slots) {
            if (isPointOverSlot(slot, mouseX, mouseY)) {
                this.lookstar$hoveredSlot = slot;
                break;
            }
        }
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getEventBus().post(new ContainerScreenRenderEvent(
                    guiGraphics, mouseX, mouseY, partialTick, lookstar$hoveredSlot,
                    leftPos, topPos, imageWidth, imageHeight, ContainerScreenRenderEvent.Stage.PRE));
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderTail(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getEventBus().post(new ContainerScreenRenderEvent(
                    guiGraphics, mouseX, mouseY, partialTick, hoveredSlot,
                    leftPos, topPos, imageWidth, imageHeight, ContainerScreenRenderEvent.Stage.POST));
        }
    }

    @Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true)
    private void onRenderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (LookStarClient.isInitialized()) {
            RenderTooltipEvent event = new RenderTooltipEvent(guiGraphics, mouseX, mouseY, hoveredSlot);
            LookStarClient.getInstance().getEventBus().post(event);
            if (event.isCancelled()) {
                ci.cancel();
            }
        }
    }

    @Unique
    private boolean isPointOverSlot(Slot slot, int mouseX, int mouseY) {
        return mouseX >= slot.x + leftPos - 1 && mouseX < slot.x + leftPos + 17
            && mouseY >= slot.y + topPos - 1 && mouseY < slot.y + topPos + 17;
    }
}
