package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.textures.GpuTextureView;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.DamageOverlayColorEvent;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(OverlayTexture.class)
public class OverlayTextureMixin {

    @Unique
    private static final int VANILLA_RED = ((0xFF - 77) << 24) | (255 << 16);
    @Shadow
    @Final
    private DynamicTexture texture;
    @Unique
    private int lastUsedColor = -1;

    @Inject(method = "getTextureView", at = @At("HEAD"))
    private void lookstar$updateOverlayColor(CallbackInfoReturnable<GpuTextureView> cir) {
        int targetColor = VANILLA_RED;

        if (LookStarClient.isInitialized()) {
            DamageOverlayColorEvent event = new DamageOverlayColorEvent(VANILLA_RED);
            LookStarClient.getInstance().getEventBus().post(event);
            targetColor = event.getColor();
        }

        if (targetColor == lastUsedColor) {
            return;
        }

        var image = this.texture.getPixels();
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
