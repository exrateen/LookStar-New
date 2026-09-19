package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

 
public class RenderItemUnderEvent extends LookStarEvent {

    private final GuiGraphics guiGraphics;
    private final ItemStack itemStack;
    private final int x;
    private final int y;
    private final Phase phase;
    public RenderItemUnderEvent(GuiGraphics guiGraphics, ItemStack itemStack, int x, int y, Phase phase) {
        this.guiGraphics = guiGraphics;
        this.itemStack = itemStack;
        this.x = x;
        this.y = y;
        this.phase = phase;
    }

    public GuiGraphics getGuiGraphics() {
        return this.guiGraphics;
    }

    public ItemStack getItemStack() {
        return this.itemStack;
    }

    public int getX() {
        return this.x;
    }

    public int getY() {
        return this.y;
    }

    public Phase getPhase() {
        return this.phase;
    }

    public enum Phase {
        PRE, POST
    }
}
