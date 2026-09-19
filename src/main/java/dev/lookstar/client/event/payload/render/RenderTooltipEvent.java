package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

public class RenderTooltipEvent extends LookStarEvent {
    private final GuiGraphics guiGraphics;
    private final int mouseX;
    private final int mouseY;
    private final Slot hoveredSlot;

    public RenderTooltipEvent(GuiGraphics guiGraphics, int mouseX, int mouseY, Slot hoveredSlot) {
        this.guiGraphics = guiGraphics;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.hoveredSlot = hoveredSlot;
    }

    public GuiGraphics guiGraphics() { return guiGraphics; }
    public int mouseX() { return mouseX; }
    public int mouseY() { return mouseY; }
    public Slot hoveredSlot() { return hoveredSlot; }
}
