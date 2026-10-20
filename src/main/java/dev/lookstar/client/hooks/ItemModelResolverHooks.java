package dev.lookstar.client.hooks;

import dev.lookstar.client.module.impl.visual.ItemReplacerModule;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class ItemModelResolverHooks {

    private ItemModelResolverHooks() {
    }

    public static void updateForLivingEnd(@NonNull ItemStackRenderState state, @NonNull ItemStack stack, @NonNull ItemDisplayContext displayContext, @Nullable LivingEntity entity) {
        ItemReplacerModule.captureForRender(state, stack, displayContext, entity);
    }

    public static void updateForNonLivingEnd(@NonNull ItemStackRenderState state, @NonNull ItemStack stack, @NonNull ItemDisplayContext displayContext, @Nullable Entity entity) {
        if (entity instanceof LivingEntity living) {
            ItemReplacerModule.captureForRender(state, stack, displayContext, living);
        }
    }

    public static void updateForTopItemEnd(@NonNull ItemStackRenderState state, @NonNull ItemStack stack, @NonNull ItemDisplayContext displayContext, @Nullable ItemOwner owner, int seed) {
        if (owner == null) {
            return;
        }

        LivingEntity entity = owner.asLivingEntity();
        if (entity != null) {
            ItemReplacerModule.captureForRender(state, stack, displayContext, entity);
        }
    }
}
