package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.render.world.WorldRenderQueue;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;

public class CircleRenderer implements TargetESPRenderer {
    private static final int HURT_COLOR = 0xFFFF0000;

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (hurtProgress > 0) {
            c1 = ColorUtil.lerpColor(c1, HURT_COLOR, hurtProgress);
            c2 = ColorUtil.lerpColor(c2, HURT_COLOR, hurtProgress);
        }
        WorldRenderQueue.drawCircle(stack, target, alpha, hurtProgress, c1, c2);
    }
}
