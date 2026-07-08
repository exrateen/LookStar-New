package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ContainerSlotRenderEvent;
import dev.lookstar.client.event.payload.render.HandledScreenEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Shadow
    @Nullable
    protected Slot hoveredSlot;

    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void onRenderSlot(GuiGraphics guiGraphics, Slot slot, int i, int j, CallbackInfo ci) {
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getEventBus().post(new ContainerSlotRenderEvent(guiGraphics, slot));
        }
    }

    @Inject(method = "containerTick", at = @At("HEAD"))
    private void onContainerTick(CallbackInfo ci) {
        if (LookStarClient.isInitialized()) {
            LookStarClient.getInstance().getEventBus().post(
                    new HandledScreenEvent(hoveredSlot)
            );
        }
    }
}
