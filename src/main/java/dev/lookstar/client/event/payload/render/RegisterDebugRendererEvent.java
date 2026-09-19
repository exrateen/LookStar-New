package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

/**
 * Автор exrateen
 * Дата создания: 02.07.2026, в 22:36
 */
 
public class RegisterDebugRendererEvent extends LookStarEvent {
    private final Object renderer;

    public RegisterDebugRendererEvent(Object renderer) {
        this.renderer = renderer;
    }

    public Object getRenderer() {
        return renderer;
    }
}