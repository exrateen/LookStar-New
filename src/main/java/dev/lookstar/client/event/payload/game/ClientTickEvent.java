package dev.lookstar.client.event.payload.game;

import dev.lookstar.client.event.LookStarEvent;

 
public class ClientTickEvent extends LookStarEvent {
    private static final ClientTickEvent INSTANCE = new ClientTickEvent();

    public static ClientTickEvent get() {
        INSTANCE.setCancelled(false);
        return INSTANCE;
    }
}