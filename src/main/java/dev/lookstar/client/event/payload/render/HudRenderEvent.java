package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;

 
public class HudRenderEvent extends LookStarEvent {
    private final GuiGraphics context;
    private final float tickDelta;
    private final int width;
    private final int height;

    public HudRenderEvent(final GuiGraphics context, final float tickDelta, final int width, final int height) {
        this.context = context;
        this.tickDelta = tickDelta;
        this.width = width;
        this.height = height;
    }

    public GuiGraphics getContext() {
        return this.context;
    }

    public float getTickDelta() {
        return this.tickDelta;
    }

    public int getWidth() {
        return this.width;
    }

    public int getHeight() {
        return this.height;
    }
}
