package dev.lookstar.client.hud.notifications;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class NotificationManager {

    private final List<Notification> notifications = new CopyOnWriteArrayList<>();

    public void post(Notification notification) {
        notifications.add(notification);
    }

    public void post(String title,
                     String description,
                     NotificationType type) {

        post(new Notification(
                title,
                description,
                type,
                3000
        ));
    }


    public List<Notification> getNotifications() {
        return notifications;
    }

    public void update() {
        notifications.removeIf(Notification::expired);
    }
}