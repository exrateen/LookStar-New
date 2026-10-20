package dev.lookstar.client.util.activity;

import net.minecraft.client.Minecraft;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public final class ActivityTracker implements AutoCloseable {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private static final String DEFAULT_FILE_NAME = "activity.json";
    private static final long DEFAULT_AUTOSAVE_INTERVAL_SECONDS = 15;

    private final ActivityStore store;
    private final long autosaveIntervalSeconds;

    private final Map<String, DailyActivityLog> activity;
    private final Object sessionLock = new Object();

    private volatile long currentSessionStartMillis = 0L;
    private volatile boolean sessionRunning = false;

    private ScheduledExecutorService autosaveExecutor;
    private ScheduledFuture<?> autosaveTask;

    public ActivityTracker(ActivityStore store, long autosaveIntervalSeconds) {
        this.store = store;
        this.autosaveIntervalSeconds = Math.max(1L, autosaveIntervalSeconds);
        this.activity = store.load();
    }

    public ActivityTracker(Path dataDirectory, String fileName, long autosaveIntervalSeconds) {
        this(new JsonFileActivityStore(dataDirectory, fileName), autosaveIntervalSeconds);
    }

    public ActivityTracker() {
        this(Minecraft.getInstance().gameDirectory.toPath().resolve("LookStar/activity"), DEFAULT_FILE_NAME, DEFAULT_AUTOSAVE_INTERVAL_SECONDS);
    }

    public void startSession() {
        synchronized (sessionLock) {
            if (sessionRunning) {
                return;
            }
            currentSessionStartMillis = System.currentTimeMillis();
            sessionRunning = true;

            dailyLog(currentSessionStartMillis).recordLaunch();

            beginAutosave();

            store.save(activity);
        }
    }

    public void endSession() {
        synchronized (sessionLock) {
            if (!sessionRunning) {
                return;
            }
            checkpoint(System.currentTimeMillis());
            sessionRunning = false;
            currentSessionStartMillis = 0L;
            store.save(activity);
            stopAutosave();
        }
    }

    private void checkpoint(long nowMillis) {
        if (!sessionRunning || currentSessionStartMillis <= 0L || nowMillis <= currentSessionStartMillis) {
            return;
        }
        long cursor = currentSessionStartMillis;
        while (cursor < nowMillis) {
            LocalDate day = Instant.ofEpochMilli(cursor).atZone(ZONE).toLocalDate();
            long nextDayStart = day.plusDays(1).atStartOfDay(ZONE).toInstant().toEpochMilli();
            long segmentEnd = Math.min(nowMillis, nextDayStart);
            dailyLog(cursor).appendSession(cursor, segmentEnd);
            cursor = segmentEnd;
        }
        currentSessionStartMillis = nowMillis;
    }

    private DailyActivityLog dailyLog(long millis) {
        String key = Instant.ofEpochMilli(millis).atZone(ZONE).toLocalDate().format(DAY_FORMAT);
        return activity.computeIfAbsent(key, DailyActivityLog::new);
    }

    private void beginAutosave() {
        if (autosaveExecutor == null || autosaveExecutor.isShutdown()) {
            autosaveExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "activity-tracker-autosave");
                t.setDaemon(true);
                return t;
            });
        }
        autosaveTask = autosaveExecutor.scheduleAtFixedRate(() -> {
            synchronized (sessionLock) {
                if (sessionRunning) {
                    checkpoint(System.currentTimeMillis());
                    store.save(activity);
                }
            }
        }, autosaveIntervalSeconds, autosaveIntervalSeconds, TimeUnit.SECONDS);
    }

    private void stopAutosave() {
        if (autosaveTask != null) {
            autosaveTask.cancel(false);
            autosaveTask = null;
        }
        if (autosaveExecutor != null) {
            autosaveExecutor.shutdownNow();
            autosaveExecutor = null;
        }
    }

    public DailyActivityLog getDay(String dayKey) {
        synchronized (sessionLock) {
            return activity.getOrDefault(dayKey, new DailyActivityLog(dayKey));
        }
    }

    public DailyActivityLog getToday() {
        return getDay(dayKeyOf(System.currentTimeMillis()));
    }

    public long getTotalPlayedMillis() {
        synchronized (sessionLock) {
            long total = currentSessionMillis();
            for (DailyActivityLog log : activity.values()) {
                total += log.totalPlayedMillis();
            }
            return total;
        }
    }

    public long getTodayPlayedMillis() {
        return getToday().totalPlayedMillis() + currentSessionMillis();
    }

    public int getTodayLaunchCount() {
        return getToday().launchCount();
    }

    public boolean hasTodayLaunchData() {
        return getToday().hasLaunchData();
    }

    public boolean hasUnmeasuredDays() {
        synchronized (sessionLock) {
            for (DailyActivityLog log : activity.values()) {
                if (!log.hasLaunchData()) {
                    return true;
                }
            }
            return false;
        }
    }

    public int getTotalLaunchCount() {
        synchronized (sessionLock) {
            int total = 0;
            for (DailyActivityLog log : activity.values()) {
                total += log.launchCount();
            }
            return total;
        }
    }

    public String getFormattedTotalLaunches() {
        int total = getTotalLaunchCount();
        return hasUnmeasuredDays() ? total + "+" : String.valueOf(total);
    }

    public boolean isSessionRunning() {
        return sessionRunning;
    }

    public int getTrackedDayCount() {
        synchronized (sessionLock) {
            return activity.size();
        }
    }

    public String getStoreDescription() {
        return store.describe();
    }

    private long currentSessionMillis() {
        if (!sessionRunning || currentSessionStartMillis <= 0L) {
            return 0L;
        }
        return Math.max(0L, System.currentTimeMillis() - currentSessionStartMillis);
    }

    private static String dayKeyOf(long millis) {
        return Instant.ofEpochMilli(millis).atZone(ZONE).toLocalDate().format(DAY_FORMAT);
    }

    public String getFormattedTotalPlaytime() {
        return PlaytimeFormatter.toHoursAndMinutes(getTotalPlayedMillis());
    }

    /**
     * Ключ (ISO-дата) самого раннего дня в логе — день первого запуска клиента.
     * Если данных ещё нет, возвращает сегодняшний день.
     */
    public String getFirstSeenDayKey() {
        synchronized (sessionLock) {
            if (activity.isEmpty()) {
                return dayKeyOf(System.currentTimeMillis());
            }
            String earliest = null;
            for (String key : activity.keySet()) {
                if (earliest == null || key.compareTo(earliest) < 0) {
                    earliest = key;
                }
            }
            return earliest;
        }
    }

    /** Наигранное время за конкретный день. Для сегодняшнего дня учитывает текущую сессию. */
    public long getPlayedMillisOn(LocalDate day) {
        long millis = getDay(day.format(DAY_FORMAT)).totalPlayedMillis();
        if (day.equals(LocalDate.now(ZONE))) {
            millis += currentSessionMillis();
        }
        return millis;
    }

    /** Количество запусков за конкретный день. */
    public int getLaunchCountOn(LocalDate day) {
        return getDay(day.format(DAY_FORMAT)).launchCount();
    }

    @Override
    public void close() {
        endSession();
    }
}
