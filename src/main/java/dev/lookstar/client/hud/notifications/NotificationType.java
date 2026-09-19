package dev.lookstar.client.hud.notifications;

public enum NotificationType {
    ENABLE,
    DISABLE,
    INFO,
    WARNING,
    ERROR;

    public String getIcon() {
        return switch (this) {
            case ENABLE -> "o";
            case DISABLE -> "u";
            case WARNING -> "e";
            case ERROR -> "d";
            default -> "y";
        };
    }

    public int getColor() {
        return switch (this) {
            case ENABLE -> 0x55FF55;
            case DISABLE -> 0xFF5555;
            case WARNING -> 0xFFAA00;
            case ERROR -> 0xFF4444;
            default -> 0xFFFFFF;
        };
    }
}
