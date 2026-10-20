package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.util.music.AudioMeter;
import dev.lookstar.client.util.music.LyricsFetcher;
import dev.lookstar.client.util.music.MusicTracker;
import dev.lookstar.client.util.lang.TranslationManager;
import dev.redstones.mediaplayerinfo.IMediaSession;
import dev.redstones.mediaplayerinfo.MediaInfo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

@ModuleMetadata(
        name = "Music",
        description = "Текущий трек, текст и управление",
        category = ModuleCategory.HUD
)
public class MusicElement extends HudElement {

    private static final float W = 150f;
    private static final float H = 76f;

    private MusicTracker music;
    private boolean prevMouseDown;

    private ExecutorService lyricsExecutor;
    private volatile Future<?> lyricsFuture;

    private volatile LyricsFetcher.Lyrics currentLyrics;
    private volatile String lyricsTrackKey = "";
    private final AtomicLong lyricsRequestId = new AtomicLong(0L);
    private volatile boolean lyricsLoading;

    public MusicElement() {
        super(300, 200, (int) W, (int) H);
    }

    @Override
    public void onEnable() {
        super.onEnable();

        if (music == null) {
            music = new MusicTracker();
        }

        if (lyricsExecutor == null || lyricsExecutor.isShutdown()) {
            lyricsExecutor = Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "LookStar-Lyrics");
                thread.setDaemon(true);
                return thread;
            });
        }

        startFadeIn();
    }

    @Override
    public void onDisable() {
        startFadeOut();

        if (music != null) {
            music.shutdown();
            music = null;
        }

        cancelLyricsTask();

        if (lyricsExecutor != null) {
            lyricsExecutor.shutdownNow();
            lyricsExecutor = null;
        }

        currentLyrics = null;
        lyricsTrackKey = "";
        lyricsLoading = false;
        lyricsRequestId.incrementAndGet();
    }

    // =========================================================
    // TICK
    // =========================================================

    @SubscribeEvent
    public void onTick(ClientTickEvent ignored) {
        if (fadingOut) {
            return;
        }

        if (mc.player == null || music == null) {
            fade.reverse();
            return;
        }

        if (music.haveActiveSession() || mc.screen instanceof ChatScreen) {
            fade.start();
        } else {
            fade.reverse();
        }

        updateLyrics();
    }

    private void updateLyrics() {
        IMediaSession session = music.getSession();

        if (session == null) {
            clearLyrics();
            return;
        }

        MediaInfo media = session.getMedia();

        if (media == null || !music.haveActiveSession()) {
            clearLyrics();
            return;
        }

        String title = media.title();
        String artist = media.artist();

        if (title == null || title.isBlank()) {
            clearLyrics();
            return;
        }

        if (artist == null) {
            artist = "";
        }

        long durationSeconds = Math.max(0L, media.duration());

        String key = artist.trim()
                + "\u0000"
                + title.trim()
                + "\u0000"
                + durationSeconds;

        if (key.equals(lyricsTrackKey)) {
            return;
        }

        // отменяем предыдущий запрос (interrupt прерывает HttpClient.send)
        cancelLyricsTask();

        lyricsTrackKey = key;
        currentLyrics = null;

        if (lyricsExecutor == null || lyricsExecutor.isShutdown()) {
            lyricsLoading = false;
            return;
        }

        lyricsLoading = true;

        long requestId = lyricsRequestId.incrementAndGet();

        final String finalArtist = artist;
        final String finalTitle = title;
        final long finalDuration = durationSeconds;

        lyricsFuture = lyricsExecutor.submit(() -> {
            LyricsFetcher.Lyrics result = null;
            try {
                result = LyricsFetcher.fetch(finalArtist, finalTitle, finalDuration);
            } catch (Exception ignored) {
            } finally {
                if (requestId == lyricsRequestId.get()) {
                    currentLyrics = result;
                    lyricsLoading = false;
                }
            }
        });
    }

    private void cancelLyricsTask() {
        Future<?> f = lyricsFuture;
        if (f != null) {
            f.cancel(true);
            lyricsFuture = null;
        }
    }

    private void clearLyrics() {
        if (!lyricsTrackKey.isEmpty()
                || currentLyrics != null
                || lyricsLoading) {

            cancelLyricsTask();

            lyricsTrackKey = "";
            currentLyrics = null;
            lyricsLoading = false;
            lyricsRequestId.incrementAndGet();
        }
    }

    // =========================================================
    // RENDER
    // =========================================================

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (handleFade()) {
            return;
        }

        if (mc.options.hideGui || music == null) {
            return;
        }

        float alpha = getFadeAlpha();

        if (alpha <= 0.001f) {
            return;
        }

        GuiGraphics ctx = event.getContext();

        updateDrag(ctx);

        float x = drag.getX();
        float y = drag.getY();

        int a = (int) (255 * alpha);

        // BACKGROUND
        GuiRenderer.drawRoundedRect(ctx, x, y, W, H, 7,
                ColorUtil.reAlphaInt(HudColors.BG, a), false);

        GuiRenderer.drawOutline(ctx, x, y, W, H, 7, 0.5f,
                ColorUtil.reAlphaInt(HudColors.BORDER, a), false);

        // MEDIA
        IMediaSession session = music.getSession();

        MediaInfo media = session != null
                ? session.getMedia()
                : null;

        boolean has = media != null && music.haveActiveSession();

        String title = has && media.title() != null
                ? media.title()
                : TranslationManager.translatePresent("lookstar.hud.music.no_track", "Ничего не играет");

        String artist = has && media.artist() != null
                ? media.artist()
                : "—";

        boolean playing = has && media.playing();

        int accent = has
                ? ColorUtil.reAlphaInt(music.getMediaColor(), a)
                : ColorUtil.reAlphaInt(HudColors.ICON, a);

        // COVER
        float cs = 36f;

        float cx = x + 6f;
        float cy = y + 6f;

        Identifier cover = has
                ? music.getImage()
                : null;

        if (cover != null) {
            ctx.blit(
                    RenderPipelines.GUI_TEXTURED,
                    cover,
                    (int) cx,
                    (int) cy,
                    0f,
                    0f,
                    (int) cs,
                    (int) cs,
                    (int) cs,
                    (int) cs
            );
        } else {
            GuiRenderer.drawRoundedRect(ctx, cx, cy, cs, cs, 5,
                    ColorUtil.reAlphaInt(HudColors.LINE, a), false);
        }

        // TITLE + ARTIST
        float tx = cx + cs + 6f;

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, cut(title, 40),
                tx, y + 8, 7,
                ColorUtil.reAlphaInt(HudColors.TEXT, a), false);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, cut(artist, 20),
                tx, y + 19, 6,
                ColorUtil.reAlphaInt(HudColors.ICON, a), false);

        // LYRICS
        String lyric = getCurrentLyric(music.getSmoothPositionMs());

        if (lyricsLoading) {
            lyric = TranslationManager.translatePresent("lookstar.hud.music.lyrics_loading", "Загрузка текста...");
        }

        if (lyric == null || lyric.isBlank()) {
            lyric = TranslationManager.translatePresent("lookstar.hud.music.lyrics_not_found", "Текст не найден");
        }

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, lyric,
                x + 50, y + 30, 6,
                ColorUtil.reAlphaInt(has ? accent : HudColors.ICON, a), false);

        // EQUALIZER
        float barBaseY = y + 43f;

        for (int i = 0; i < 4; i++) {
            float v = AudioMeter.bar(i);

            if (v < 0f) {
                v = playing ? 0.3f : 0.1f;
            }

            if (!playing) {
                v = 0.1f;
            }

            float bh = Math.max(1.5f, 10f * v);

            GuiRenderer.drawRoundedRect(ctx, tx + i * 4f, barBaseY - bh,
                    2.5f, bh, 1, accent, false);
        }

        // PROGRESS
        long posMs = music.getSmoothPositionMs();

        long durMs = has
                ? media.duration() * 1000L
                : 0L;

        float progress = durMs > 0
                ? Math.clamp(posMs / (float) durMs, 0f, 1f)
                : 0f;

        float px = x + 6f;
        float py = y + 49f;
        float pw = W - 12f;

        GuiRenderer.drawRoundedRect(ctx, px, py, pw, 2f, 1,
                ColorUtil.reAlphaInt(HudColors.LINE, a), false);

        if (progress > 0f) {
            GuiRenderer.drawRoundedRect(ctx, px, py,
                    Math.max(2f, pw * progress), 2f, 1, accent, false);
        }

        // TIME
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, fmt(posMs),
                px, y + 54, 5,
                ColorUtil.reAlphaInt(HudColors.ICON, a), false);

        String end = fmt(durMs);

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, end,
                px + pw - end.length() * 2.9f, y + 54, 5,
                ColorUtil.reAlphaInt(HudColors.ICON, a), false);

        // BUTTONS
        float by = y + 62f;
        float bx = x + 69f;

        boolean chat = mc.screen instanceof ChatScreen;

        double[] m = mouse();

        boolean down = chat
                && GLFW.glfwGetMouseButton(
                mc.getWindow().handle(),
                GLFW.GLFW_MOUSE_BUTTON_LEFT
        ) == GLFW.GLFW_PRESS;

        boolean click = down && !prevMouseDown;

        prevMouseDown = down;

        String[] labels = {
                "<",
                playing ? "II" : ">",
                ">",
                "R"
        };

        float bw = 13f;
        float bh = 10f;
        float gap = 2f;

        for (int i = 0; i < 4; i++) {
            float bxi = bx + i * (bw + gap);

            boolean hover =
                    chat
                            && m[0] >= bxi
                            && m[0] <= bxi + bw
                            && m[1] >= by
                            && m[1] <= by + bh;

            int bg = hover
                    ? HudColors.BORDER
                    : HudColors.LINE;

            GuiRenderer.drawRoundedRect(ctx, bxi, by, bw, bh, 3,
                    ColorUtil.reAlphaInt(bg, a), false);

            MsdfTextRenderer.text(ctx, MsdfTextRenderer.BOLD, labels[i],
                    bxi + bw / 2f - labels[i].length() * 1.8f,
                    by + 2.5f, 6,
                    ColorUtil.reAlphaInt(HudColors.TEXT, a), false);

            if (hover && click && has) {
                switch (i) {
                    case 0 -> music.control(IMediaSession::previous);
                    case 1 -> music.control(IMediaSession::playPause);
                    case 2 -> music.control(IMediaSession::next);
                    case 3 -> music.toggleRepeat();
                }
            }
        }

        drag.setWidth(W);
        drag.setHeight(H);
    }

    // =====================================================
    // CURRENT LYRIC
    // =====================================================

    private String getCurrentLyric(long positionMs) {
        LyricsFetcher.Lyrics lyrics = currentLyrics;

        if (lyrics == null) {
            return null;
        }

        if (lyrics.synced()) {
            long[] times = lyrics.timesMs();
            String[] lines = lyrics.lines();

            int index = -1;

            for (int i = 0; i < times.length; i++) {
                if (times[i] <= positionMs) {
                    index = i;
                } else {
                    break;
                }
            }

            if (index >= 0 && index < lines.length) {
                String line = lines[index];

                if (line != null && !line.isBlank()) {
                    return line;
                }
            }

            return null;
        }

        String plain = lyrics.plain();

        if (plain == null || plain.isBlank()) {
            return null;
        }

        for (String line : plain.split("\\R")) {
            line = line.trim();

            if (!line.isEmpty()) {
                return line;
            }
        }

        return null;
    }

    // =====================================================
    // MOUSE
    // =====================================================

    private double[] mouse() {
        double mx =
                mc.mouseHandler.xpos()
                        * mc.getWindow().getGuiScaledWidth()
                        / (double) mc.getWindow().getScreenWidth();

        double my =
                mc.mouseHandler.ypos()
                        * mc.getWindow().getGuiScaledHeight()
                        / (double) mc.getWindow().getScreenHeight();

        return new double[]{mx, my};
    }

    // =====================================================
    // UTILS
    // =====================================================

    private static String cut(String s, int max) {
        if (s == null) {
            return "";
        }

        return s.length() <= max
                ? s
                : s.substring(0, max).trim();
    }

    private static String fmt(long ms) {
        long s = Math.max(0L, ms / 1000L);

        return (s / 60) + ":" + String.format("%02d", s % 60);
    }
}