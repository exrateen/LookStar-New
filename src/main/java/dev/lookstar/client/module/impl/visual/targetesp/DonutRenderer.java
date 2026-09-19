package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

import java.util.function.Supplier;

public class DonutRenderer implements TargetESPRenderer {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Identifier PARTICLE_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/bloom/bloom_soft.png");

    private final Supplier<Float> speedSupplier;
    private final Supplier<Float> sizeSupplier;
    private float hurtAnim = 0.0F;

    public DonutRenderer(Supplier<Float> speedSupplier, Supplier<Float> sizeSupplier) {
        this.speedSupplier = speedSupplier;
        this.sizeSupplier = sizeSupplier;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target,
                       float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (alpha <= 0.001F || target == null) return;

        hurtAnim = Mth.lerp(0.1F, hurtAnim, hurtProgress);

        int hurtTicks = target.hurtTime;
        float hurtPC = (float) Math.sin(hurtTicks * (Math.PI / 20.0));
        int redColor = ColorUtil.getColor(255, 100, 100, (int) (255.0F * alpha));
        int color = ColorUtil.overCol(ColorUtil.multAlpha(EspUtil.fade(0, c1), alpha), redColor, hurtAnim);
        int color2 = ColorUtil.overCol(ColorUtil.multAlpha(EspUtil.fade(90, c1), alpha), redColor, hurtAnim);
        int color3 = ColorUtil.overCol(ColorUtil.multAlpha(EspUtil.fade(180, c1), alpha), redColor, hurtAnim);
        int color4 = ColorUtil.overCol(ColorUtil.multAlpha(EspUtil.fade(360, c1), alpha), redColor, hurtAnim);

        double duration = speedSupplier.get().doubleValue();
        double elapsed = System.currentTimeMillis() % duration;
        boolean down = elapsed > duration / 2.0;
        double raw = elapsed / (duration / 2.0);
        raw = down ? raw - 1.0 : 1.0 - raw;
        double progress = raw < 0.5
                ? 2.0 * raw * raw
                : 1.0 - Math.pow(-2.0 * raw + 2.0, 2.0) / 2.0;

        float height = target.getBbHeight();
        float yBase = 0.12F + (float) progress * Math.max(0.2F, height - 0.24F);
        float direction = down ? -1F : 1F;
        double spin = System.currentTimeMillis() / (speedSupplier.get().doubleValue() * 0.55);
        float radius = target.getBbWidth() - 0.15F;
        int count = (int) (80 * alpha);

        for (int layer = 2; layer >= 0; layer--) {
            float layerAlpha = alpha * (1F - layer * 0.28F);
            float yLayer = yBase + direction * layer * 0.075F;
            float radiusLayer = radius + layer * 0.025F;

            for (int i = 0; i < count; i++) {
                float pc = i / (float) count;
                double angle = pc * Math.PI * 2 + spin + layer * 0.18;
                double x = Math.cos(angle) * radiusLayer;
                double z = Math.sin(angle) * radiusLayer;
                float size = (0.2F + layer * 0.018F) * sizeSupplier.get();
                int localAlpha = (int) ((layer == 0 ? 255 : 105) * layerAlpha);

                if (layer != 0) continue;

                stack.pushPose();
                stack.translate(x, yLayer, z);
                stack.mulPose(mc.gameRenderer.getMainCamera().rotation());
                stack.mulPose(Axis.ZP.rotationDegrees((float) Math.toDegrees(-angle) + (float) (spin * 80.0)));
                stack.scale(size * 1.25F, size * 1.25F, size);
                VertexConsumer consumer = provider.getBuffer(LookStarRenderPipelines.ROMB_ESP_DEPTH.apply(PARTICLE_TEXTURE));
                Matrix4f matrix = stack.last().pose();
                EspUtil.gradientQuad(consumer, matrix, color, color2, color3, color4, localAlpha);
                stack.popPose();
            }
        }
    }
}