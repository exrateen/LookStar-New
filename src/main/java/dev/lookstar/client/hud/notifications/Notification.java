package dev.lookstar.client.hud.notifications;

import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;

public class Notification {

    private final String title;
    private final String description;
    private final NotificationType type;
    private final Animation animation;

    private final long startTime;
    private final long duration;

    public Notification(String title,
                        String description,
                        NotificationType type,
                        long duration) {

        this.title = title;
        this.description = description;
        this.type = type;
        this.duration = duration;
        this.startTime = System.currentTimeMillis();

        this.animation = new Animation(300, Easing.CUBIC_OUT);
        this.animation.start();
    }

    public String getPrefix() {
        String desc = this.description.toLowerCase();
        int index = desc.lastIndexOf(" was "); // Ищем последнее " was "
        if (index != -1) return this.description.substring(0, index + 5); // +5 чтобы захватить " was "
        return this.description;
    }

    public String getStatus() {
        String desc = this.description.toLowerCase();
        int index = desc.lastIndexOf(" was ");
        if (index != -1) return this.description.substring(index + 5); // Возвращает "enabled" или "disabled"
        return "";
    }


    public Animation getAnimation() {
        return animation;
    }

    public boolean expired() {
        return System.currentTimeMillis() - startTime >= duration;
    }

    public float getProgress() {
        return Math.min(
                1F,
                (System.currentTimeMillis() - startTime) / (float) duration
        );
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public NotificationType getType() {
        return type;
    }
}