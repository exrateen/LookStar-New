package dev.lookstar.client.event.payload.input;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.screens.Screen;

 
public class MouseTweaksEvent extends LookStarEvent {
    private final Screen screen;
    private final double mouseX;
    private final double mouseY;
    private final int button;
    private final Type type;
    private final double scrollDelta;


    public MouseTweaksEvent(final Screen screen, final double mouseX, final double mouseY, final int button, final Type type, final double scrollDelta) {
        this.screen = screen;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.button = button;
        this.type = type;
        this.scrollDelta = scrollDelta;
    }

    public Screen getScreen() {
        return this.screen;
    }

    public double getMouseX() {
        return this.mouseX;
    }

    public double getMouseY() {
        return this.mouseY;
    }

    public int getButton() {
        return this.button;
    }

    public Type getType() {
        return this.type;
    }

    public double getScrollDelta() {
        return this.scrollDelta;
    }

    public enum Type {
        CLICK, RELEASE, DRAG, SCROLL
    }
}
