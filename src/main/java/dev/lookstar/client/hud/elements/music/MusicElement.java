//package dev.lookstar.client.hud.elements.music;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.input.MouseButtonEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.hud.HudColors;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.font.MsdfFont;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.render.gui.GuiRenderer;
//import dev.redstones.mediaplayerinfo.IMediaSession;
//import dev.redstones.mediaplayerinfo.MediaInfo;
//import dev.redstones.mediaplayerinfo.MediaPlayerInfo;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.util.Mth;
//
//import java.util.Comparator;
//import java.util.concurrent.ExecutorService;
//import java.util.concurrent.Executors;
//import java.util.concurrent.atomic.AtomicLong;
//
///**
// * HUD текущего трека: обложка, название/исполнитель, прогресс и кнопки
// * prev/play-pause/next. Порт MusicHud из другого клиента (ru.white) на каркас
// * LookStar. Иконки плеера — глифы A/B/C/D шрифта "music"
// * (A — предыдущий, B — играть, C — пауза, D — следующий).
// */
//@ModuleMetadata(name = "Music", description = "HUD текущего трека с управлением плеером", category = ModuleCategory.HUD)
//public class MusicElement extends HudElement {
//
//    private static final MediaInfo EMPTY = new MediaInfo("Нет трека", "—", new byte[0], 0, 0, false);
//    private static final long POLL_INTERVAL_MS = 500L;
//    private static final long SHOW_AFTER_MEDIA_MS = 2000L;
//
//    // глифы шрифта "music"
//    private static final String GLYPH_PREV = "A";
//    private static final String GLYPH_PLAY = "B";
//    private static final String GLYPH_PAUSE = "C";
//    private static final String GLYPH_NEXT = "D";
//
//    private final NumberSetting scale = new NumberSetting("Scale", 0.75, 1.0, 1.5);
//    private final BooleanSetting blur = new BooleanSetting("Blur", true);
//    private final BooleanSetting controls = new BooleanSetting("Controls", true);
//
//    private ExecutorService executor;
//    private final AtomicLong lastPoll = new AtomicLong();
//
//    private volatile IMediaSession session;
//    private volatile MediaInfo mediaInfo = EMPTY;
//    private volatile long lastMediaTime;
//
//    private float mediaAlpha;
//    private float progressWidth;
//
//    // координаты кнопок (в HUD-координатах фиксированного скейла)
//    private float prevX, prevY, playX, playY, nextX, nextY, btnSize;
//
//    public MusicElement() {
//        super(8, 8, 79, 41);
//        addSettings(scale, blur, controls);
//    }
//
//    @Override
//    public void onEnable() {
//        super.onEnable();
//        startFadeIn();
//    }
//
//    @Override
//    public void onDisable() {
//        startFadeOut();
//    }
//
//    @SubscribeEvent
//    public void onRender2D(HudRenderEvent event) {
//        if (handleFade()) return;
//        if (mc.options.hideGui) return;
//
//        float moduleAlpha = getFadeAlpha();
//        if (moduleAlpha <= 0.01f) return;
//
//        pollMedia();
//
//        boolean hasMedia = System.currentTimeMillis() - lastMediaTime < SHOW_AFTER_MEDIA_MS;
//        mediaAlpha += ((hasMedia ? 1f : 0f) - mediaAlpha) * 0.12f;
//        if (!hasMedia && mediaAlpha <= 0.02f) return;
//
//        float alpha = moduleAlpha * mediaAlpha;
//
//        GuiGraphics ctx = event.getContext();
//        updateDrag(ctx);
//        render(ctx, drag.getX(), drag.getY(), alpha);
//    }
//
//    @SubscribeEvent
//    public void onMediaClick(MouseButtonEvent event) {
//        if (event.getAction() != 1 || event.getButton() != 0) return;
//        if (!isState() || mc.screen != null || mediaAlpha < 0.5f) return;
//
//        IMediaSession active = session;
//        if (active == null) return;
//
//        // HUD-координаты мыши (фиксированный скейл 2, как в HudDragController)
//        float mx = (float) (mc.mouseHandler.xpos() / 2.0);
//        float my = (float) (mc.mouseHandler.ypos() / 2.0);
//
//        if (inRect(mx, my, prevX, prevY, btnSize, btnSize)) {
//            call(active, IMediaSession::previous);
//        } else if (inRect(mx, my, playX, playY, btnSize, btnSize)) {
//            call(active, IMediaSession::playPause);
//        } else if (inRect(mx, my, nextX, nextY, btnSize, btnSize)) {
//            call(active, IMediaSession::next);
//        }
//    }
//
//    private void call(IMediaSession s, MediaAction action) {
//        try {
//            action.run(s);
//        } catch (Throwable ignored) {
//        }
//    }
//
//    @FunctionalInterface
//    private interface MediaAction {
//        void run(IMediaSession session);
//    }
//
//    private void render(GuiGraphics ctx, float x, float y, float alpha) {
//        float s = scale.getValue();
//        float width = 79f * s;
//        float height = 41f * s;
//        float pad = 4f * s;
//        float radius = 5f * s;
//        float artSize = 19f * s;
//        float artRadius = 4f * s;
//
//        MediaInfo info = mediaInfo;
//
//        if (blur.isEnabled()) {
//            GuiRenderer.drawBlur(ctx, x, y, width, height, radius, 12.0f, false);
//        }
//        GuiRenderer.drawRoundedRect(ctx, x, y, width, height, radius, withAlpha(HudColors.BG, 0.55f * alpha), false);
//        GuiRenderer.drawOutline(ctx, x, y, width, height, radius, 1.0f, withAlpha(HudColors.LINE, 0.6f * alpha), false);
//
//        float artX = x + pad;
//        float artY = y + pad;
//        if (MusicArtworkTexture.hasArtwork()) {
//            GuiRenderer.drawTexture(ctx, artX, artY, artSize, MusicArtworkTexture.ARTWORK_ID,
//                    withAlpha(0xFFFFFFFF, alpha), artRadius, false);
//        } else {
//            GuiRenderer.drawRoundedRect(ctx, artX, artY, artSize, artSize, artRadius,
//                    withAlpha(0xFF1E1E24, alpha), false);
//            GuiRenderer.drawRoundedRect(ctx, artX + artSize / 2f - 2.5f * s, artY + artSize / 2f - 2.5f * s,
//                    5f * s, 5f * s, 1.5f * s, withAlpha(HudColors.ICON, 0.8f * alpha), false);
//        }
//
//        MsdfFont font = MsdfTextRenderer.REGULAR;
//        float textX = artX + artSize + 5f * s;
//        float textW = x + width - pad - textX;
//
//        String title = info.getTitle().isEmpty() ? "Нет трека" : info.getTitle();
//        String artist = info.getArtist().isEmpty() ? "—" : info.getArtist();
//
//        MsdfTextRenderer.text(ctx, font, truncate(font, title, textW, 7f * s), textX, artY + 1.5f * s,
//                7f * s, withAlpha(HudColors.TEXT, alpha), false);
//        MsdfTextRenderer.text(ctx, font, truncate(font, artist, textW, 6f * s), textX, artY + 10f * s,
//                6f * s, withAlpha(HudColors.MUTED, alpha), false);
//
//        long duration = Math.max(1, info.getDuration());
//        long position = (long) Mth.clamp((double) info.getPosition(), 0.0, (double) duration);
//
//        String posText = formatDuration(position);
//        String durText = formatDuration(duration);
//        float timeSize = 6f * s;
//        int timeColor = withAlpha(HudColors.MUTED, alpha);
//
//        float progressRowY = artY + artSize + 2f * s;
//        float posW = MsdfTextRenderer.width(font, posText, timeSize);
//        float durW = MsdfTextRenderer.width(font, durText, timeSize);
//
//        MsdfTextRenderer.text(ctx, font, posText, x + pad, progressRowY, timeSize, timeColor, false);
//        MsdfTextRenderer.text(ctx, font, durText, x + width - pad - durW, progressRowY, timeSize, timeColor, false);
//
//        float barX = x + pad + posW + 2.5f * s;
//        float barW = x + width - pad - durW - 2.5f * s - barX;
//        float barY = progressRowY + 3.25f * s;
//        float barH = 1.25f * s;
//
//        float target = barW * (position / (float) duration);
//        progressWidth = Mth.lerp(0.18f, progressWidth, Mth.clamp(target, 0, barW));
//
//        GuiRenderer.drawRoundedRect(ctx, barX, barY, barW, barH, barH / 2f,
//                withAlpha(0xFF000000, 0.25f * alpha), false);
//        if (progressWidth > 0.5f) {
//            GuiRenderer.drawRoundedRect(ctx, barX, barY, progressWidth, barH, barH / 2f,
//                    withAlpha(HudColors.ICON, alpha), false);
//        }
//
//        if (controls.isEnabled()) {
//            MsdfFont icons = MsdfTextRenderer.MUSIC;
//            float controlsY = y + height - pad - 6f * s;
//            float centerX = x + width / 2f;
//            float spacing = 10f * s;
//            float iconSize = 4.5f * s;
//            btnSize = 8f * s;
//
//            prevX = centerX - spacing - btnSize / 2f;
//            playX = centerX - btnSize / 2f;
//            nextX = centerX + spacing - btnSize / 2f;
//            prevY = playY = nextY = controlsY;
//
//            int accent = withAlpha(HudColors.ICON, alpha);
//            int accentDim = withAlpha(HudColors.ICON, 0.6f * alpha);
//
//            drawIcon(ctx, icons, GLYPH_PREV, prevX, controlsY, iconSize, accentDim);
//            drawIcon(ctx, icons, info.getPlaying() ? GLYPH_PAUSE : GLYPH_PLAY, playX, controlsY, iconSize, accent);
//            drawIcon(ctx, icons, GLYPH_NEXT, nextX, controlsY, iconSize, accentDim);
//        }
//    }
//
//    private void drawIcon(GuiGraphics ctx, MsdfFont font, String glyph, float cellX, float y, float size, int color) {
//        float w = MsdfTextRenderer.width(font, glyph, size);
//        MsdfTextRenderer.text(ctx, font, glyph, cellX + (btnSize - w) / 2f, y, size, color, false);
//    }
//
//    private void pollMedia() {
//        long now = System.currentTimeMillis();
//        long last = lastPoll.get();
//        if (now - last < POLL_INTERVAL_MS) return;
//        if (!lastPoll.compareAndSet(last, now)) return;
//
//        executor().submit(() -> {
//            try {
//                IMediaSession current = MediaPlayerInfo.Instance.getMediaSessions().stream()
//                        .filter(s -> {
//                            try {
//                                MediaInfo m = s.getMedia();
//                                return !(m.getTitle().isEmpty() && m.getArtist().isEmpty());
//                            } catch (Throwable t) {
//                                return false;
//                            }
//                        })
//                        .max(Comparator.comparingInt(s -> {
//                            try {
//                                return s.getMedia().getPlaying() ? 1 : 0;
//                            } catch (Throwable t) {
//                                return 0;
//                            }
//                        }))
//                        .orElse(null);
//
//                session = current;
//                if (current == null) return;
//
//                MediaInfo info = current.getMedia();
//
//                mediaInfo = info;
//                lastMediaTime = System.currentTimeMillis();
//                MusicArtworkTexture.update(info.getArtworkPng());
//            } catch (Throwable ignored) {
//            }
//        });
//    }
//
//    private synchronized ExecutorService executor() {
//        if (executor == null || executor.isShutdown()) {
//            executor = Executors.newSingleThreadExecutor(r -> {
//                Thread t = new Thread(r, "lookstar-media-hud");
//                t.setDaemon(true);
//                return t;
//            });
//        }
//        return executor;
//    }
//
//    private static String truncate(MsdfFont font, String text, float maxWidth, float size) {
//        if (MsdfTextRenderer.width(font, text, size) <= maxWidth) return text;
//
//        String ellipsis = "..";
//        while (!text.isEmpty() && MsdfTextRenderer.width(font, text + ellipsis, size) > maxWidth) {
//            text = text.substring(0, text.length() - 1);
//        }
//        return text + ellipsis;
//    }
//
//    private static int withAlpha(int color, float alpha) {
//        int a = (int) (255 * Math.max(0f, Math.min(1f, alpha)));
//        return (a << 24) | (color & 0x00FFFFFF);
//    }
//
//    private static boolean inRect(float mx, float my, float x, float y, float w, float h) {
//        return mx >= x && mx <= x + w && my >= y && my <= y + h;
//    }
//
//    private static String formatDuration(long seconds) {
//        long mins = seconds / 60;
//        long secs = seconds % 60;
//        return String.format("%d:%02d", mins, secs);
//    }
//}
