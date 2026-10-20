package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.ContainerScreenHooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {

    @Unique
    @Nullable
    private Slot lookstar$hoveredSlot;

    @Inject(method = "render", at = @At("HEAD"))
    private void lookstar$onRenderStart(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        InventoryScreen screen = (InventoryScreen) (Object) this;
        this.lookstar$hoveredSlot = ContainerScreenHooks.hoveredSlot(screen, mouseX, mouseY);
        ContainerScreenHooks.renderStart(guiGraphics, screen, mouseX, mouseY, partialTick, this.lookstar$hoveredSlot);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void lookstar$onRenderTail(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ContainerScreenHooks.renderEnd(guiGraphics, (InventoryScreen) (Object) this, mouseX, mouseY, partialTick, this.lookstar$hoveredSlot);
    }
}
