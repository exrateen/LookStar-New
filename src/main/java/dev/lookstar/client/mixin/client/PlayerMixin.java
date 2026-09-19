package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
 
@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void onTickHead(CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player) {
            LookStarClient.getInstance().getEventBus().post(new LocalPlayerTickEvent(player, LocalPlayerTickEvent.Stage.PRE));
        }
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTickTail(CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer player) {
            LookStarClient.getInstance().getEventBus().post(new LocalPlayerTickEvent(player, LocalPlayerTickEvent.Stage.POST));
        }
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void onAttackPre(Entity entity, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer) {
            LookStarClient.getInstance().getEventBus().post(new PlayerAttackEvent(entity, PlayerAttackEvent.Stage.PRE));
        }
    }

    @Inject(method = "attack", at = @At("TAIL"))
    private void onAttackPost(Entity entity, CallbackInfo ci) {
        if ((Object) this instanceof LocalPlayer) {
            LookStarClient.getInstance().getEventBus().post(new PlayerAttackEvent(entity, PlayerAttackEvent.Stage.POST));
        }
    }
}
