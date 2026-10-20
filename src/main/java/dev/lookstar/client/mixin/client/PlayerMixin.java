package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.PlayerHooks;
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
        PlayerHooks.tickStart((Player) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void onTickTail(CallbackInfo ci) {
        PlayerHooks.tickEnd((Player) (Object) this);
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void onAttackPre(Entity entity, CallbackInfo ci) {
        PlayerHooks.attackStart((Player) (Object) this, entity);
    }

    @Inject(method = "attack", at = @At("TAIL"))
    private void onAttackPost(Entity entity, CallbackInfo ci) {
        PlayerHooks.attackEnd((Player) (Object) this, entity);
    }
}
