package dev.lookstar.client.hooks;

import com.mojang.blaze3d.platform.NativeImage;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.DamageOverlayColorEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import org.jspecify.annotations.NonNull;

public final class OverlayTextureHooks {

    private static final int VANILLA_RED = ((0xFF - 77) << 24) | (255 << 16);
    private static int lastUsedColor = -1;

    private OverlayTextureHooks() {
    }

    public static void textureViewStart(@NonNull DynamicTexture texture) {
        int targetColor = VANILLA_RED;

        if (LookStarClient.isInitialized()) {
            DamageOverlayColorEvent event = new DamageOverlayColorEvent(VANILLA_RED);
            LookStarClient.getInstance().getEventBus().post(event);
            targetColor = event.getColor();
        }

        if (targetColor == lastUsedColor) {
            return;
        }

        NativeImage image = texture.getPixels();
        if (image == null) {
            return;
        }

        for (int y = 0; y < 8; ++y) {
            for (int x = 0; x < 16; ++x) {
                image.setPixel(x, y, targetColor);
            }
        }

        texture.upload();
        lastUsedColor = targetColor;
    }
}
