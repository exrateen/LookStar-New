package dev.lookstar.client.util.events;

public enum EventType {

    ALTAR("Мистический Алтарь", 360_000L),
    BEACON("Маяк Убийца", 360_000L),
    VULCAN("Вулкан", 300_000L),
    METEOR("Метеоритный дождь", 180_000L),
    BURNING_SKULL("Горящий череп", 180_000L),
    PACKAGE("Посылка", 180_000L),
    BOSS("Босс", 180_000L),
    CONTAINER("Контейнер", 180_000L),
    GRUZ("Груз", 180_000L),
    MYSTERIOUS_SHIP("Таинственный корабль", 300_000L);

    private final String name;
    private final long duration;

    EventType(String name, long duration) {
        this.name = name;
        this.duration = duration;
    }

    public String getName() {
        return name;
    }

    public long getDuration() {
        return duration;
    }

    public static EventType byName(String text) {

        for (EventType type : values()) {

            if (text.toLowerCase().contains(type.name.toLowerCase())) {
                return type;
            }
        }

        return null;
    }
}