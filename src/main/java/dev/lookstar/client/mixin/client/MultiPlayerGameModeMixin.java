package dev.lookstar.client.mixin.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.player.BlockDamageEvent;
import dev.lookstar.client.event.payload.render.AttackEvent;
import dev.lookstar.client.event.payload.render.ContainerClickEvent;
import dev.lookstar.client.module.impl.utilities.fakeplayer.FakePlayerEntity;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public class MultiPlayerGameModeMixin {

    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void onHandleInventoryMouseClick(int containerId, int slotId, int button, ClickType clickType, net.minecraft.world.entity.player.Player player, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ContainerClickEvent event = new ContainerClickEvent(
                slotId,
                button,
                clickType
        );

        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void onAttackPre(Player player, Entity target, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) return;

        AttackEvent event = new AttackEvent(target, true, target.position());
        LookStarClient.getInstance().getEventBus().post(event);
        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void onAttackPost(Player player, Entity target, CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }
        AttackEvent event = new AttackEvent(target, false, target.position());
        LookStarClient.getInstance().getEventBus().post(event);
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void onAttack(Player player, Entity target, CallbackInfo ci) {
        if (target instanceof FakePlayerEntity) {
            ((FakePlayerEntity) target).handleAttack(player.damageSources().playerAttack(player), 1.0f);
            ci.cancel();
        }
    }
    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void onInteract(Player player, Entity entity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (entity instanceof FakePlayerEntity) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "interactAt", at = @At("HEAD"), cancellable = true)
    private void onInteractAt(Player player, Entity entity, EntityHitResult hitResult, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (entity instanceof FakePlayerEntity) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }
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