package dev.lookstar.client.util.activity;

public final class DailyActivityLog {

    private final String dayKey; // e.g. "2026-09-25"

    private long totalPlayedMillis;
    private long firstEntryMillis;
    private long lastExitMillis;

    private Integer launchCount;

    public DailyActivityLog(String dayKey) {
        this.dayKey = dayKey;
    }

    private DailyActivityLog() {
        this.dayKey = null;
    }

    public String getDayKey() {
        return dayKey;
    }

    public synchronized void appendSession(long startMillis, long endMillis) {
        long duration = endMillis - startMillis;
        if (duration <= 0) {
            // Backwards clock adjustment or a caller passing a reversed range:
            // leave every total untouched rather than folding in a negative chunk.
            return;
        }
        totalPlayedMillis += duration;
        if (firstEntryMillis == 0L || startMillis < firstEntryMillis) {
            firstEntryMillis = startMillis;
        }
        if (endMillis > lastExitMillis) {
            lastExitMillis = endMillis;
        }
    }

    public synchronized void recordLaunch() {
        launchCount = (launchCount != null ? launchCount : 0) + 1;
    }

    public synchronized long totalPlayedMillis() {
        return totalPlayedMillis;
    }

    public synchronized long firstEntryMillis() {
        return firstEntryMillis;
    }

    public synchronized long lastExitMillis() {
        return lastExitMillis;
    }

    public synchronized int launchCount() {
        return launchCount != null ? launchCount : 0;
    }
    public synchronized boolean hasLaunchData() {
        return launchCount != null;
    }
}
