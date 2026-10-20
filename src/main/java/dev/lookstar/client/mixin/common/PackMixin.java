package dev.lookstar.client.mixin.common;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.lookstar.client.hooks.PackHooks;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Pack.class)
public class PackMixin {

    @ModifyReturnValue(method = "isFixedPosition", at = @At("RETURN"))
    private boolean isFixedPosition(boolean original) {
        return PackHooks.isFixedPosition();
    }
}
