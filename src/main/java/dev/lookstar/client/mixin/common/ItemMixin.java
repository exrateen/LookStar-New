package dev.lookstar.client.mixin.common;

import dev.lookstar.client.hooks.ItemHooks;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemMixin {

    @Inject(method = "getDefaultMaxStackSize", at = @At("HEAD"), cancellable = true)
    private void exr$overridePotionMaxCount(CallbackInfoReturnable<Integer> cir) {
        ItemHooks.defaultMaxStackSizeStart((Item) (Object) this, cir);
    }
}
