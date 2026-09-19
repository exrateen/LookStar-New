package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class CubesRenderer implements TargetESPRenderer {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Identifier SPARK_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/bloom/bloom_soft.png");

    private float hurtAnim = 0.0F;

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target,
                       float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (alpha <= 0.001F || target == null) return;

        hurtAnim = Mth.lerp(0.1F, hurtAnim, hurtProgress);

        int hurtTicks = target.hurtTime;
        float hurtPC = (float) Math.sin(hurtTicks * (Math.PI / 10.0));
        int redColor = ColorUtil.getColor(255, 100, 100, (int) (255.0F * alpha));
        int color = ColorUtil.overCol(ColorUtil.multAlpha(EspUtil.fade(1, c1), alpha), redColor, hurtAnim);

        float time = (float) ((Math.cos(System.currentTimeMillis() / 2000.0)) ) * 360 + hurtAnim * 20;
        int cound = 12;
        float width = target.getBbWidth() * 1.5F;
        float sizeFI = (1F - 0.3F * hurtAnim) * alpha;

        for (int i = 0; i < 360; i += cound) {
            float val = 1.2F - 0.5F;
            float sin = (float) (Math.sin(Math.toRadians(i + time)) * width * val);
            float cos = (float) (Math.cos(Math.toRadians(i + time)) * width * val);
            double x = sin;
            double z = cos;
            double y = target.getBbHeight() * Math.abs(Math.sin(i));

            stack.pushPose();
            stack.translate(x, y, z);
            stack.mulPose(mc.gameRenderer.getMainCamera().rotation());
            float gs = 0.6F * sizeFI;
            stack.scale(gs, gs, gs);
            VertexConsumer sparkConsumer = provider.getBuffer(LookStarRenderPipelines.ROMB_ESP_DEPTH.apply(SPARK_TEXTURE));
            Matrix4f m = stack.last().pose();
            int sparkColor = ColorUtil.multAlpha(color, 0.3F);
            EspUtil.gradientQuad(sparkConsumer, m, sparkColor, sparkColor, sparkColor, sparkColor, (int) (alpha * 0.35F * 255));
            stack.popPose();
        }

        Vector3f targetVec = new Vector3f(0, target.getBbHeight() / 2.0F, 0);
        for (int i = 0; i < 360; i += cound) {
            float val = 1.2F - 0.5F;
            float sin = (float) (Math.sin(Math.toRadians(i + time)) * width * val);
            float cos = (float) (Math.cos(Math.toRadians(i + time)) * width * val);
            double x = sin;
            double z = cos;
            double y = target.getBbHeight() * Math.abs(Math.sin(i));

            Vector3f directionToTarget = new Vector3f(
                    targetVec.x - (float) x,
                    targetVec.y - (float) y,
                    targetVec.z - (float) z
            ).normalize();

            stack.pushPose();
            stack.translate(x, y, z);
            stack.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), directionToTarget));
            Matrix4f m = stack.last().pose();
            float size = 0.06F * sizeFI;
            VertexConsumer fillBuf = provider.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_QUADS);
            EspUtil.cubeFill(fillBuf, m, size, ColorUtil.replAlpha(color, (int) (alpha * 0.2F * 255)));
            VertexConsumer lineBuf = provider.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_LINES);
            EspUtil.cubeOutline(lineBuf, m, size, ColorUtil.replAlpha(color, (int) (alpha * 255)));
            stack.popPose();
        }
    }
}