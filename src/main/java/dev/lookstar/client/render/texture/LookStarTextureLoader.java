package dev.lookstar.client.render.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.lookstar.client.LookStarClient;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

public final class LookStarTextureLoader {
    private static final Identifier LOOKSTAR_CAPE = texture("capes/lookstar_cape.png");
    private static final Set<Identifier> SMOOTH_TEXTURES = Set.of(LOOKSTAR_CAPE);
    private static final List<Identifier> TEXTURES = List.of(
            LOOKSTAR_CAPE,
            texture("effects/rings/bold_ring.png"),
            texture("effects/rings/bold_ring_alt.png"),
            texture("effects/rings/circle_ring.png"),
            texture("effects/rings/jump_ring.png"),
            texture("effects/rings/lookstar_ring.png"),
            texture("effects/rings/portal_ring.png"),
            texture("effects/rings/ring_glow.png"),
            texture("effects/target_marker/bo_marker.png"),
            texture("effects/target_marker/capture_marker.png"),
            texture("effects/target_marker/chain_ring.png"),
            texture("effects/target_marker/ghost_particle.png"),
            texture("effects/target_marker/jeka_marker.png"),
            texture("effects/target_marker/rhombus_marker.png"),
            texture("effects/target_marker/target_marker.png"),
            texture("particles/world/bloom.png"),
            texture("particles/world/bloom_sample.png"),
            texture("particles/world/crown.png"),
            texture("particles/world/cube_blast.png"),
            texture("particles/world/dollar.png"),
            texture("particles/world/heart.png"),
            texture("particles/world/lightning.png"),
            texture("particles/world/line.png"),
            texture("particles/world/rhombus.png"),
            texture("particles/world/snowflake.png"),
            texture("particles/world/star.png"),
            texture("particles/world/star_alt.png"),
            texture("particles/world/triangle.png")
    );

    private LookStarTextureLoader() {
    }

    public static void registerAll(TextureManager textureManager) {
        int loaded = 0;

        for (Identifier id : TEXTURES) {
            if (register(textureManager, id)) {
                loaded++;
            }
        }

        LookStarClient.LOGGER.info("Loaded {} LookStar textures", loaded);
    }

    private static boolean register(TextureManager textureManager, Identifier id) {
        String path = "assets/" + id.getNamespace() + "/" + id.getPath();

        try (InputStream stream = LookStarTextureLoader.class.getClassLoader().getResourceAsStream(path)) {
            if (stream == null) {
                LookStarClient.LOGGER.error("Missing LookStar texture {}", path);
                return false;
            }

            NativeImage image = NativeImage.read(stream);
            textureManager.register(id, new LookStarDynamicTexture(id::toString, image, SMOOTH_TEXTURES.contains(id)));
            return true;
        } catch (IOException e) {
            LookStarClient.LOGGER.error("Failed to load LookStar texture {}", id, e);
            return false;
        }
    }

    private static Identifier texture(String path) {
        return Identifier.fromNamespaceAndPath(LookStarClient.MOD_ID, "textures/" + path);
    }

    private static final class LookStarDynamicTexture extends DynamicTexture {
        private LookStarDynamicTexture(Supplier<String> name, NativeImage image, boolean smooth) {
            super(name, image);
            if (smooth) {
                sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            }
        }
    }
}
