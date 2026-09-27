package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Вызывается для каждой отрисованной строки чата.
 * <p>
 * Строка обрабатывается дважды за кадр: сначала {@link Pass#BACKGROUND} (подложка и полосы тегов),
 * затем {@link Pass#TEXT} (сам текст и иконка тега). Значения, выставленные в обоих проходах,
 * одинаковы, поэтому обработчикам достаточно просто выставлять смещение и прозрачность.
 */
public class RenderChatLineEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final GuiMessage.Line line;
    private final int tickCount;
    private final int index;
    private final int width;
    private final int lineHeight;
    private final float alpha;
    private final Pass pass;
    private float xOffset;
    private float alphaScale = 1.0F;
    private boolean textOnly;

    public RenderChatLineEvent(final GuiGraphics graphics, final GuiMessage.Line line, final int tickCount, final int index,
                               final float alpha, final Pass pass, final int width, final int lineHeight) {
        this.graphics = graphics;
        this.line = line;
        this.tickCount = tickCount;
        this.index = index;
        this.width = width;
        this.lineHeight = lineHeight;
        this.alpha = alpha;
        this.pass = pass;
        this.xOffset = 0.0F;
        this.textOnly = false;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public GuiMessage.Line getLine() {
        return this.line;
    }

    public int getTickCount() {
        return this.tickCount;
    }

    /**
     * Индекс строки снизу вверх, начиная с нуля.
     */
    public int getIndex() {
        return this.index;
    }

    public int getWidth() {
        return this.width;
    }

    public int getLineHeight() {
        return this.lineHeight;
    }

    /**
     * Ванильная прозрачность строки с учётом времени жизни сообщения.
     */
    public float getAlpha() {
        return this.alpha;
    }

    public Pass getPass() {
        return this.pass;
    }

    public float getXOffset() {
        return this.xOffset;
    }

    public void setXOffset(final float xOffset) {
        this.xOffset = xOffset;
    }

    /**
     * Множитель прозрачности строки, {@code 1.0} — без изменений.
     */
    public float getAlphaScale() {
        return this.alphaScale;
    }

    public void setAlphaScale(final float alphaScale) {
        this.alphaScale = alphaScale;
    }

    /**
     * Если {@code true}, {@link #getXOffset()} и {@link #getAlphaScale()} применяются только к тексту
     * строки, а её подложка рисуется на своём месте с обычной прозрачностью.
     */
    public boolean isTextOnly() {
        return this.textOnly;
    }

    public void setTextOnly(final boolean textOnly) {
        this.textOnly = textOnly;
    }

    public enum Pass {
        /**
         * Проход подложек чата.
         */
        BACKGROUND,
        /**
         * Проход текста и тегов чата.
         */
        TEXT
    }
}
