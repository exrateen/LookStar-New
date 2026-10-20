package dev.lookstar.client.hooks;

import com.mojang.blaze3d.shaders.ShaderType;
import dev.lookstar.client.render.shader.LookStarShaderLoader;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class ShaderManagerHooks {

    private ShaderManagerHooks() {
    }

    public static void prepareEnd() {
        LookStarShaderLoader.reload();
    }

    public static void getShaderStart(@NonNull Identifier id, @NonNull ShaderType type, @NonNull CallbackInfoReturnable<String> cir) {
        String source = LookStarShaderLoader.get(id, type);

        if (source != null) {
            cir.setReturnValue(source);
        }
    }
}
