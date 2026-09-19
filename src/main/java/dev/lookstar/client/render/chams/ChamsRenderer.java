package dev.lookstar.client.render.chams;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;

import java.util.Set;

public abstract class ChamsRenderer<T extends ChamsCapturedPlayer> {

    protected static final int LIGHT = 15728880;

    protected final WireframePartExtractor wireframeExtractor = new WireframePartExtractor();

    public void extract(final PoseStack matrices, final float delta, final Set<T> positions) {
        final MultiBufferSource.BufferSource immediate = Minecraft.getInstance().renderBuffers().bufferSource();

        for (final T player : positions) {
            prepare(player, delta);

            if (renderFill(player)) {
                renderPlayerModel(matrices, player, immediate, delta);
            }

            if (renderWireframe(player)) {
                renderWireframe(matrices, player, immediate, delta);
            }
        }

        immediate.endBatch();
    }

    protected void prepare(final T player, final float delta) {
    }

    protected boolean renderFill(final T player) {
        return true;
    }

    protected boolean renderWireframe(final T player) {
        return true;
    }

    protected abstract void renderPlayerModel(PoseStack matrices, T player, MultiBufferSource.BufferSource immediate, float delta);

    protected abstract void renderWireframe(PoseStack matrices, T player, MultiBufferSource.BufferSource immediate, float delta);

    protected static int alphaColor(final int baseColor, final float alphaMultiplier) {
        final int newAlpha = Mth.clamp((int) (((baseColor >> 24) & 0xFF) * alphaMultiplier), 0, 255);
        return (newAlpha << 24) | (baseColor & 0x00FFFFFF);
    }

    protected void setupRenderState(final PlayerModel model) {
        model.leftPants.visible = false;
        model.rightPants.visible = false;

        model.leftSleeve.visible = false;
        model.rightSleeve.visible = false;

        model.jacket.visible = false;
        model.hat.visible = false;
    }

    protected void renderModelPart(final PlayerModel model, final ChamsBodyPart part, final PoseStack matrices, final VertexConsumer buffer, final int color) {
        partOf(model, part).render(matrices, buffer, LIGHT, OverlayTexture.NO_OVERLAY, color);
    }

    protected void renderWireframePart(final PlayerModel model, final ChamsBodyPart part, final PoseStack matrices, final VertexConsumer buffer, final int color, final double lineWidth) {
        wireframeExtractor.extractModelPart(partOf(model, part), matrices, buffer, color, lineWidth);
    }

    private static ModelPart partOf(final PlayerModel model, final ChamsBodyPart part) {
        return switch (part) {
            case HEAD -> model.head;
            case BODY -> model.body;
            case LEFT_ARM -> model.leftArm;
            case RIGHT_ARM -> model.rightArm;
            case LEFT_LEG -> model.leftLeg;
            case RIGHT_LEG -> model.rightLeg;
        };
    }
}
