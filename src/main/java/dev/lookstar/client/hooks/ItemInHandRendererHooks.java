package dev.lookstar.client.hooks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.item.HeldItemRenderEvent;
import dev.lookstar.client.event.payload.render.item.HeldItemSwingEvent;
import dev.lookstar.client.event.payload.render.item.HeldItemTickEvent;
import dev.lookstar.client.event.payload.render.item.HeldItemTransformEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class ItemInHandRendererHooks {

    private static boolean richCustomAnimation;

    private ItemInHandRendererHooks() {
    }

    public interface HeldItemApplicator {
        void apply(@NonNull ItemStack mainHand, @NonNull ItemStack offHand);
    }

    public static void tickEnd(
            @NonNull ItemStack mainHandStack,
            @NonNull ItemStack offHandStack,
            @NonNull HeldItemApplicator applicator
    ) {
        HeldItemTickEvent event = new HeldItemTickEvent(mainHandStack, offHandStack);
        LookStarClient.getInstance().getEventBus().post(event);
        applicator.apply(event.getMainHand(), event.getOffHand());
    }

    public static void wrapArmWithItem(
            @NonNull ItemInHandRenderer instance,
            @Nullable AbstractClientPlayer player,
            float tickDelta,
            float pitch,
            @Nullable InteractionHand hand,
            float swingProgress,
            @Nullable ItemStack stack,
            float equipProgress,
            @NonNull PoseStack matrices,
            @NonNull SubmitNodeCollector collector,
            int light,
            @NonNull Operation<Void> original
    ) {
        HeldItemRenderEvent event = armWithItemEvent(player, stack, hand);

        original.call(instance, event.getPlayer(), tickDelta, pitch, event.getHand(), swingProgress, event.getStack(), equipProgress, matrices, collector, light);
    }

    public static void transformHeldItem(@NonNull PoseStack matrices, @NonNull ItemStack stack, @NonNull InteractionHand hand) {
        HeldItemTransformEvent event = new HeldItemTransformEvent(matrices, stack, hand);
        LookStarClient.getInstance().getEventBus().post(event);

        float scale = event.getScale();

        if (scale != 1.0F) {
            matrices.scale(scale, scale, scale);
        }
    }

    public static void wrapApplyItemArmTransform(
            @Nullable AbstractClientPlayer player,
            @Nullable InteractionHand hand,
            float swingProgress,
            @NonNull ItemInHandRenderer instance,
            @NonNull PoseStack matrices,
            @NonNull HumanoidArm arm,
            float equipProgress,
            @NonNull Operation<Void> original
    ) {
        boolean isUsingItem = player != null && hand != null && player.isUsingItem() && player.getUsedItemHand() == hand;

        if (isUsingItem) {
            richCustomAnimation = false;
            original.call(instance, matrices, arm, equipProgress);
            return;
        }

        HeldItemSwingEvent event = new HeldItemSwingEvent(matrices, hand, swingProgress);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            richCustomAnimation = true;
            return;
        }

        richCustomAnimation = false;
        original.call(instance, matrices, arm, equipProgress);
    }

    public static void wrapSwingArm(
            @NonNull ItemInHandRenderer instance,
            float swingProgress,
            @NonNull PoseStack matrices,
            int armX,
            @Nullable HumanoidArm arm,
            @NonNull Operation<Void> original
    ) {
        if (!richCustomAnimation) {
            original.call(instance, swingProgress, matrices, armX, arm);
        }
    }

    @NonNull
    private static HeldItemRenderEvent armWithItemEvent(@Nullable AbstractClientPlayer player, @Nullable ItemStack stack, @Nullable InteractionHand hand) {
        HeldItemRenderEvent event = new HeldItemRenderEvent(player, stack, hand);
        LookStarClient.getInstance().getEventBus().post(event);
        return event;
    }
}
