package dev.lookstar.client.util.activity;

public final class PlaytimeFormatter {

    private PlaytimeFormatter() {
    }

    public static String toHoursAndMinutes(long millis) {
        long safeMillis = Math.max(0L, millis);
        long totalMinutes = safeMillis / 60_000L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        return hours + "h " + minutes + "m";
    }
}
