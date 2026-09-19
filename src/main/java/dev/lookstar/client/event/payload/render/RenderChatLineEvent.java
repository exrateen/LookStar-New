package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FormattedCharSequence;

 
public class RenderChatLineEvent extends LookStarEvent {
    private final GuiGraphics graphics;
    private final FormattedCharSequence text;
    private final int y;
    private final float alpha;
    private final Stage stage;
    private float xOffset;


    public RenderChatLineEvent(final GuiGraphics graphics, final FormattedCharSequence text, final int y, final float alpha, final Stage stage, final float xOffset) {
        this.graphics = graphics;
        this.text = text;
        this.y = y;
        this.alpha = alpha;
        this.stage = stage;
        this.xOffset = xOffset;
    }

    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    public FormattedCharSequence getText() {
        return this.text;
    }

    public int getY() {
        return this.y;
    }

    public float getAlpha() {
        return this.alpha;
    }

    public Stage getStage() {
        return this.stage;
    }

    public float getXOffset() {
        return this.xOffset;
    }

    public void setXOffset(final float xOffset) {
        this.xOffset = xOffset;
    }

    public enum Stage {
        BEFORE, AFTER
    }
}
