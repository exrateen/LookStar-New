package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;

 
public class RenderSelectionEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final float tickDelta;
    private boolean pushed = false;

    public RenderSelectionEvent(GuiGraphics graphics, float tickDelta) {
        this.graphics = graphics;
        this.tickDelta = tickDelta;
    }

    public void push() {
        this.graphics.pose().pushMatrix();
        this.pushed = true;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public float getTickDelta() {
        return this.tickDelta;
    }

    public boolean isPushed() {
        return this.pushed;
    }
}
