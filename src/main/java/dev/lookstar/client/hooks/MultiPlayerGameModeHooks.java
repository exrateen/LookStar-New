package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.player.BlockDamageEvent;
import dev.lookstar.client.event.payload.render.AttackEvent;
import dev.lookstar.client.event.payload.render.ContainerClickEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ClickType;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class MultiPlayerGameModeHooks {

    private MultiPlayerGameModeHooks() {
    }

    public static void inventoryMouseClickStart(int slotIndex, int button, @Nullable ClickType clickType, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ContainerClickEvent event = new ContainerClickEvent(slotIndex, button, clickType);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static void attackStart(@Nullable Entity entity, @NonNull CallbackInfo ci) {
        if (!LookStarClient.isInitialized() || entity == null) {
            return;
        }

        AttackEvent event = new AttackEvent(entity, true, entity.position());
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            ci.cancel();
        }
    }

    public static void attackEnd(@Nullable Entity entity) {
        if (!LookStarClient.isInitialized() || entity == null) {
            return;
        }

        AttackEvent event = new AttackEvent(entity, false, entity.position());
        LookStarClient.getInstance().getEventBus().post(event);
    }

    public static void destroyBlockStart(@NonNull BlockPos blockPos, @Nullable Direction direction, @NonNull CallbackInfoReturnable<Boolean> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        BlockDamageEvent event = new BlockDamageEvent(blockPos, direction);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }
}
