package dev.lookstar.client.hooks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.module.impl.visual.ItemPhysicModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.NonNull;

import java.util.WeakHashMap;

public final class ItemEntityRendererHooks {

    private static final WeakHashMap<ItemEntityRenderState, Boolean> GROUND_STATES = new WeakHashMap<>();
    private static ItemEntityRenderState currentState;

    private ItemEntityRendererHooks() {
    }

    public static void extractStart(@NonNull ItemEntity entity, @NonNull ItemEntityRenderState state) {
        GROUND_STATES.put(state, entity.onGround());
    }

    public static void translateGround(
            @NonNull PoseStack matrices,
            float x,
            float y,
            float z,
            @NonNull ItemEntityRenderState state
    ) {
        currentState = state;

        ItemPhysicModule module = ItemPhysicModule.getInstance();

        if (module == null || !module.isState()) {
            matrices.translate(x, y, z);
            return;
        }

        AABB box = state.item.getModelBoundingBox();

        float offset = -(float) box.minY + 0.0625F;
        matrices.translate(x, offset, z);
    }

    public static void submitMultiple(
            @NonNull PoseStack matrices,
            @NonNull SubmitNodeCollector collector,
            int light,
            @NonNull ItemClusterRenderState stackState,
            @NonNull RandomSource random,
            @NonNull AABB box
    ) {
        ItemPhysicModule module = ItemPhysicModule.getInstance();
        ItemEntityRenderState state = currentState;

        if (module != null && module.isState() && state != null) {
            float age = state.ageInTicks;
            float offset = state.bobOffset;

            boolean onGround = GROUND_STATES.getOrDefault(state, false);

            float vanillaRotation = ItemEntity.getSpin(age, offset);

            matrices.mulPose(Axis.YP.rotation(-vanillaRotation));

            if (onGround) {
                matrices.mulPose(Axis.XP.rotationDegrees(90F));

                float yOffset = (float) box.getYsize() / 2.0F;
                matrices.translate(0, -yOffset + 0.0625F, 0);
            } else {
                float spinSpeed = 15.0F;
                float itemRotation = (age * spinSpeed + offset * 360F) % 360F;
                matrices.mulPose(Axis.XP.rotationDegrees(itemRotation));
            }
        }

        ItemEntityRenderer.submitMultipleFromCount(matrices, collector, light, stackState, random, box);
    }
}
