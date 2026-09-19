package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;

public interface TargetESPRenderer {
    void render(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, float hurtProgress, int c1, int c2, int c3);

    default void renderFragments(PoseStack stack, MultiBufferSource provider, float partialTicks) {
    }
}