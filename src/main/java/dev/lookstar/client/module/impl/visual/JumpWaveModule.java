package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.pvp.AspectRatioModule;
import dev.lookstar.client.module.impl.visual.wave.ShaderWaveRenderer;
import dev.lookstar.client.module.impl.visual.wave.VanillaWaveRenderer;
import dev.lookstar.client.module.impl.visual.wave.WaveEffect;
import dev.lookstar.client.module.impl.visual.wave.WaveRenderer;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

@ModuleMetadata(name = "JumpWave", description = "Эффект расходящихся волн при прыжке", category = ModuleCategory.VISUAL)
public class JumpWaveModule extends ClientModule {

    public final ModeSetting mode = new ModeSetting("Режим", "Шейдер", "Ванилла", "Шейдер");
    public final ModeSetting shaderType = new ModeSetting("Тип Шейдера", "Plasma", "Plasma", "Nebula", "Starfield", "Cobweb", "Solid");

    public final NumberSetting radius = new NumberSetting("Радиус", 2.0, 6.0, 25.0);
    public final NumberSetting speed = new NumberSetting("Скорость", 0.1, 1.0, 5.0);
    public final NumberSetting duration = new NumberSetting("Длительность", 300, 1000, 3000);

    public final ColorSetting color1 = new ColorSetting("Цвет 1", new Color(100, 200, 255, 255));
    public final ColorSetting color2 = new ColorSetting("Цвет 2", new Color(255, 100, 200, 255));

    public final BooleanSetting fill = new BooleanSetting("Заливка", true);
    public final NumberSetting fillAlpha = new NumberSetting("Прозрачность заливки", 0, 180, 255);

    private final List<WaveEffect> waveEffects = Collections.synchronizedList(new ArrayList<>());
    private final WaveRenderer vanillaRenderer = new VanillaWaveRenderer();
    private final WaveRenderer shaderRenderer = new ShaderWaveRenderer();
    private boolean wasOnGround = false;

    public JumpWaveModule() {
        addSettings(mode, shaderType, radius, speed, duration, color1, color2, fill, fillAlpha);
    }

    private void checkJump() {
        if (mc.player == null) return;
        boolean onGround = mc.player.onGround();

        if (!onGround && wasOnGround && mc.player.getDeltaMovement().y > 0) {
            waveEffects.add(new WaveEffect(mc.player.blockPosition().below(), (long) duration.getValue(), radius.getValue(), speed.getValue()));
        }
        wasOnGround = onGround;
    }

    @SubscribeEvent
    public void onRender(WorldRenderEvent event) {
        if (!isState()) return;
        if (event.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) return;
        if (mc.player == null || mc.level == null) return;

        checkJump();
        if (waveEffects.isEmpty()) return;

        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 camPos = camera.position();
        PoseStack matrices = event.getMatrices();

        Matrix4f combined = mode.is("Шейдер") ? event.getWorldProjectionMatrix() : null;
        if (mode.is("Шейдер") && combined == null) {
            return;
        }

        WaveRenderer currentRenderer = mode.is("Шейдер") ? shaderRenderer : vanillaRenderer;

        synchronized (waveEffects) {
            Iterator<WaveEffect> it = waveEffects.iterator();

            currentRenderer.preRender();

            while (it.hasNext()) {
                WaveEffect w = it.next();

                if (w.isExpired()) {
                    it.remove();
                    continue;
                }

                w.render(matrices, combined, camPos, currentRenderer, color1.getColor(), color2.getColor(), fillAlpha.getValue(), shaderType.getCurrentMode());
            }

            currentRenderer.postRender();
        }
    }
//    @SubscribeEvent
//    public void onRender(WorldRenderEvent event) {
//        if (!isState()) return;
//        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
//        if (mc.player == null || mc.level == null) return;
//
//        checkJump();
//        if (waveEffects.isEmpty()) return;
//
//        Camera camera = mc.gameRenderer.getMainCamera();
//        Vec3 camPos = camera.position();
//        PoseStack matrices = event.getMatrices();
//        Matrix4f combined = mode.is("Шейдер") ? getWorldProjectionMatrix(event, camera) : null;
//
//        WaveRenderer currentRenderer = mode.is("Шейдер") ? shaderRenderer : vanillaRenderer;
//
//        synchronized (waveEffects) {
//            Iterator<WaveEffect> it = waveEffects.iterator();
//            currentRenderer.preRender();
//
//            while (it.hasNext()) {
//                WaveEffect w = it.next();
//                if (w.isExpired()) {
//                    it.remove();
//                    continue;
//                }
//
//                w.render(matrices, combined, camPos, currentRenderer, color1.getColor(), color2.getColor(), fillAlpha.getValue(), shaderType.getCurrentMode());
//            }
//            currentRenderer.postRender();
//        }
//    }
//
//    private Matrix4f getWorldProjectionMatrix(WorldRenderEvent event, Camera camera) {
//        Matrix4f matrix = event.getWorldProjectionMatrix();
//        return matrix != null ? matrix : calculateCameraProjectionMatrix(camera);
//    }
//
//    private Matrix4f calculateCameraProjectionMatrix(Camera camera) {
//        float fov = mc.gameRenderer.getFov(camera, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), true);
//
//        float aspect = mc.getWindow().getWidth() / (float) mc.getWindow().getHeight();
//        AspectRatioModule aspectModule = LookStarClient.getInstance().getModuleRegistry().getModule(AspectRatioModule.class);
//
//        if (aspectModule != null && aspectModule.isState()) {
//            aspect = (float) aspectModule.ratio.getCurrent();
//        }
//
//        Matrix4f proj = new Matrix4f().setPerspective((float) Math.toRadians(fov), aspect, 0.05f, 1000f);
//        Matrix4f view = new Matrix4f().rotation(camera.rotation().conjugate());
//        return proj.mul(view);
//    }

    @Override
    public void onDisable() {
        waveEffects.clear();
        wasOnGround = false;
        super.onDisable();
    }
}
