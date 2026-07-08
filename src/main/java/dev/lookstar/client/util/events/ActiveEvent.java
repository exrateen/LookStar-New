package dev.lookstar.client.util.events;

public record ActiveEvent(EventType type, int x, int y, int z, long spawnTime) {

    public long getRemainingTime() {
        long elapsed = System.currentTimeMillis() - spawnTime;
        return Math.max(type.getDuration() - elapsed, 0);
    }
}