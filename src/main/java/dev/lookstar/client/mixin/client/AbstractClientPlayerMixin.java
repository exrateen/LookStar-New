package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.PlayerSkinEvent;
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
        if (!LookStarClient.isInitialized()) {
            return;
        }

        PlayerSkinEvent event = new PlayerSkinEvent((AbstractClientPlayer) (Object) this, cir.getReturnValue());
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.getSkin() != event.getOriginalSkin()) {
            cir.setReturnValue(event.getSkin());
        }
    }
}
