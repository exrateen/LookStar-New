package dev.lookstar.client.module.impl.visual.targetesp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.render.LookStarRenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix4f;

import java.util.function.Supplier;

public class TextureRenderer implements TargetESPRenderer {
    private static final Minecraft mc = Minecraft.getInstance();
    private final String texturePath;
    private final Supplier<Float> scaleSupplier;

    public TextureRenderer(String texturePath, Supplier<Float> scaleSupplier) {
        this.texturePath = texturePath;
        this.scaleSupplier = scaleSupplier;
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource provider, LivingEntity target, float alpha, float hurtProgress, int c1, int c2, int c3) {
        if (mc.player == null) return;
        if (!canSeeThroughGlass(target)) return;

        Identifier texture = Identifier.fromNamespaceAndPath("lookstar", texturePath);
        RenderType type = LookStarRenderPipelines.ROMB_ESP_ALWAYS.apply(texture);
        VertexConsumer consumer = provider.getBuffer(type);
        stack.pushPose();
        stack.translate(0, target.getBbHeight() / 2.0F, 0);
        stack.mulPose(mc.gameRenderer.getMainCamera().rotation());

        float timeRotation = (System.currentTimeMillis() % 6283) / 1000.0F;
        stack.mulPose(Axis.ZP.rotationDegrees((float) Math.sin(timeRotation) * 360));

        float s = scaleSupplier.get();
        stack.scale(s, s, 1.0F);
        int color1 = withAlpha(c1, (int) (255 * alpha));
        int color2 = withAlpha(c2, (int) (255 * alpha));
        Matrix4f m = stack.last().pose();
        consumer.addVertex(m, -1, -1, 0).setUv(0, 1).setColor(color2);
        consumer.addVertex(m, -1, 1, 0).setUv(0, 0).setColor(color1);
        consumer.addVertex(m, 1, 1, 0).setUv(1, 0).setColor(color2);
        consumer.addVertex(m, 1, -1, 0).setUv(1, 1).setColor(color1);

        stack.popPose();
    }

    private boolean canSeeThroughGlass(LivingEntity target) {
        if (mc.level == null || mc.player == null) return false;
        var result = mc.level.clip(new ClipContext(
                mc.player.getEyePosition(),
                target.getEyePosition(),
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                mc.player
        ));
        if (result.getType() == HitResult.Type.BLOCK) {
            var state = mc.level.getBlockState(result.getBlockPos());
            return state.getBlock() instanceof TransparentBlock;
        }
        return result.getType() != HitResult.Type.BLOCK;
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Mth.clamp(alpha, 0, 255) << 24);
    }
}
