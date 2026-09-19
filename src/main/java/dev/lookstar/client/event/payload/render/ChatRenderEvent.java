package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;

 
public class ChatRenderEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final int mouseX;
    private final int mouseY;
    private final float partialTicks;

    public ChatRenderEvent(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        this.graphics = graphics;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.partialTicks = partialTicks;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public int getMouseX() {
        return this.mouseX;
    }

    public int getMouseY() {
        return this.mouseY;
    }

    public float getPartialTicks() {
        return this.partialTicks;
    }
}
