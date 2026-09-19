package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.module.impl.visual.ItemPhysicModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.WeakHashMap;

 
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    @Unique
    private static final WeakHashMap<ItemEntityRenderState, Boolean> GROUND_MAP = new WeakHashMap<>();

    @Unique
    private ItemEntityRenderState currentState;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("HEAD"))
    private void captureGroundState(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
        GROUND_MAP.put(state, entity.onGround());
    }

    @Redirect(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V", ordinal = 0))
    private void redirectTranslate(PoseStack matrices, float x, float y, float z, ItemEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {

        currentState = state;

        ItemPhysicModule module = ItemPhysicModule.getInstance();

        if (module != null && module.isState()) {

            AABB box = state.item.getModelBoundingBox();

            float offset = -((float) box.minY) + 0.0625F;

            matrices.translate(x, offset, z);

            return;
        }

        matrices.translate(x, y, z);
    }

    @Redirect(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V"))
    private void redirectRender(PoseStack matrices, SubmitNodeCollector collector, int light, ItemClusterRenderState stackState, RandomSource random, AABB box) {

        ItemPhysicModule module = ItemPhysicModule.getInstance();

        if (module != null && module.isState() && currentState != null) {

            float age = currentState.ageInTicks;
            float offset = currentState.bobOffset;

            boolean onGround = GROUND_MAP.getOrDefault(currentState, false);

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