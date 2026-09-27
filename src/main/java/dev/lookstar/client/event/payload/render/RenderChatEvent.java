package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Вызывается каждый кадр перед отрисовкой чата ({@code net.minecraft.client.gui.components.ChatComponent#render}).
 * Позволяет сдвинуть весь блок чата, не отменяя ванильную отрисовку.
 */
public class RenderChatEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final int tickCount;
    private final boolean chatOpen;
    private final int width;
    private final int lineHeight;
    private final int scrollPosition;
    private float offsetX;
    private float offsetY;

    public RenderChatEvent(GuiGraphics graphics, int tickCount, boolean chatOpen, int width, int lineHeight, int scrollPosition) {
        this.graphics = graphics;
        this.tickCount = tickCount;
        this.chatOpen = chatOpen;
        this.width = width;
        this.lineHeight = lineHeight;
        this.scrollPosition = scrollPosition;
        this.offsetX = 0.0F;
        this.offsetY = 0.0F;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public int getTickCount() {
        return this.tickCount;
    }

    public boolean isChatOpen() {
        return this.chatOpen;
    }

    /**
     * Ширина чата в локальных координатах чата (до применения {@code chatScale}).
     */
    public int getWidth() {
        return this.width;
    }

    /**
     * Высота одной строки чата в локальных координатах чата.
     */
    public int getLineHeight() {
        return this.lineHeight;
    }

    /**
     * Текущая позиция прокрутки чата ({@code 0}, если чат не прокручен).
     */
    public int getScrollPosition() {
        return this.scrollPosition;
    }

    public float getOffsetX() {
        return this.offsetX;
    }

    public void setOffsetX(final float offsetX) {
        this.offsetX = offsetX;
    }

    public float getOffsetY() {
        return this.offsetY;
    }

    public void setOffsetY(final float offsetY) {
        this.offsetY = offsetY;
    }
}
