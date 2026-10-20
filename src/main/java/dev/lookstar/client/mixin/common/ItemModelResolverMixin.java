package dev.lookstar.client.mixin.common;

import dev.lookstar.client.hooks.ItemModelResolverHooks;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public class ItemModelResolverMixin {

    @Inject(method = "updateForLiving", at = @At("RETURN"))
    private void lookstar$captureForLiving(ItemStackRenderState state, ItemStack stack, ItemDisplayContext displayContext, LivingEntity entity, CallbackInfo ci) {
        ItemModelResolverHooks.updateForLivingEnd(state, stack, displayContext, entity);
    }

    @Inject(method = "updateForNonLiving", at = @At("RETURN"))
    private void lookstar$captureForNonLiving(ItemStackRenderState state, ItemStack stack, ItemDisplayContext displayContext, Entity entity, CallbackInfo ci) {
        ItemModelResolverHooks.updateForNonLivingEnd(state, stack, displayContext, entity);
    }

    @Inject(method = "updateForTopItem", at = @At("RETURN"))
    private void lookstar$captureForTopItem(ItemStackRenderState state, ItemStack stack, ItemDisplayContext displayContext, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
        ItemModelResolverHooks.updateForTopItemEnd(state, stack, displayContext, owner, seed);
    }
}
