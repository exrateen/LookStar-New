package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.inventory.Slot;

public class ContainerScreenRenderEvent extends LookStarEvent {
    private final GuiGraphics guiGraphics;
    private final int mouseX;
    private final int mouseY;
    private final float partialTick;
    private final Slot hoveredSlot;
    private final int leftPos;
    private final int topPos;
    private final int imageWidth;
    private final int imageHeight;
    private final Stage stage;

    public enum Stage {
        PRE, POST
    }

    public ContainerScreenRenderEvent(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick,
                                      Slot hoveredSlot, int leftPos, int topPos, int imageWidth, int imageHeight, Stage stage) {
        this.guiGraphics = guiGraphics;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.partialTick = partialTick;
        this.hoveredSlot = hoveredSlot;
        this.leftPos = leftPos;
        this.topPos = topPos;
        this.imageWidth = imageWidth;
        this.imageHeight = imageHeight;
        this.stage = stage;
    }

    public GuiGraphics guiGraphics() { return guiGraphics; }
    public int mouseX() { return mouseX; }
    public int mouseY() { return mouseY; }
    public float partialTick() { return partialTick; }
    public Slot hoveredSlot() { return hoveredSlot; }
    public int leftPos() { return leftPos; }
    public int topPos() { return topPos; }
    public int imageWidth() { return imageWidth; }
    public int imageHeight() { return imageHeight; }
    public Stage stage() { return stage; }
}
