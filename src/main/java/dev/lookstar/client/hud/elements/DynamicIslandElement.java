//package dev.lookstar.client.hud.elements;
//
//import com.mojang.blaze3d.platform.NativeImage;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.input.MouseButtonEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import dev.redstones.mediaplayerinfo.IMediaSession;
//import dev.redstones.mediaplayerinfo.MediaInfo;
//import dev.redstones.mediaplayerinfo.MediaPlayerInfo;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.client.gui.screens.ChatScreen;
//import net.minecraft.client.renderer.texture.DynamicTexture;
//import net.minecraft.resources.Identifier;
//import net.minecraft.util.Mth;
//
//import java.io.ByteArrayInputStream;
//import java.util.Arrays;
//import java.util.List;
//import java.util.concurrent.CompletableFuture;
//
//@ModuleMetadata(
//        name = "DynamicIsland",
//        description = "HUD с текущим треком и управлением медиа",
//        category = ModuleCategory.HUD
//)
//public class DynamicIslandElement extends HudElement {
//
//    private final Identifier artworkId =
//            Identifier.fromNamespaceAndPath("lookstar", "media_art");
//
//    private final Animation expansionAnim =
//            new Animation(400, Easing.EXPO_OUT);
//
//    private volatile MediaInfo mediaInfo;
//    private long lastUpdate;
//    private volatile boolean textureReady;
//
//    // =========================
//    // NO-ARGS FIX CRASH
//    // =========================
//    public DynamicIslandElement() {
//        this(0, 0, DEFAULT_WIDTH, DEFAULT_HEIGHT);
//    }
//
//    public DynamicIslandElement(float x, float y, float width, float height) {
//        super(x, y, width, height);
//    }
//
//    // =========================
//    // =========================
//    //      UI CONSTANTS
//    // =========================
//    // =========================
//
//    private static final float DEFAULT_WIDTH = 180f;
//    private static final float DEFAULT_HEIGHT = 70f;
//
//    // ARTWORK
//    private static final float ART_X = 8f;
//    private static final float ART_SIZE_MIN = 18f;
//    private static final float ART_SIZE_MAX = 32f;
//
//    // TEXT
//    private static final float TEXT_X_SMALL = 32f;
//    private static final float TEXT_X_LARGE = 48f;
//    private static final float TITLE_Y_SMALL = 6f;
//    private static final float TITLE_Y_LARGE = 8f;
//
//    // ARTIST
//    private static final float ARTIST_Y_OFFSET = 11f;
//
//    // TIME POSITION (можешь двигать)
//    private static final float TIME_X_OFFSET = -55f;
//    private static final float TIME_Y = 6f;
//
//    // PROGRESS BAR
//    private static final float BAR_X = 32f;
//    private static final float BAR_HEIGHT = 2f;
//    private static final float BAR_BOTTOM_OFFSET = 10f;
//
//    // CONTROLS
//    private static final float CONTROLS_Y_OFFSET = 18f;
//    private static final float BTN_LEFT = -40f;
//    private static final float BTN_CENTER = -4f;
//    private static final float BTN_RIGHT = 32f;
//
//    // =========================
//    // TICK
//    // =========================
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent event) {
//        if (mc.player == null) return;
//
//        long now = System.currentTimeMillis();
//        if (now - lastUpdate < 500) return;
//        lastUpdate = now;
//
//        CompletableFuture.runAsync(() -> {
//            try {
//                List<IMediaSession> sessions = MediaPlayerInfo.Instance.getMediaSessions();
//                if (sessions.isEmpty()) {
//                    mediaInfo = null;
//                    return;
//                }
//
//                IMediaSession session = sessions.getFirst();
//                MediaInfo info = session.getMedia();
//
//                if (info == null) return;
//
//                if (mediaInfo == null ||
//                        !Arrays.equals(info.getArtworkPng(), mediaInfo.getArtworkPng())) {
//                    updateTextureAsync(info.getArtworkPng());
//                }
//
//                mediaInfo = info;
//
//            } catch (Exception ignored) {}
//        });
//    }
//
//    // =========================
//    // RENDER
//    // =========================
//
//    @SubscribeEvent
//    public void onRender(HudRenderEvent event) {
//        if (mediaInfo == null) return;
//
//        GuiGraphics ctx = event.getContext();
//        boolean chat = mc.screen instanceof ChatScreen;
//
//        if (chat) expansionAnim.start();
//        else expansionAnim.reverse();
//
//        float anim = (float) expansionAnim.getOutput();
//
//        float sw = ctx.guiWidth();
//
//        float w = Mth.lerp(anim, 130f, DEFAULT_WIDTH);
//        float h = Mth.lerp(anim, 26f, DEFAULT_HEIGHT);
//
//        float x = (sw - w) / 2f;
//        float y = Mth.lerp(anim, 5f, 15f);
//
//        render(ctx, x, y, w, h, anim);
//    }
//
//    private void render(GuiGraphics ctx, float x, float y, float w, float h, float anim) {
//
//        GuiRenderer.drawBlur(ctx, x, y, w, h, 12, 2, false);
//        GuiRenderer.drawRoundedRect(ctx, x, y, w, h, 12, 0xD20A0A0A, false);
//        GuiRenderer.drawOutline(ctx, x, y, w, h, 12, 0.5f, 0x30FFFFFF, false);
//
//        // ART
//        if (textureReady) {
//            float size = Mth.lerp(anim, ART_SIZE_MIN, ART_SIZE_MAX);
//            float imgY = y + (anim > 0.5f ? 8f : (h - size) / 2f);
//
//            GuiRenderer.drawTexture(ctx, x + ART_X, imgY, size, artworkId, 0xFFFFFFFF, 4, false);
//        }
//
//        float textX = x + Mth.lerp(anim, TEXT_X_SMALL, TEXT_X_LARGE);
//        float titleY = y + Mth.lerp(anim, TITLE_Y_SMALL, TITLE_Y_LARGE);
//
//        MsdfTextRenderer.text(ctx, MsdfTextRenderer.MEDIUM,
//                cut(mediaInfo.getTitle(), 20),
//                textX, titleY, 7.5f, 0xFFFFFFFF, false
//        );
//
//        if (anim > 0.2f) {
//
//            int alpha = (int) (anim * 255);
//
//            MsdfTextRenderer.text(ctx, MsdfTextRenderer.REGULAR,
//                    cut(mediaInfo.getArtist(), 25),
//                    textX,
//                    titleY + ARTIST_Y_OFFSET,
//                    6.5f,
//                    (alpha << 24) | 0xB0B0B0,
//                    false
//            );
//
//            // TIME
//            long duration = getDur(mediaInfo);
//            long position = getPos(mediaInfo);
//
//// clamp как у Zenith
//            position = duration <= 0 ? 0 : Math.max(0, Math.min(position, duration));
//
//// TIME (только snapshot, без фантазий)
//            String time = formatTime(position) + " / " + formatTime(duration);
//
//
//            MsdfTextRenderer.text(ctx, MsdfTextRenderer.REGULAR,
//                    time,
//                    x + w + TIME_X_OFFSET,
//                    titleY + TIME_Y,
//                    6f,
//                    (alpha << 24) | 0xA0A0A0,
//                    false
//            );
//
//            // PROGRESS
//            float barY = y + h - BAR_BOTTOM_OFFSET;
//            float barX = x + BAR_X;
//            float barW = w - BAR_X * 2;
//
//            float progress;
//
//            if (duration <= 0) {
//                progress = 0f;
//            } else {
//                progress = (float) position / (float) duration;
//            }
//
//            progress = Mth.clamp(progress, 0f, 1f);
//
//            GuiRenderer.drawRoundedRect(ctx, barX, barY, barW, BAR_HEIGHT, 2, 0x40FFFFFF, false);
//            GuiRenderer.drawRoundedRect(ctx, barX, barY, barW * progress, BAR_HEIGHT, 2, 0xFFFFFFFF, false);
//
//            // CONTROLS
//            float centerX = x + w / 2f;
//            float btnY = y + h - CONTROLS_Y_OFFSET;
//
//            int color = (alpha << 24) | 0xFFFFFF;
//
//            MsdfTextRenderer.text(ctx, MsdfTextRenderer.MUSIC, "A", centerX + BTN_LEFT, btnY, 9f, color, false);
//            MsdfTextRenderer.text(ctx, MsdfTextRenderer.MUSIC,
//                    mediaInfo.getPlaying() ? "C" : "B",
//                    centerX + BTN_CENTER, btnY, 9f, color, false);
//            MsdfTextRenderer.text(ctx, MsdfTextRenderer.MUSIC, "D", centerX + BTN_RIGHT, btnY, 9f, color, false);
//        }
//    }
//
//    // =========================
//    // MOUSE
//    // =========================
//
//    @SubscribeEvent
//    public void onMouse(MouseButtonEvent event) {
//        if (!(mc.screen instanceof ChatScreen)) return;
//        if (event.getButton() != 0 || event.getAction() != 1) return;
//
//        double mx = mc.mouseHandler.xpos()
//                * mc.getWindow().getGuiScaledWidth()
//                / mc.getWindow().getScreenWidth();
//
//        double my = mc.mouseHandler.ypos()
//                * mc.getWindow().getGuiScaledHeight()
//                / mc.getWindow().getScreenHeight();
//
//        float sw = mc.getWindow().getGuiScaledWidth();
//
//        float w = DEFAULT_WIDTH;
//        float h = DEFAULT_HEIGHT;
//
//        float x = (sw - w) / 2f;
//        float y = 15f;
//
//        if (mx < x || mx > x + w || my < y || my > y + h) return;
//
//        float centerX = x + w / 2f;
//
//        CompletableFuture.runAsync(() -> {
//            try {
//                List<IMediaSession> sessions = MediaPlayerInfo.Instance.getMediaSessions();
//                if (sessions.isEmpty()) return;
//
//                IMediaSession session = sessions.getFirst();
//
//                if (mx < centerX - 20) session.previous();
//                else if (mx > centerX + 20) session.next();
//                else {
//                    if (mediaInfo != null && mediaInfo.getPlaying()) session.pause();
//                    else session.play();
//                }
//
//            } catch (Exception ignored) {}
//        });
//    }
//
//    // =========================
//    // TEXTURE
//    // =========================
//
//    private void updateTextureAsync(byte[] data) {
//        if (data == null || data.length < 10) return;
//
//        CompletableFuture.runAsync(() -> {
//            try (ByteArrayInputStream is = new ByteArrayInputStream(data)) {
//                NativeImage image = NativeImage.read(is);
//
//                mc.execute(() -> {
//                    DynamicTexture texture =
//                            new DynamicTexture(() -> "media_art", image);
//
//                    mc.getTextureManager().register(artworkId, texture);
//                    textureReady = true;
//                });
//
//            } catch (Exception ignored) {}
//        });
//    }
//
//    // =========================
//    // HELPERS
//    // =========================
//
//    private String cut(String s, int max) {
//        if (s == null) return "...";
//        return s.length() > max ? s.substring(0, max) + ".." : s;
//    }
//
//    private String formatTime(long ms) {
//        if (ms <= 0) return "0:00";
//        long sec = ms / 1000;
//        return (sec / 60) + ":" + String.format("%02d", sec % 60);
//    }
//
//    private long getPos(MediaInfo info) {
//        try { return info.getPosition(); }
//        catch (Exception e) { return 0; }
//    }
//
//    private long getDur(MediaInfo info) {
//        try { return info.getDuration(); }
//        catch (Exception e) { return 0; }
//    }
//}