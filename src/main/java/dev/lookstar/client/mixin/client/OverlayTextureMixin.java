package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.textures.GpuTextureView;
import dev.lookstar.client.hooks.OverlayTextureHooks;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OverlayTexture.class)
public class OverlayTextureMixin {

    @Shadow
    @Final
    private DynamicTexture texture;

    @Inject(method = "getTextureView", at = @At("HEAD"))
    private void lookstar$updateOverlayColor(CallbackInfoReturnable<GpuTextureView> cir) {
        OverlayTextureHooks.textureViewStart(this.texture);
    }
}
