package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;

public class RenderChatEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final boolean chatOpen;
    private float offsetY; // Модуль установит это значение

    public RenderChatEvent(GuiGraphics graphics, boolean chatOpen) {
        this.graphics = graphics;
        this.chatOpen = chatOpen;
        this.offsetY = 0.0F;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public boolean isChatOpen() {
        return this.chatOpen;
    }

    public float getOffsetY() {
        return this.offsetY;
    }

    public void setOffsetY(final float offsetY) {
        this.offsetY = offsetY;
    }
}
