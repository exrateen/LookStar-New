package dev.lookstar.client.module.impl.visual.playerhat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.impl.visual.ChinaHatModule;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public class PlayerHatFeatureRenderer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Minecraft mc = Minecraft.getInstance();

    private static final float PI2 = (float) (Math.PI * 2);
    private static final int CIRCLE_SEGMENTS = 64;

    public PlayerHatFeatureRenderer(RenderLayerParent<AvatarRenderState, PlayerModel> context) {
        super(context);
    }

    @Override
    public void submit(@NotNull PoseStack matrixStack, @NotNull SubmitNodeCollector queue, int light, @NotNull AvatarRenderState state, float limbAngle, float limbDistance) {
        ChinaHatModule chinaHat = ChinaHatModule.getInstance();
        if (chinaHat == null || !chinaHat.isState()) return;

        if (mc.player == null || mc.level == null) return;

        boolean isSelf = state.id == mc.player.getId();
        Player target = mc.player;

        if (isSelf) {
            if (!chinaHat.self.isEnabled()) return;
            if (chinaHat.onlyF5.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;
        } else {
            if (!chinaHat.friends.isEnabled()) return;
            net.minecraft.world.entity.Entity entity = mc.level.getEntity(state.id);
            if (!(entity instanceof Player player)) return;
            if (player.isInvisible() && !hasAnyEquipment(player)) return;
            String name = player.getName().getString().toLowerCase();
            if (!LookStarClient.getInstance().getFriendManager().isFriend(name)) return;
            target = player;
        }

        matrixStack.pushPose();


        this.getParentModel().head.translateAndRotate(matrixStack);

        matrixStack.mulPose(Axis.XP.rotationDegrees(180f));


        float yOffset = 0.45f;
        if (!target.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            yOffset += 0.12f;
        }
        matrixStack.translate(0, yOffset, 0);

        MultiBufferSource.BufferSource bufferSource = mc.renderBuffers().bufferSource();

        renderHat(matrixStack, bufferSource, chinaHat);
        renderOutline(matrixStack, bufferSource, chinaHat);

        matrixStack.popPose();
    }

    private boolean hasAnyEquipment(Player player) {
        return !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() || !player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() || !player.getItemBySlot(EquipmentSlot.LEGS).isEmpty() || !player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
    }

    private void renderHat(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, ChinaHatModule chinaHat) {
        VertexConsumer buffer = bufferSource.getBuffer(LookStarRenderPipelines.CHINA_HAT);
        Matrix4f matrix = poseStack.last().pose();

        float radius = 0.65f;
        float height = 0.3f;
        float animSpeed = chinaHat.speedanim.getValue();

        int centerColor = getGradientColor(0, chinaHat, animSpeed);
        buffer.addVertex(matrix, 0, height, 0).setColor(centerColor);

        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            float angle = i * PI2 / CIRCLE_SEGMENTS;
            float x = -Mth.sin(angle) * radius;
            float z = Mth.cos(angle) * radius;

            int color = getGradientColor(i, chinaHat, animSpeed);
            buffer.addVertex(matrix, x, 0, z).setColor(color);
        }
    }

    private void renderOutline(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource, ChinaHatModule chinaHat) {
        VertexConsumer buffer = bufferSource.getBuffer(LookStarRenderPipelines.CHINA_HAT_OUTLINE);
        Matrix4f matrix = poseStack.last().pose();

        float radius = 0.65f;
        float animSpeed = chinaHat.speedanim.getValue();


        for (int i = 0; i <= CIRCLE_SEGMENTS; i++) {
            float angle = i * PI2 / CIRCLE_SEGMENTS;
            float x = -Mth.sin(angle) * radius;
            float z = Mth.cos(angle) * radius;

            int color = getGradientColor(i, chinaHat, animSpeed);
            color = ColorUtil.withAlpha(color, 255);

            buffer.addVertex(matrix, x, 0, z).setColor(color);
        }
    }

    private int getGradientColor(int index, ChinaHatModule chinaHat, float animSpeed) {

        float time = (System.currentTimeMillis() % 100000L) / 1000f;

        float progress = ((index / (float) CIRCLE_SEGMENTS) + time * animSpeed) % 1.0f;

        int c1 = chinaHat.color1.getColor().getRGB();
        int c2 = chinaHat.color2.getColor().getRGB();

        if (progress < 0.5f) {
            return ColorUtil.interpolateColor(c1, c2, progress * 2f);
        } else {
            return ColorUtil.interpolateColor(c2, c1, (progress - 0.5f) * 2f);
        }
    }
}
