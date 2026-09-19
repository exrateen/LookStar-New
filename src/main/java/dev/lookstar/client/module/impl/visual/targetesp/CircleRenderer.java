package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

public class CircleRenderer implements TargetESPRenderer {
    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (hurtProgress > 0) {
            c1 = lerpRed(c1, hurtProgress);
            c2 = lerpRed(c2, hurtProgress);
        }
        WorldRenderQueue.drawCircle(stack, target, alpha, hurtProgress, c1, c2);
    }

    private static int lerpRed(int color, float t) {
        int a = (int) Mth.lerp(t, (color >> 24) & 255, 255);
        int r = (int) Mth.lerp(t, (color >> 16) & 255, 255);
        int g = (int) Mth.lerp(t, (color >> 8) & 255, 0);
        int b = (int) Mth.lerp(t, color & 255, 0);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
