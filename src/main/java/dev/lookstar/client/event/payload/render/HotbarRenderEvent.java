package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;

 
public final class HotbarRenderEvent extends LookStarEvent {
    private final GuiGraphics guiGraphics;

    public HotbarRenderEvent(GuiGraphics guiGraphics) {
        this.guiGraphics = guiGraphics;
    }

    public GuiGraphics getGuiGraphics() {
        return this.guiGraphics;
    }
}
