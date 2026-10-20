package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.MultiPlayerGameModeHooks;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {

    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void onHandleInventoryMouseClick(int i, int j, int k, ClickType clickType, Player player, CallbackInfo ci) {
        MultiPlayerGameModeHooks.inventoryMouseClickStart(j, k, clickType, ci);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void onAttackPre(Player player, Entity entity, CallbackInfo ci) {
        MultiPlayerGameModeHooks.attackStart(entity, ci);
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void onAttackPost(Player player, Entity entity, CallbackInfo ci) {
        MultiPlayerGameModeHooks.attackEnd(entity);
    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void onStartDestroyBlock(BlockPos blockPos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        MultiPlayerGameModeHooks.destroyBlockStart(blockPos, direction, cir);
    }

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void onContinueDestroyBlock(BlockPos blockPos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        MultiPlayerGameModeHooks.destroyBlockStart(blockPos, direction, cir);
    }
}
