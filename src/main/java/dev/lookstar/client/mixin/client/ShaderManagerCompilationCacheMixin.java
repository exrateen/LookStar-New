package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.shaders.ShaderType;
import dev.lookstar.client.render.shader.LookStarShaderLoader;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(targets = "net.minecraft.client.renderer.ShaderManager$CompilationCache")
public abstract class ShaderManagerCompilationCacheMixin {
    @Inject(method = "getShaderSource", at = @At("HEAD"), cancellable = true)
    private void lookstar$getShaderSource(Identifier id, ShaderType type, CallbackInfoReturnable<String> cir) {
        String source = LookStarShaderLoader.get(id, type);
        if (source != null) {
            cir.setReturnValue(source);
        }
    }
}
