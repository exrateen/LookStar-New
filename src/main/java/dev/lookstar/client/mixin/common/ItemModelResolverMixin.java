package dev.lookstar.client.mixin.common;

import dev.lookstar.client.module.impl.visual.ItemReplacerModule;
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
        ItemReplacerModule.captureForRender(state, stack, displayContext, entity);
    }

    @Inject(method = "updateForNonLiving", at = @At("RETURN"))
    private void lookstar$captureForNonLiving(ItemStackRenderState state, ItemStack stack, ItemDisplayContext displayContext, Entity entity, CallbackInfo ci) {
        if (entity instanceof LivingEntity living) {
            ItemReplacerModule.captureForRender(state, stack, displayContext, living);
        }
    }

    @Inject(method = "updateForTopItem", at = @At("RETURN"))
    private void lookstar$captureForTopItem(ItemStackRenderState state, ItemStack stack, ItemDisplayContext displayContext, Level level, ItemOwner owner, int seed, CallbackInfo ci) {
        if (owner == null) return;
        LivingEntity entity = owner.asLivingEntity();
        if (entity != null) {
            ItemReplacerModule.captureForRender(state, stack, displayContext, entity);
        }
    }
}
