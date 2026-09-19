package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.network.chat.Component;

 
public class ChatAdditionEvent extends LookStarEvent {
    private final Component message;

    public ChatAdditionEvent(final Component message) {
        this.message = message;
    }

    public Component getMessage() {
        return this.message;
    }
}
