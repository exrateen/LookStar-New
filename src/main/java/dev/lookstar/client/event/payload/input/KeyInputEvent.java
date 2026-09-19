package dev.lookstar.client.event.payload.input;

import dev.lookstar.client.event.LookStarEvent;


public class KeyInputEvent extends LookStarEvent {
    private final int keyCode;
    private final int action;
    private final int modifiers;

    public KeyInputEvent(final int keyCode, final int action, final int modifiers) {
        this.keyCode = keyCode;
        this.action = action;
        this.modifiers = modifiers;
    }

    public boolean isReleased() {
        return action == 0;
    }

    public int getKeyCode() {
        return this.keyCode;
    }

    public int getAction() {
        return this.action;
    }

    public int getModifiers() {
        return this.modifiers;
    }
}
