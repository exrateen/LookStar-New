package dev.lookstar.client.service;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.firstdark.rpc.models.User;
import dev.lookstar.client.LookStarClient;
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

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    private static final ExecutorService DOWNLOAD_EXECUTOR =
            Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "LookStar-DiscordAvatar");
                t.setDaemon(true);
                return t;
            });

    private volatile GifTexture currentGif;
    private volatile boolean registered;
    private volatile String lastUserId;
    private volatile String discordUsername;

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

        if (avatarHash == null || avatarHash.isEmpty()) {
            loadDefaultAvatar();
            return;
        }

        String ext = avatarHash.startsWith("a_") ? "gif" : "png";
        String url = "https://cdn.discordapp.com/avatars/" + userId + "/" + avatarHash + "." + ext;

        DOWNLOAD_EXECUTOR.submit(() -> downloadAndProcess(url, avatarHash));
    }

    private void loadDefaultAvatar() {
        // У Discord в новой системе сброшен дискриминатор, используем дефолтную иконку (индекс 0)
        String url = "https://cdn.discordapp.com/embed/avatars/0.png";
        DOWNLOAD_EXECUTOR.submit(() -> downloadAndProcess(url, ""));
    }

    private void downloadAndProcess(String url, String avatarHash) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();

            HttpResponse<byte[]> response = HTTP.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) return;

            byte[] data = response.body();
            if (data == null || data.length == 0) return;

            if (avatarHash.startsWith("a_")) {
                processGif(data);
            } else {
                processPng(data);
            }
        } catch (Exception e) {
            LookStarClient.LOGGER.warn("Discord avatar download failed", e);
        }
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
