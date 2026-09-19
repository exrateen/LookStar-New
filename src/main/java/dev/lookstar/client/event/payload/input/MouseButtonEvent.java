package dev.lookstar.client.event.payload.input;

import dev.lookstar.client.event.LookStarEvent;

 
public class MouseButtonEvent extends LookStarEvent {
    private final int button;
    private final int action;
    private final int modifiers;
    private final double mouseX;
    private final double mouseY;

    public MouseButtonEvent(final int button, final int action, final int modifiers, final double mouseX, final double mouseY) {
        this.button = button;
        this.action = action;
        this.modifiers = modifiers;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    public boolean isPressed() {
        return action == 1;
    }

    public int getButton() {
        return this.button;
    }

    public int getAction() {
        return this.action;
    }

    public int getModifiers() {
        return this.modifiers;
    }

    public double getMouseX() {
        return this.mouseX;
    }

    public double getMouseY() {
        return this.mouseY;
    }
}
