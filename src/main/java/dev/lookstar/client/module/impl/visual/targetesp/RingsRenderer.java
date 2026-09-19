package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

import java.util.function.Supplier;

public class RingsRenderer implements TargetESPRenderer {
    private final Supplier<Float> ringSpeed;

    public RingsRenderer(Supplier<Float> ringSpeed) {
        this.ringSpeed = ringSpeed;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target,
                       float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (alpha <= 0.001F || target == null) return;

        int hurtTicks = target.hurtTime;
        float hurtPC = (float) Math.sin(hurtTicks * (Math.PI / 10.0));
        int redColor = ColorUtil.getColor(255, 100, 100, (int) (255.0F * alpha));

        double duration = ringSpeed.get().doubleValue();
        double elapsed = System.currentTimeMillis() % duration;
        boolean side = elapsed > duration / 2.0;
        double raw = elapsed / (duration / 2.0);
        raw = side ? raw - 1.0 : 1.0 - raw;
        double progress = raw < 0.5
                ? 2.0 * raw * raw
                : 1.0 - Math.pow(-2.0 * raw + 2.0, 2.0) / 2.0;

        float height2 = target.getBbHeight();
        double eased = (height2 / 1.7) * (progress > 0.5 ? 1.0 - progress : progress) * (side ? -1 : 1) / 0.7;

        stack.pushPose();
        Matrix4f matrix = stack.last().pose();

        float radius = (target.getBbWidth() - 0.1F) + 0.35F - 0.35F * alpha;
        float yBase = (float) (height2 * progress);
        float yTop = (float) (height2 * progress + eased);

        VertexConsumer fillBuf = provider.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS);
        for (int seg = 0; seg < 360; seg++) {
            float a0 = (float) Math.toRadians(seg);
            float a1 = (float) Math.toRadians(seg + 1);
            int c0 = ColorUtil.overCol(ColorUtil.multAlpha(EspUtil.fade(seg, c1), alpha), redColor, hurtPC);
            int c1c = ColorUtil.overCol(ColorUtil.multAlpha(EspUtil.fade(seg, c1), alpha), redColor, hurtPC);
            float x0 = (float) (Math.cos(a0) * radius), z0 = (float) (Math.sin(a0) * radius);
            float x1 = (float) (Math.cos(a1) * radius), z1 = (float) (Math.sin(a1) * radius);
            fillBuf.addVertex(matrix, x0, yBase, z0).setColor(ColorUtil.replAlpha(c0, (int) (120 * alpha)));
            fillBuf.addVertex(matrix, x1, yBase, z1).setColor(ColorUtil.replAlpha(c1c, (int) (120 * alpha)));
            fillBuf.addVertex(matrix, x1, yTop, z1).setColor(ColorUtil.replAlpha(c1c, 0));
            fillBuf.addVertex(matrix, x0, yTop, z0).setColor(ColorUtil.replAlpha(c0, 0));
        }

        VertexConsumer lineBuf = provider.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_LINES);
        for (int seg = 0; seg < 360; seg++) {
            float a0 = (float) Math.toRadians(seg);
            float a1 = (float) Math.toRadians(seg + 1);
            int c = ColorUtil.multAlpha(
                    ColorUtil.overCol(ColorUtil.multBright(EspUtil.fade(1, c1), 0.7F), redColor, hurtPC), alpha);
            lineBuf.addVertex(matrix, (float) (Math.cos(a0) * radius), yBase, (float) (Math.sin(a0) * radius)).setColor(ColorUtil.replAlpha(c, (int) (150 * alpha)));
            lineBuf.addVertex(matrix, (float) (Math.cos(a1) * radius), yBase, (float) (Math.sin(a1) * radius)).setColor(ColorUtil.replAlpha(c, (int) (150 * alpha)));
        }

        stack.popPose();
    }
}