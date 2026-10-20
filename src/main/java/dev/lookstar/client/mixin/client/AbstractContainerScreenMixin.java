package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.ContainerScreenHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Shadow
    @Nullable
    public Slot hoveredSlot;

    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void onRenderSlot(GuiGraphics guiGraphics, Slot slot, int i, int j, CallbackInfo ci) {
        ContainerScreenHooks.slotRenderStart(guiGraphics, slot);
    }

    @Inject(method = "containerTick", at = @At("HEAD"))
    private void onContainerTick(CallbackInfo ci) {
        ContainerScreenHooks.containerTickStart(this.hoveredSlot);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void onRenderStart(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
        Slot slot = ContainerScreenHooks.hoveredSlot(screen, mouseX, mouseY);
        ContainerScreenHooks.renderStart(guiGraphics, screen, mouseX, mouseY, partialTick, slot);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void onRenderTail(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ContainerScreenHooks.renderEnd(guiGraphics, (AbstractContainerScreen<?>) (Object) this, mouseX, mouseY, partialTick, this.hoveredSlot);
    }

    @Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true)
    private void onRenderTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY, CallbackInfo ci) {
        ContainerScreenHooks.tooltipStart(guiGraphics, mouseX, mouseY, this.hoveredSlot, ci);
    }
}
