package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

 
public final class ContainerSlotRenderEvent extends LookStarEvent {
    private final GuiGraphics guiGraphics;
    private final Slot slot;

    public ContainerSlotRenderEvent(GuiGraphics guiGraphics, Slot slot) {
        this.guiGraphics = guiGraphics;
        this.slot = slot;
    }

    public GuiGraphics guiGraphics() {
        return guiGraphics;
    }

    public Slot slot() {
        return slot;
    }
}
