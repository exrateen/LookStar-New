package dev.lookstar.client.util.music;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.util.lang.TranslationManager;
import dev.redstones.mediaplayerinfo.IMediaSession;
import dev.redstones.mediaplayerinfo.MediaInfo;
import dev.redstones.mediaplayerinfo.MediaPlayerInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Автор exrateen
 * Дата создания: 30.09.2026, в 17:42
 */
@SuppressWarnings({"unused", "SpellCheckingInspection", "BusyWait"})
public class MusicTracker {
    private final Thread thread;
    private final ExecutorService lyricsExecutor;
    private final ExecutorService smtcExecutor;
    private Future<List<IMediaSession>> smtcFuture;
    private volatile boolean smtcHangLogged = false;
    private volatile boolean hangNotified = false;
    private volatile boolean running = true;
    private volatile IMediaSession session;
    private volatile int mediaColor = ColorUtil.WHITE;
    private final Map<Integer, Identifier> textureCache = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> colorCache = new ConcurrentHashMap<>();
    private static final Random RANDOM = new Random();
    private volatile String lyrics = "";
    private volatile LyricsFetcher.Lyrics lyricsData = null;
    private volatile String lastTrack = "";
    private int cyclePollTicks = 0;
    private final AtomicBoolean cyclePolling = new AtomicBoolean();
    private final AtomicBoolean localRepeat = new AtomicBoolean(false);
    private volatile long lastPosSec = -1L;
    private volatile long lastDurSec = -1L;
    private volatile long repeatFiredAt = 0L;
    private volatile long smoothAnchorMs = 0L;
    private volatile long smoothAnchorWall = 0L;
    private volatile boolean smoothPlaying = false;
    private volatile long smoothLastReported = -1L;

    private final Minecraft mc = Minecraft.getInstance();

    public MusicTracker() {
        this.lyricsExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "LookStar-LyricsFetcher");
            t.setDaemon(true);
            return t;
        });
        this.smtcExecutor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "LookStar-SMTC");
            t.setDaemon(true);
            return t;
        });
        this.thread = new Thread(() -> {
            while (this.running && !Thread.currentThread().isInterrupted()) {
                try {
                    Thread.sleep(100L);
                    this.onScheduleTask();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "LookStar-MusicTracker");
        this.thread.setDaemon(true);
        this.thread.start();
    }

    public void shutdown() {
        this.running = false;
        if (this.thread != null) {
            this.thread.interrupt();
        }
        if (this.lyricsExecutor != null) {
            this.lyricsExecutor.shutdownNow();
            try {
                if (!this.lyricsExecutor.awaitTermination(2L, TimeUnit.SECONDS)) {
                    LookStarClient.LOGGER.warn("LyricsExecutor не завершился за 2 секунды");
                }
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
        if (this.smtcExecutor != null) {
            this.smtcExecutor.shutdownNow();
        }
        this.session = null;
    }

    private static int computeScore(IMediaSession candidate, String prevOwner) {
        int score = 0;
        MediaInfo cm = candidate.getMedia();
        if (cm != null && cm.playing()) score += 4;
        String owner = candidate.getOwner();
        if (owner != null && owner.equals(prevOwner)) score += 2;
        if (owner != null) {
            String lc = owner.toLowerCase();
            if (lc.contains("spotify") || lc.contains("yandex")
                    || lc.contains("яндекс") || lc.contains("music")) {
                score += 1;
            }
        }
        return score;
    }

    private void onScheduleTask() {
        if (!this.running) {
            return;
        }
        try {
            List<IMediaSession> sessions = this.fetchSessionsGuarded();
            if (sessions == null) {
                this.session = null;
                this.lastTrack = "";
                this.lyrics = "";
                this.lyricsData = null;
                if (this.smtcHangLogged && !this.hangNotified && mc.player != null) {
                    this.hangNotified = true;
                    mc.execute(() -> {
                        if (mc.player != null) {
                            mc.player.displayClientMessage(
                                    Component.literal(TranslationManager.translatePresent("lookstar.service.music.os_error",
                                            "Музыка не показывается: зависла служба Windows NPSMSvc. Лечится перезагрузкой ПК.")),
                                    false);
                        }
                    });
                }
                return;
            }

            String prevOwner = this.session != null ? this.session.getOwner() : null;
            IMediaSession best = null;
            int bestScore = Integer.MIN_VALUE;
            for (IMediaSession candidate : sessions) {
                if (!usable(candidate)) continue;
                int score = computeScore(candidate, prevOwner);
                if (score > bestScore) {
                    bestScore = score;
                    best = candidate;
                }
            }
            this.session = best;

            if (this.session != null) {
                MediaInfo media = this.session.getMedia();
                String currentArtist = media.artist();
                String currentTitle = media.title();
                String trackId = currentArtist + " - " + currentTitle;

                long pos = media.position();
                long dur = media.duration();
                boolean trackChanged = !trackId.equals(this.lastTrack);
                long nowMs = System.currentTimeMillis();
                if (this.localRepeat.get() && nowMs - this.repeatFiredAt > 5000L) {
                    boolean endedIntoNext = trackChanged && !this.lastTrack.isEmpty()
                            && this.lastDurSec > 0L && this.lastPosSec >= this.lastDurSec - 3L;
                    boolean endedAndStopped = !trackChanged && dur > 0L && pos >= dur - 1L
                            && !media.playing();
                    if (endedIntoNext || endedAndStopped) {
                        this.repeatFiredAt = nowMs;
                        this.control(IMediaSession::previous);
                        if (endedAndStopped) {
                            this.control(IMediaSession::play);
                        }
                    }
                }
                this.lastPosSec = pos;
                this.lastDurSec = dur;
                this.updateSmoothClock(pos, media.playing(), trackChanged);

                if (trackChanged) {
                    this.lastTrack = trackId;
                    this.lyrics = "";
                    this.lyricsData = null;

                    if (this.running && !this.lyricsExecutor.isShutdown()) {
                        this.lyricsExecutor.submit(() -> {
                            LyricsFetcher.Lyrics l = LyricsFetcher.fetch(currentArtist, currentTitle, dur);
                            if (this.running && trackId.equals(this.lastTrack)) {
                                this.lyricsData = l;
                                this.lyrics = (l != null && l.plain() != null) ? l.plain() : "";
                            }
                        });
                    }
                }
            } else {
                this.lastTrack = "";
                this.lyrics = "";
                this.lyricsData = null;
                this.lastPosSec = -1L;
                this.lastDurSec = -1L;
                this.smoothLastReported = -1L;
                this.smoothPlaying = false;
            }

            if (this.session != null && ++this.cyclePollTicks >= 20) {
                this.cyclePollTicks = 0;
                IMediaSession current = this.session;
                if (!this.smtcExecutor.isShutdown() && this.cyclePolling.compareAndSet(false, true)) {
                    this.smtcExecutor.submit(() -> {
                        try {
                            int cycle = current.getCycleType();
                            if (cycle >= 0) {
                                this.localRepeat.set(false);
                                dev.redstones.mediaplayerinfo.impl.win.WindowsMediaSession.setCycle(cycle);
                            } else {
                                dev.redstones.mediaplayerinfo.impl.win.WindowsMediaSession
                                        .setCycle(this.localRepeat.get() ? 2 : -1);
                            }
                        } catch (Throwable ignored) {
                        } finally {
                            this.cyclePolling.set(false);
                        }
                    });
                }
            }
        } catch (Exception e) {
            this.session = null;
        }
    }

    private List<IMediaSession> fetchSessionsGuarded() {
        if (this.smtcFuture == null) {
            if (this.smtcExecutor.isShutdown()) {
                return null;
            }
            this.smtcFuture = this.smtcExecutor.submit(MediaPlayerInfo.INSTANCE::getMediaSessions);
        }
        try {
            List<IMediaSession> sessions = this.smtcFuture.get(2L, TimeUnit.SECONDS);
            this.smtcFuture = null;
            if (this.smtcHangLogged) {
                this.smtcHangLogged = false;
                this.hangNotified = false;
                LookStarClient.LOGGER.info("SMTC снова отвечает, музыкальный трекер восстановлен");
            }
            return sessions;
        } catch (TimeoutException e) {
            if (!this.smtcHangLogged) {
                this.smtcHangLogged = true;
                LookStarClient.LOGGER.warn("SMTC не отвечает (зависла Windows-служба NPSMSvc?) — музыка не будет показываться, пока служба не оживёт; обычно лечится перезагрузкой ПК");
            }
            return null;
        } catch (Exception e) {
            this.smtcFuture = null;
            return null;
        }
    }

    public void control(Consumer<IMediaSession> action) {
        IMediaSession s = this.session;
        if (s == null || this.smtcExecutor.isShutdown()) {
            return;
        }
        this.smtcExecutor.submit(() -> {
            try {
                action.accept(s);
            } catch (Throwable ignored) {
            }
        });
    }

    public void toggleRepeat() {
        this.control(s -> {
            int cycle = -1;
            try {
                cycle = s.getCycleType();
            } catch (Throwable ignored) {
            }
            if (cycle >= 0) {
                this.localRepeat.set(false);
                s.swapCycle();
                dev.redstones.mediaplayerinfo.impl.win.WindowsMediaSession.setCycle(s.getCycleType());
            } else {
                boolean now = !this.localRepeat.get();
                this.localRepeat.set(now);
                dev.redstones.mediaplayerinfo.impl.win.WindowsMediaSession
                        .setCycle(now ? 2 : -1);
            }
        });
    }

    public Identifier getImage() {
        try {
            if (this.textureCache.size() > 10) {
                this.textureCache.clear();
                this.colorCache.clear();
            }
            IMediaSession s = this.session;
            if (s == null) {
                return null;
            }
            boolean spotify = s.getOwner().toLowerCase().contains("spotify");
            byte[] imageData = s.getMedia().artworkPng();
            int imageHash = Arrays.hashCode(imageData);
            Identifier cached = this.textureCache.get(imageHash);
            if (cached != null) {
                Integer cachedColor = this.colorCache.get(imageHash);
                if (cachedColor != null) {
                    this.mediaColor = cachedColor;
                }
                return cached;
            }
            Identifier identifier = Identifier.fromNamespaceAndPath("lookstar", "temp/" + randomString());
            NativeImage originalImage = NativeImage.read(imageData);
            NativeImage processedImage = originalImage;
            if (spotify) {
                int width = originalImage.getWidth();
                int height = originalImage.getHeight();
                int leftCut = (int) (width * 0.11);
                int rightCut = (int) (width * 0.11);
                int bottomCut = (int) (height * 0.22);
                int newWidth = width - leftCut - rightCut;
                int newHeight = height - bottomCut;
                if (newWidth > 0 && newHeight > 0) {
                    processedImage = new NativeImage(originalImage.format(), newWidth, newHeight, false);
                    for (int y = 0; y < newHeight; ++y) {
                        for (int x = 0; x < newWidth; ++x) {
                            processedImage.setPixel(x, y, originalImage.getPixel(x + leftCut, y));
                        }
                    }
                    originalImage.close();
                }
            }
            NativeImage finalImage = processedImage;
            int avg = this.getAverageColor(finalImage, 1);
            mc.execute(() -> mc.getTextureManager().register(identifier,
                    new DynamicTexture(() -> "lookstar-media-art", finalImage)));
            this.mediaColor = avg;
            this.colorCache.put(imageHash, avg);
            this.textureCache.put(imageHash, identifier);
            return identifier;
        } catch (Exception e) {
            return null;
        }
    }

    public int getAverageColor(NativeImage image, int step) {
        int width = image.getWidth();
        int height = image.getHeight();
        long totalR = 0L;
        long totalG = 0L;
        long totalB = 0L;
        int sampledPixels = 0;
        for (int y = 0; y < height; y += step) {
            for (int x = 0; x < width; x += step) {
                int argb = image.getPixel(x, y);
                int a = argb >>> 24;
                if (a == 0) continue;
                totalR += argb >> 16 & 0xFF;
                totalG += argb >> 8 & 0xFF;
                totalB += argb & 0xFF;
                ++sampledPixels;
            }
        }
        if (sampledPixels == 0) {
            return ColorUtil.WHITE;
        }
        int additional = 50;
        int r = Math.min(255, (int) (totalR / sampledPixels) + additional);
        int g = Math.min(255, (int) (totalG / sampledPixels) + additional);
        int b = Math.min(255, (int) (totalB / sampledPixels) + additional);
        return ColorUtil.rgb(r, g, b);
    }

    private static String randomString() {
        StringBuilder sb = new StringBuilder(32);
        for (int i = 0; i < 32; ++i) {
            char c = (char) (97 + RANDOM.nextInt(26));
            sb.append(c);
        }
        return sb.toString();
    }

    private static boolean usable(IMediaSession s) {
        if (s == null) {
            return false;
        }
        String owner = s.getOwner();
        if (owner != null && owner.toLowerCase().contains("gram")) {
            return false;
        }
        MediaInfo m = s.getMedia();
        return m != null
                && m.title() != null
                && !m.title().isEmpty()
                && (m.duration() > 0 || m.playing());
    }

    public boolean haveActiveSession() {
        return usable(this.session);
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || this.getClass() != o.getClass()) {
            return false;
        }
        MusicTracker that = (MusicTracker) o;
        return this.mediaColor == that.mediaColor
                && Objects.equals(this.thread, that.thread)
                && Objects.equals(this.session, that.session)
                && Objects.equals(this.textureCache, that.textureCache)
                && Objects.equals(this.colorCache, that.colorCache)
                && Objects.equals(this.lyrics, that.lyrics)
                && Objects.equals(this.lastTrack, that.lastTrack);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.thread, this.session, this.mediaColor, this.textureCache,
                this.colorCache, this.lyrics, this.lastTrack);
    }

    public Thread getThread() {
        return this.thread;
    }

    public IMediaSession getSession() {
        return this.session;
    }

    public int getMediaColor() {
        return this.mediaColor;
    }

    public Map<Integer, Identifier> getTextureCache() {
        return this.textureCache;
    }

    public Map<Integer, Integer> getColorCache() {
        return this.colorCache;
    }

    public String getLyrics() {
        return this.lyrics;
    }

    public LyricsFetcher.Lyrics getLyricsData() {
        return this.lyricsData;
    }

    private void updateSmoothClock(long posSec, boolean playing, boolean trackChanged) {
        long now = System.currentTimeMillis();
        long reportedMs = posSec * 1000L;
        long predicted = this.smoothPlaying
                ? this.smoothAnchorMs + (now - this.smoothAnchorWall)
                : this.smoothAnchorMs;
        if (trackChanged || this.smoothLastReported < 0L) {
            this.smoothAnchorMs = reportedMs + 500L;
        } else if (posSec != this.smoothLastReported) {
            long err = predicted - reportedMs;
            this.smoothAnchorMs = Math.abs(err) > 800L ? reportedMs : reportedMs + err * 3L / 10L;
        } else if (predicted > reportedMs + 1900L || predicted < reportedMs - 1900L) {
            this.smoothAnchorMs = reportedMs + (playing ? 900L : 0L);
        } else {
            this.smoothAnchorMs = predicted;
        }
        this.smoothAnchorWall = now;
        this.smoothPlaying = playing;
        this.smoothLastReported = posSec;
    }

    public long getSmoothPositionMs() {
        return this.smoothPlaying
                ? this.smoothAnchorMs + (System.currentTimeMillis() - this.smoothAnchorWall)
                : this.smoothAnchorMs;
    }

    public long getLyricsPositionMs() {
        return this.getSmoothPositionMs();
    }

    public String getLastTrack() {
        return this.lastTrack;
    }
}