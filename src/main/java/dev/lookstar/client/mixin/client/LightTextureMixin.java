package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.LightTextureHooks;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightTexture.class)
public class LightTextureMixin {

    @Redirect(method = "updateLightTexture", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;vector3fFromRGB24(I)Lorg/joml/Vector3f;"))
    private Vector3f onVector3fFromRGB24(int skyColorRGB) {
        return LightTextureHooks.fromRGB24(skyColorRGB, ARGB.vector3fFromRGB24(skyColorRGB));
    }
}
