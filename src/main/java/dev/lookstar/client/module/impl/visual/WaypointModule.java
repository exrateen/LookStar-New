package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.world.WorldRenderQueue;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.Camera;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;


@ModuleMetadata(name = "Waypoint", description = "Показывает GPS-точку и направление до заданных координат", category = ModuleCategory.VISUAL)
public class WaypointModule extends ClientModule {

    public String targetName = "Target";
    public Vec3 targetPos = null;

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        if (targetPos == null || mc.player == null || mc.level == null) return;

        PoseStack matrices = e.getStack();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();

        double dist = mc.player.getPosition(e.getPartialTicks()).distanceTo(targetPos);
        String text = String.format("%s [%.1f m]", targetName, dist);

        matrices.pushPose();

        double x = targetPos.x - camPos.x;
        double y = targetPos.y - camPos.y + 2.5;
        double z = targetPos.z - camPos.z;

        if (dist > 100.0) {
            double multiplier = 100.0 / dist;
            x *= multiplier;
            y *= multiplier;
            z *= multiplier;
        }

        matrices.translate((float) x, (float) y, (float) z);

        matrices.mulPose(Axis.YP.rotationDegrees(-camera.yRot()));
        matrices.mulPose(Axis.XP.rotationDegrees(camera.xRot()));

        float scale = (float) Mth.clamp(dist * 0.015f, 0.03f, 0.5f);
        matrices.scale(-scale, -scale, scale);

        Matrix4f modelMatrix = new Matrix4f(matrices.last().pose());
        Matrix4f combined = new Matrix4f(WorldRenderQueue.lastProjMat).mul(WorldRenderQueue.lastModMat).mul(modelMatrix);

        float fontSize = 7f;
        float width = MsdfTextRenderer.width(text, fontSize);
        float h = MsdfTextRenderer.height(fontSize);
        float padding = 2.5f;

        int bgColor = new Color(0, 0, 0, 180).getRGB();
        GuiRenderer.drawRoundedRect(combined, -width / 2f - padding, -padding, width + padding * 2f, h + padding * 2f, 2f, false, bgColor);

        int textColor = new Color(0, 255, 255, 255).getRGB();
        MsdfTextRenderer.text(combined, text, -width / 2f, 0f, fontSize, textColor);

        matrices.popPose();
    }
}