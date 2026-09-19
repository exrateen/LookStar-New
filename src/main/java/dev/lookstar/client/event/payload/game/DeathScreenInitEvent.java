package dev.lookstar.client.event.payload.game;

import dev.lookstar.client.event.LookStarEvent;

public class DeathScreenInitEvent extends LookStarEvent {
    private final boolean hardcore;

    public DeathScreenInitEvent(boolean hardcore) {
        this.hardcore = hardcore;
    }

    public boolean isHardcore() {
        return hardcore;
    }
}

