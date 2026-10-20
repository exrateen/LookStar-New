package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.shaders.ShaderType;
import dev.lookstar.client.hooks.ShaderManagerHooks;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {

    @Inject(method = "prepare", at = @At("RETURN"))
    private void lookstar$reloadShaderSources(ResourceManager resourceManager, ProfilerFiller profiler, CallbackInfoReturnable<ShaderManager.Configs> cir) {
        ShaderManagerHooks.prepareEnd();
    }

    @Inject(method = "getShader", at = @At("HEAD"), cancellable = true)
    private void lookstar$getShaderSource(Identifier id, ShaderType type, CallbackInfoReturnable<String> cir) {
        ShaderManagerHooks.getShaderStart(id, type, cir);
    }
}
