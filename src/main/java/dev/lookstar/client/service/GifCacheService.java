package dev.lookstar.client.service;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.render.texture.gif.GifTexture;
import dev.lookstar.client.render.texture.gif.GifTextureStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jspecify.annotations.NonNull;

import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class GifCacheService implements ResourceManagerReloadListener {

    private final Map<Identifier, GifTexture> gifCache = new ConcurrentHashMap<>();

    public void preloadGifs() {
        Minecraft.getInstance().execute(() -> {
            loadGif(GifTextureStorage.SETTING_GIF);
            loadGif(GifTextureStorage.EVENTS_GIF);
            // loadGif(GifTextureStorage.ANOTHER_GIF);

            LookStarClient.LOGGER.info("GifCacheService preloaded {} gifs.", gifCache.size());
        });
    }

    private void loadGif(Identifier location) {
        try {
            var resourceOptional = Minecraft.getInstance().getResourceManager().getResource(location);
            if (resourceOptional.isPresent()) {
                try (InputStream inputStream = resourceOptional.get().open()) {
                    GifTexture gifTexture = new GifTexture(inputStream);
                    gifCache.put(location, gifTexture);
                }
            } else {
                LookStarClient.LOGGER.error("Gif resource not found: {}", location);
            }
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to load gif texture: {}", location, e);
        }
    }

    public GifTexture getGif(Identifier location) {
        return gifCache.get(location);
    }

    public void clearCache() {
        for (GifTexture texture : gifCache.values()) {
            if (texture != null) {
                texture.destroy();
            }
        }
        gifCache.clear();
        LookStarClient.LOGGER.info("GifCacheService cleared cache.");
    }

    @Override
    public void onResourceManagerReload(@NonNull ResourceManager resourceManager) {
        clearCache();
        preloadGifs();
    }
}