package dev.lookstar.client.util.events;

import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class EventManager {

    private static final Pattern NEXT_EVENT_PATTERN =
            Pattern.compile("(\\d+)\\s*мин\\s*(\\d+)\\s*сек");

    private static final Pattern EVENT_PATTERN =
            Pattern.compile("\\[([^\\]]+)]");

    private static final Pattern COORD_PATTERN =
            Pattern.compile("(-?\\d+)\\s+(-?\\d+)\\s+(-?\\d+)");

    private final List<ActiveEvent> activeEvents = new CopyOnWriteArrayList<>();

    private volatile long nextEventDelay = -1;
    private volatile long nextEventTimestamp = -1;

    public void handleChat(Component component) {

        String text = sanitize(component.getString());

        parseNextEvent(text);
        parseSpawnEvent(text);
    }

    private void parseNextEvent(String text) {

        if (!text.toLowerCase().contains("следующего ивента")) {
            return;
        }

        Matcher matcher = NEXT_EVENT_PATTERN.matcher(text);

        if (!matcher.find()) {
            return;
        }

        int minutes = Integer.parseInt(matcher.group(1));
        int seconds = Integer.parseInt(matcher.group(2));

        nextEventDelay = (minutes * 60L + seconds) * 1000L;
        nextEventTimestamp = System.currentTimeMillis();
    }

    private void parseSpawnEvent(String text) {

        if (!text.contains("Появился")) {
            return;
        }

        Matcher eventMatcher = EVENT_PATTERN.matcher(text);
        Matcher coordMatcher = COORD_PATTERN.matcher(text);

        if (!eventMatcher.find() || !coordMatcher.find()) {
            return;
        }

        EventType type = EventType.byName(eventMatcher.group(1));

        if (type == null) {
            return;
        }

        activeEvents.removeIf(event -> event.type() == type);

        activeEvents.add(
                new ActiveEvent(
                        type,
                        Integer.parseInt(coordMatcher.group(1)),
                        Integer.parseInt(coordMatcher.group(2)),
                        Integer.parseInt(coordMatcher.group(3)),
                        System.currentTimeMillis()
                )
        );
    }

    public List<ActiveEvent> getActiveEvents() {
        return List.copyOf(activeEvents);
    }

    public ActiveEvent getCurrentEvent() {

        clearExpired();

        return activeEvents.isEmpty()
                ? null
                : activeEvents.getFirst();
    }

    public long getNextEventRemaining() {

        if (nextEventDelay <= 0) {
            return -1;
        }

        long remaining =
                nextEventDelay - (System.currentTimeMillis() - nextEventTimestamp);

        return Math.max(remaining, 0);
    }

    private void clearExpired() {

        long now = System.currentTimeMillis();

        activeEvents.removeIf(event ->
                now - event.spawnTime() >= event.type().getDuration()
        );
    }

    private String sanitize(String text) {

        return text.replace("\n", " ")
                .replaceAll("[^\\p{L}\\p{N}\\s\\[\\]:.-]", "")
                .replaceAll("\\s{2,}", " ")
                .trim();
    }
}