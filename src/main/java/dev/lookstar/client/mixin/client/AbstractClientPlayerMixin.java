package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.AbstractClientPlayerHooks;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public class AbstractClientPlayerMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void lookstar$replaceCape(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayerHooks.getSkinEnd((AbstractClientPlayer) (Object) this, cir.getReturnValue(), cir);
    }
}
