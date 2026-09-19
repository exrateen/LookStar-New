package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.player.BlockDamageEvent;
import dev.lookstar.client.event.payload.render.AttackEvent;
import dev.lookstar.client.event.payload.render.ContainerClickEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {

    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void onHandleInventoryMouseClick(int i, int j, int k, ClickType clickType, Player player, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ContainerClickEvent event = new ContainerClickEvent(j, k, clickType);

        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void onAttackPre(Player player, Entity entity, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) return;

        AttackEvent event = new AttackEvent(entity, true, entity.position());
        LookStarClient.getInstance().getEventBus().post(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void onAttackPost(Player player, Entity entity, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }
        AttackEvent event = new AttackEvent(entity, false, entity.position());
        LookStarClient.getInstance().getEventBus().post(event);
    }

//    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
//    private void onAttack(Player player, Entity entity, CallbackInfo ci) {
//        if (entity instanceof FakePlayerEntity) {
//            ci.cancel();
//        }
//    }
//    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
//    private void onInteract(Player player, Entity entity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
//        if (entity instanceof FakePlayerEntity) {
//            cir.setReturnValue(InteractionResult.PASS);
//        }
//    }
//
//    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
//    private void onInteractAt(Player player, Entity entity, EntityHitResult hitResult, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
//        if (entity instanceof FakePlayerEntity) {
//            cir.setReturnValue(InteractionResult.PASS);
//        }
//    }

    @Inject(method = "startDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void onStartDestroyBlock(BlockPos blockPos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (postBlockDamageEvent(blockPos, direction)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "continueDestroyBlock", at = @At("HEAD"), cancellable = true)
    private void onContinueDestroyBlock(BlockPos blockPos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (postBlockDamageEvent(blockPos, direction)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private boolean postBlockDamageEvent(BlockPos pos, Direction direction) {
        BlockDamageEvent event = new BlockDamageEvent(pos, direction);
        LookStarClient.getInstance().getEventBus().post(event);

        return event.isCancelled();
    }
}