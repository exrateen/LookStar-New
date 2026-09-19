package dev.lookstar.client.event.payload.game;

import dev.lookstar.client.event.LookStarEvent;

 
public final class DayTimeUpdateEvent extends LookStarEvent {
    private final long time;

    public DayTimeUpdateEvent(long time) {
        this.time = time;
    }

    public long getTime() {
        return this.time;
    }
}
