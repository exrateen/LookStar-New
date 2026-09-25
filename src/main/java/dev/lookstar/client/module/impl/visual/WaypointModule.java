package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.awt.*;

@ModuleMetadata(name = "Waypoint", description = "Показывает GPS-точку и направление до заданных координат", category = ModuleCategory.VISUAL)
public class WaypointModule extends ClientModule {

    public String targetName = "Target";
    public Vec3 targetPos = null;

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND)
            return;

        if (targetPos == null || mc.player == null || mc.level == null)
            return;

        Camera camera = mc.gameRenderer.getMainCamera();

        Vec3 camPos = camera.position();

        double dist = mc.player.getPosition(e.getPartialTicks()).distanceTo(targetPos);

        String text = String.format("%s [%.1f m]", targetName, dist);

        double x = targetPos.x - camPos.x;
        double y = targetPos.y - camPos.y + 2.5;
        double z = targetPos.z - camPos.z;

        if (dist > 100.0) {
            double multiplier = 100.0 / dist;

            x *= multiplier;
            y *= multiplier;
            z *= multiplier;
        }


        Matrix4f worldMatrix = new Matrix4f(WorldRenderQueue.lastModMat);

        Vector4f pos = new Vector4f((float) x, (float) y, (float) z, 1.0f);

        pos.mul(worldMatrix);

        pos.mul(new Matrix4f(WorldRenderQueue.lastProjMat));

        if (pos.w <= 0.001f)
            return;


        float ndcX = pos.x / pos.w;
        float ndcY = pos.y / pos.w;

        if (Float.isNaN(ndcX) || Float.isNaN(ndcY))
            return;

        float screenWidth = GuiRenderer.getFixedScaledWidth();
        float screenHeight = GuiRenderer.getFixedScaledHeight();

        float screenX = (ndcX * 0.5f + 0.5f) * screenWidth;

        float screenY = (1.0f - (ndcY * 0.5f + 0.5f)) * screenHeight;


        float fontSize = 7.0f;

        float width = MsdfTextRenderer.width(text, fontSize);
        float height = MsdfTextRenderer.height(fontSize);

        float padding = 2.5f;
        float radius = 2.0f;

        float rectX = screenX - width / 2.0f - padding;
        float rectY = screenY - padding;

        float rectWidth = width + padding * 2.0f;
        float rectHeight = height + padding * 2.0f;


        Matrix4f guiProjection = GuiRenderer.createProjection();



        int bgColor = new Color(0, 0, 0, 255).getRGB();

        GuiRenderer.drawRoundedRect(guiProjection, rectX, rectY, rectWidth, rectHeight, radius, bgColor, false);

        int textColor = new Color(0, 255, 255, 255).getRGB();

        MsdfTextRenderer.text(guiProjection, text, screenX - width / 2.0f, screenY, fontSize, textColor);
    }
}