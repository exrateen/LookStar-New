package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

public class ChatKeyEvent extends LookStarEvent {
    private final int key; // Было keyCode
    private final int scancode; // Было scanCode
    private final int modifiers;

    public ChatKeyEvent(final int key, final int scancode, final int modifiers) {
        this.key = key;
        this.scancode = scancode;
        this.modifiers = modifiers;
    }

    public int getKey() {
        return this.key;
    }

    public int getScancode() {
        return this.scancode;
    }

    public int getModifiers() {
        return this.modifiers;
    }
}
