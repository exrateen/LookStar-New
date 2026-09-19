package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.RegisterDebugRendererEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;

@ModuleMetadata(name = "Hitboxes", description = "Отрисовывает настраиваемые хитбоксы сущностей", category = ModuleCategory.VISUAL)
public class HitboxesModule extends ClientModule {

    public ColorSetting mainColor = new ColorSetting("Цвет", new Color(85, 255, 85, 200));
    public BooleanSetting fill = new BooleanSetting("Заливка", true);
    public NumberSetting fillAlpha = new NumberSetting("Степень заливки", 60, 60, 255);
    public BooleanSetting hurtColoring = new BooleanSetting("цвет от урона", true);
    public ColorSetting hurtColor = new ColorSetting("Цвет при уроне", new Color(255, 0, 0, 200));


    public HitboxesModule() {
        addSettings(mainColor, fill, fillAlpha, hurtColoring, hurtColor);
    }


    @SubscribeEvent
    public void onRegisterDebugRenderer(RegisterDebugRendererEvent event) {
        if (this.isState() && event.getRenderer() instanceof EntityHitboxDebugRenderer) {
            event.cancel();
        }
    }


    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (!mc.debugEntries.isCurrentlyEnabled(DebugScreenEntries.ENTITY_HITBOXES)) {
            return;
        }
        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
        if (mc.level == null || mc.player == null) return;

        float partialTicks = event.getTickDelta();
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();
        PoseStack poseStack = event.getMatrices();
        Matrix4f matrix = poseStack.last().pose();
        MultiBufferSource.BufferSource source = mc.renderBuffers().bufferSource();

        for (Entity entity : mc.level.entitiesForRendering()) {

            if (entity == mc.player && mc.options.getCameraType().isFirstPerson()) continue;

            if (entity.isInvisible()) continue;

            if (entity instanceof LivingEntity living && living.deathTime > 0) continue;


            double x = Mth.lerp(partialTicks, entity.xo, entity.getX()) - cameraPos.x;
            double y = Mth.lerp(partialTicks, entity.yo, entity.getY()) - cameraPos.y;
            double z = Mth.lerp(partialTicks, entity.zo, entity.getZ()) - cameraPos.z;

            float w = entity.getBbWidth() / 2.0f;
            float h = entity.getBbHeight();
            AABB box = new AABB(x - w, y, z - w, x + w, y + h, z + w);

            Color color = getEntityColor(entity);


            if (fill.isEnabled()) {
                drawFilledBox(matrix, source.getBuffer(RenderTypes.debugFilledBox()), box, color, fillAlpha.getValue() / 255f);
            }


            drawBoxOutline(matrix, source.getBuffer(RenderTypes.lines()), box, color);
        }


        source.endBatch();
    }

    private Color getEntityColor(Entity entity) {
        if (hurtColoring.isEnabled() && entity instanceof LivingEntity living && living.hurtTime > 0) {
            return hurtColor.getColor();
        }
        return mainColor.getColor();
    }

    private void drawFilledBox(Matrix4f mat, VertexConsumer vc, AABB b, Color c, float a) {
        float r = c.getRed() / 255f;
        float g = c.getGreen() / 255f;
        float b1 = c.getBlue() / 255f;
        float x1 = (float) b.minX;
        float y1 = (float) b.minY;
        float z1 = (float) b.minZ;
        float x2 = (float) b.maxX;
        float y2 = (float) b.maxY;
        float z2 = (float) b.maxZ;

        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b1, a);
        WorldRenderQueue.quad(vc, mat, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, r, g, b1, a);
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, b1, a);
        WorldRenderQueue.quad(vc, mat, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b1, a);
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b1, a);
        WorldRenderQueue.quad(vc, mat, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, b1, a);
    }


    private void drawBoxOutline(Matrix4f mat, VertexConsumer vc, AABB b, Color c) {
        float r = c.getRed() / 255f;
        float g = c.getGreen() / 255f;
        float b1 = c.getBlue() / 255f;
        float a = c.getAlpha() / 255f;
        float x1 = (float) b.minX;
        float y1 = (float) b.minY;
        float z1 = (float) b.minZ;
        float x2 = (float) b.maxX;
        float y2 = (float) b.maxY;
        float z2 = (float) b.maxZ;

        line(vc, mat, x1, y1, z1, x2, y1, z1, r, g, b1, a);
        line(vc, mat, x2, y1, z1, x2, y1, z2, r, g, b1, a);
        line(vc, mat, x2, y1, z2, x1, y1, z2, r, g, b1, a);
        line(vc, mat, x1, y1, z2, x1, y1, z1, r, g, b1, a);
        line(vc, mat, x1, y2, z1, x2, y2, z1, r, g, b1, a);
        line(vc, mat, x2, y2, z1, x2, y2, z2, r, g, b1, a);
        line(vc, mat, x2, y2, z2, x1, y2, z2, r, g, b1, a);
        line(vc, mat, x1, y2, z2, x1, y2, z1, r, g, b1, a);
        line(vc, mat, x1, y1, z1, x1, y2, z1, r, g, b1, a);
        line(vc, mat, x2, y1, z1, x2, y2, z1, r, g, b1, a);
        line(vc, mat, x2, y1, z2, x2, y2, z2, r, g, b1, a);
        line(vc, mat, x1, y1, z2, x1, y2, z2, r, g, b1, a);
    }

    private void line(VertexConsumer vc, Matrix4f mat, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {

        vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setNormal(0, 1, 0).setLineWidth(1.0f);
        vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setNormal(0, 1, 0).setLineWidth(1.0f);
    }
}
