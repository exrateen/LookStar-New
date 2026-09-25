package dev.lookstar.client.service;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.firstdark.rpc.models.User;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.render.texture.gif.GifTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class DiscordAvatarService {

    private static final Identifier AVATAR_ID = Identifier.fromNamespaceAndPath(LookStarClient.MOD_ID, "textures/hud/discord_avatar");

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    private static final ExecutorService DOWNLOAD_EXECUTOR =
            Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "LookStar-DiscordAvatar");
                t.setDaemon(true);
                return t;
            });

    private static final int MAX_ATTEMPTS = 3;
    private static final long BETWEEN_ATTEMPTS_MS = 3000L;
    private static final long RETRY_AFTER_MS = 30_000L;
    private static final long FAIL_LOG_COOLDOWN_MS = 60_000L;

    private volatile GifTexture currentGif;
    private volatile boolean registered;
    private volatile String lastUserId;
    private volatile String discordUsername;

    private volatile String pendingUserId;
    private volatile String pendingHash;
    private volatile boolean downloadQueued;
    private volatile long retryAfter;
    private volatile String loadedKey;

    private long lastFailLog;

    public DiscordAvatarService() {
    }

    public void update(User user) {
        if (user == null) return;

        String userId = user.getUserId();
        if (userId == null) return;

        String avatarHash = user.getAvatar();
        discordUsername = user.getUsername();

        if (!userId.equals(lastUserId)) {
            clear();
            lastUserId = userId;
        }

        String hash = (avatarHash == null || avatarHash.isEmpty()) ? "" : avatarHash;
        if (loadedKey != null && loadedKey.equals(userId + ":" + hash)) {
            return;
        }

        pendingUserId = userId;
        pendingHash = hash;
        retryAfter = 0L;
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (downloadQueued || pendingUserId == null || pendingHash == null) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        long now = System.currentTimeMillis();
        if (now < retryAfter) return;

        downloadQueued = true;
        String userId = pendingUserId;
        String hash = pendingHash;
        DOWNLOAD_EXECUTOR.submit(() -> {
            try {
                if (downloadAndProcess(userId, hash)) {
                    loadedKey = userId + ":" + hash;
                    pendingUserId = null;
                    pendingHash = null;
                } else {
                    retryAfter = System.currentTimeMillis() + RETRY_AFTER_MS;
                }
            } finally {
                downloadQueued = false;
            }
        });
    }

    private boolean downloadAndProcess(String userId, String hash) {
        String url = hash.isEmpty() ? "https://cdn.discordapp.com/embed/avatars/0.png" : "https://cdn.discordapp.com/avatars/" + userId + "/" + hash + "." + (hash.startsWith("a_") ? "gif" : "png");

        Exception lastError = null;
        Integer lastStatus = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .timeout(Duration.ofSeconds(12))
                        .GET()
                        .build();

                HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
                lastStatus = response.statusCode();

                if (lastStatus == 200) {
                    byte[] data = response.body();
                    if (data != null && data.length > 0) {
                        if (hash.startsWith("a_")) {
                            processGif(data);
                        } else {
                            processPng(data);
                        }
                        return true;
                    }
                }
            } catch (Exception e) {
                lastError = e;
            }

            if (attempt < MAX_ATTEMPTS) {
                try {
                    Thread.sleep(BETWEEN_ATTEMPTS_MS * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return false;
                }
            }
        }

        if (lastError == null) {
            LookStarClient.LOGGER.warn("Discord avatar unavailable (HTTP {})", lastStatus);
        } else {
            logFailure(lastError, lastStatus);
        }
        return false;
    }

    private void logFailure(Exception error, Integer status) {
        if (status != null) {
            LookStarClient.LOGGER.warn("Discord avatar unavailable (HTTP {})", status);
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastFailLog < FAIL_LOG_COOLDOWN_MS) return;
        lastFailLog = now;
        LookStarClient.LOGGER.warn("Discord avatar download failed", error);
    }

    private void processPng(byte[] data) {
        destroyGif();

        NativeImage image;
        try {
            image = NativeImage.read(new ByteArrayInputStream(data));
        } catch (Exception e) {
            return;
        }

        Minecraft.getInstance().execute(() -> {
            try {
                Minecraft.getInstance().getTextureManager().register(AVATAR_ID, new AvatarTexture(image));
                registered = true;
            } catch (Throwable t) {
                image.close();
            }
        });
    }

    private void processGif(byte[] data) {
        destroyGif();
        currentGif = new GifTexture(new ByteArrayInputStream(data));
        registered = true;
    }

    public Identifier getAvatarIdentifier() {
        if (!registered) return null;

        GifTexture gif = currentGif;
        if (gif != null) {
            Identifier frame = gif.currentFrame();
            if (frame != null) return frame;
        }
        return AVATAR_ID;
    }

    public boolean isAnimated() {
        GifTexture gif = currentGif;
        return gif != null && gif.isLoaded();
    }

    public GifTexture getGif() {
        return currentGif;
    }

    public String getDiscordUsername() {
        return discordUsername;
    }

    private void destroyGif() {
        GifTexture old = currentGif;
        currentGif = null;
        if (old != null) {
            old.destroy();
        }
    }

    public void clear() {
        destroyGif();
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().getTextureManager().release(AVATAR_ID));
        registered = false;
        lastUserId = null;
        discordUsername = null;
    }

    private static final class AvatarTexture extends DynamicTexture {
        private AvatarTexture(NativeImage image) {
            super(() -> "lookstar:discord_avatar", image);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }
}