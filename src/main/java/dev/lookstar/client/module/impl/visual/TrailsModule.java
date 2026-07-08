package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.client.ScaleF5Module;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

@ModuleMetadata(name = "Trails", description = "След с учетом масштаба и элитр", category = ModuleCategory.VISUAL)
public class TrailsModule extends ClientModule {

    private final List<TrailPoint> points = new ArrayList<>();
    public ColorSetting color = new ColorSetting("Цвет", new Color(131, 166, 232, 150));
    public BooleanSetting onlyThirdPerson = new BooleanSetting("Только от F5", true);
    public BooleanSetting rgb = new BooleanSetting("RGB", false);
    public NumberSetting lifeTime = new NumberSetting("Life Time", 0.5, 1.5, 10.0);

    public TrailsModule() {
        addSettings(color, onlyThirdPerson, rgb, lifeTime);
    }

    @Override
    public void onDisable() {
        points.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL || mc.player == null) return;
        if (onlyThirdPerson.isEnabled() && mc.options.getCameraType().isFirstPerson()) return;

        updatePoints(mc.player, event.getTickDelta());

        if (points.size() < 2) return;

        Vec3 cameraPos = null;
        if (mc.getEntityRenderDispatcher().camera != null) {
            cameraPos = mc.getEntityRenderDispatcher().camera.position();
        }
        PoseStack poseStack = event.getMatrices();
        poseStack.pushPose();
        if (cameraPos != null) {
            poseStack.translate((float) -cameraPos.x, (float) -cameraPos.y, (float) -cameraPos.z);
        }

        drawTrails(poseStack);

        poseStack.popPose();
    }

    private void updatePoints(LocalPlayer player, float partialTicks) {
        double ix = player.xo + (player.getX() - player.xo) * partialTicks;
        double iy = player.yo + (player.getY() - player.yo) * partialTicks;
        double iz = player.zo + (player.getZ() - player.zo) * partialTicks;
        Vec3 pos = new Vec3(ix, iy, iz);

        float currentScale = 1.0f;
        var registry = LookStarClient.getInstance().getModuleRegistry();
        if (registry != null) {
            ScaleF5Module scaleMod = registry.getModule(ScaleF5Module.class);
            if (scaleMod != null && scaleMod.isState()) {
                currentScale = scaleMod.scaleSetting.getValue();
            }
        }

        if (player.isFallFlying()) {
            pos = pos.add(0, -0.2 * currentScale, 0);
        }

        if (points.isEmpty() || pos.distanceTo(points.getLast().pos) > 0.01) {
            points.add(new TrailPoint(pos, System.currentTimeMillis(), currentScale));
        }

        points.removeIf(p -> System.currentTimeMillis() - p.time > (long) (lifeTime.getValue() * 1000));
    }

    private void drawTrails(PoseStack poseStack) {
        Matrix4f matrix = poseStack.last().pose();
        MultiBufferSource.BufferSource consumers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = consumers.getBuffer(RenderTypes.debugQuads());

        Color baseColor = color.getColor();
        float playerHeight = 0;
        if (mc.player != null) {
            playerHeight = mc.player.getBbHeight();
        }

        for (int i = 0; i < points.size() - 1; i++) {
            TrailPoint p1 = points.get(i);
            TrailPoint p2 = points.get(i + 1);

            int r, g, b;
            if (rgb.isEnabled()) {
                int rgbCol = Color.HSBtoRGB((System.currentTimeMillis() - (i * 50L)) % 5000 / 5000f, 0.8f, 1f);
                r = (rgbCol >> 16) & 0xFF;
                g = (rgbCol >> 8) & 0xFF;
                b = rgbCol & 0xFF;
            } else {
                r = baseColor.getRed();
                g = baseColor.getGreen();
                b = baseColor.getBlue();
            }

            float alphaPct1 = (float) i / points.size();
            float alphaPct2 = (float) (i + 1) / points.size();
            int a1 = (int) (baseColor.getAlpha() * alphaPct1);
            int a2 = (int) (baseColor.getAlpha() * alphaPct2);

            float h1 = playerHeight * p1.scale;
            float h2 = playerHeight * p2.scale;

            buffer.addVertex(matrix, (float) p1.pos.x, (float) p1.pos.y, (float) p1.pos.z).setColor(r, g, b, a1).setLight(15728880);
            buffer.addVertex(matrix, (float) p1.pos.x, (float) p1.pos.y + h1, (float) p1.pos.z).setColor(r, g, b, a1).setLight(15728880);
            buffer.addVertex(matrix, (float) p2.pos.x, (float) p2.pos.y + h2, (float) p2.pos.z).setColor(r, g, b, a2).setLight(15728880);
            buffer.addVertex(matrix, (float) p2.pos.x, (float) p2.pos.y, (float) p2.pos.z).setColor(r, g, b, a2).setLight(15728880);
        }
        consumers.endBatch();
    }

    private record TrailPoint(Vec3 pos, long time, float scale) {
    }
}