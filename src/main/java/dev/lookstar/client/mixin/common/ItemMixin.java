package dev.lookstar.client.mixin.common;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.item.ItemMaxStackSizeEvent;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

 
@Mixin(Item.class)
public abstract class ItemMixin {

    @Inject(method = "getDefaultMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void exr$overridePotionMaxCount(CallbackInfoReturnable<Integer> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ItemMaxStackSizeEvent event = new ItemMaxStackSizeEvent((Item) (Object) this);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(event.getMaxStackSize());
        }
    }
}
