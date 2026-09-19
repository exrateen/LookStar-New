//package dev.lookstar.client.hud.elements.music;
//
//import com.mojang.blaze3d.platform.NativeImage;
//import com.mojang.blaze3d.systems.RenderSystem;
//import com.mojang.blaze3d.textures.FilterMode;
//import dev.lookstar.client.LookStarClient;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.renderer.texture.DynamicTexture;
//import net.minecraft.resources.Identifier;
//
//import java.io.ByteArrayInputStream;
//import java.util.Arrays;
//import java.util.concurrent.atomic.AtomicInteger;
//
///**
// * Обложка текущего трека как динамическая текстура lookstar:textures/hud/music_artwork.
// * PNG приходит из медиа-сессии (MediaInfo.getArtworkPng), декодируется в фоновом
// * потоке, регистрация текстуры выполняется в render-потоке.
// */
//public final class MusicArtworkTexture {
//
//    public static final Identifier ARTWORK_ID =
//            Identifier.fromNamespaceAndPath(LookStarClient.MOD_ID, "textures/hud/music_artwork");
//
//    private static final AtomicInteger lastHash = new AtomicInteger(0);
//    private static volatile boolean registered;
//
//    private MusicArtworkTexture() {
//    }
//
//    public static boolean hasArtwork() {
//        return registered;
//    }
//
//    /** Вызывается из фонового потока опроса медиа-сессий. */
//    public static void update(byte[] png) {
//        if (png == null || png.length == 0) return;
//
//        int hash = Arrays.hashCode(png);
//        if (hash == lastHash.get()) return;
//
//        NativeImage image;
//        try {
//            image = NativeImage.read(new ByteArrayInputStream(png));
//        } catch (Throwable ignored) {
//            return;
//        }
//
//        Minecraft.getInstance().execute(() -> {
//            try {
//                Minecraft.getInstance().getTextureManager().register(ARTWORK_ID, new ArtworkTexture(image));
//                lastHash.set(hash);
//                registered = true;
//            } catch (Throwable t) {
//                image.close();
//            }
//        });
//    }
//
//    public static void reset() {
//        registered = false;
//        lastHash.set(0);
//    }
//
//    private static final class ArtworkTexture extends DynamicTexture {
//        private ArtworkTexture(NativeImage image) {
//            super(() -> "music_artwork", image);
//            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
//        }
//    }
//}
