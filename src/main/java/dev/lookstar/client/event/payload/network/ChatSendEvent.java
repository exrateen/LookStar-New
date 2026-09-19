package dev.lookstar.client.event.payload.network;

import dev.lookstar.client.event.LookStarEvent;

 
public class ChatSendEvent extends LookStarEvent {
    private final boolean isCmd;
    private String message;

    public ChatSendEvent(final boolean isCmd, final String message) {
        this.isCmd = isCmd;
        this.message = message;
    }

    public boolean isCmd() {
        return this.isCmd;
    }

    public String getMessage() {
        return this.message;
    }

    public void setMessage(final String message) {
        this.message = message;
    }
}
