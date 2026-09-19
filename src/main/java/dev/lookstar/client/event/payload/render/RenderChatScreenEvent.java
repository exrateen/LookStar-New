package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;

 
public class RenderChatScreenEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final float partialTicks;
    private float offsetY;
    private boolean shouldClose;

    public RenderChatScreenEvent(GuiGraphics graphics, float partialTicks) {
        this.graphics = graphics;
        this.partialTicks = partialTicks;
        this.offsetY = 0.0F;
        this.shouldClose = false;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public float getPartialTicks() {
        return this.partialTicks;
    }

    public float getOffsetY() {
        return this.offsetY;
    }

    public void setOffsetY(final float offsetY) {
        this.offsetY = offsetY;
    }

    public boolean isShouldClose() {
        return this.shouldClose;
    }

    public void setShouldClose(final boolean shouldClose) {
        this.shouldClose = shouldClose;
    }
}
