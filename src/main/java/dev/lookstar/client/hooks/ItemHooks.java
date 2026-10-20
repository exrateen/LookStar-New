package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.item.ItemMaxStackSizeEvent;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class ItemHooks {

    private ItemHooks() {
    }

    public static void defaultMaxStackSizeStart(@NonNull Item item, @NonNull CallbackInfoReturnable<Integer> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ItemMaxStackSizeEvent event = new ItemMaxStackSizeEvent(item);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(event.getMaxStackSize());
        }
    }
}
