package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.PlayerSkinEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class AbstractClientPlayerHooks {

    private AbstractClientPlayerHooks() {
    }

    public static void getSkinEnd(
            @NonNull AbstractClientPlayer player,
            @Nullable PlayerSkin currentSkin,
            @NonNull CallbackInfoReturnable<PlayerSkin> cir
    ) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        PlayerSkinEvent event = new PlayerSkinEvent(player, currentSkin);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.getSkin() != event.getOriginalSkin()) {
            cir.setReturnValue(event.getSkin());
        }
    }
}
