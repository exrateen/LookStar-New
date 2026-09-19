package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;

 
public class RenderEffectsEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final DeltaTracker delta;

    public RenderEffectsEvent(GuiGraphics graphics, DeltaTracker delta) {
        this.graphics = graphics;
        this.delta = delta;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public DeltaTracker getDelta() {
        return this.delta;
    }
}
