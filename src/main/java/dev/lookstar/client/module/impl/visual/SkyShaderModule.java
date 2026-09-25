package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.LookStarRenderPipelines;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryStack;

import java.awt.*;
import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

@ModuleMetadata(name = "SkyShader", description = "Шейдерный фон неба", category = ModuleCategory.VISUAL)
public class SkyShaderModule extends ClientModule {

    public ModeSetting mode = new ModeSetting("Режим", "Water", "Water", "Caustic", "Nebula", "End", "Cobweb", "Aurora", "Aurora 2", "NebulaSky", "SolarFlare", "Galaxy", "StarFall", "CustomSky", "Overcast", "Purple", "Aqua", "Gradient");
    public NumberSetting speed = new NumberSetting("Скорость", 0.1, 0.1, 5.0);
    public NumberSetting scale = new NumberSetting("Размер", 1.0, 5.0, 20.0);
    public NumberSetting intensity = new NumberSetting("Интенсивность", 0.5, 0.0, 2.0);
    public NumberSetting alpha = new NumberSetting("Прозрачность", 0.3, 0.3, 1.0);
    public ModeSetting colorMode = new ModeSetting("Режим цвета", "Кастомный", "Кастомный", "Тема");
    public ColorSetting color = new ColorSetting("Цвет", new Color(255, 255, 255, 255));
    public BooleanSetting cancelClouds = new BooleanSetting("Убирать облака", true);

    private static volatile boolean initialized = false;
    private static GpuBuffer vertexBuffer;
    private static GpuBuffer timeBuffer;
    private static GpuBuffer resolutionBuffer;
    private static GpuBuffer colorBuffer;
    private static GpuBuffer paramsBuffer;
    private static GpuBuffer cameraBuffer;
    private static volatile GpuBufferSlice pendingFog;
    private static GpuBuffer noFogBuffer;

    public SkyShaderModule() {
        addSettings(mode, speed, scale, intensity, alpha, colorMode, color, cancelClouds);
        color.setVisible(() -> colorMode.is("Кастомный"));
    }

    public static boolean shouldCancelSky() {
        SkyShaderModule module = LookStarClient.getInstance().getModuleRegistry().getModule(SkyShaderModule.class);
        return module != null && module.isState();
    }

    public static boolean shouldCancelClouds() {
        SkyShaderModule module = LookStarClient.getInstance().getModuleRegistry().getModule(SkyShaderModule.class);
        return module != null && module.isState() && module.cancelClouds.isEnabled();
    }

    public static void setFogBuffer(GpuBufferSlice fog) {
        pendingFog = fog;
    }

    public static void renderSky() {
        SkyShaderModule module = LookStarClient.getInstance().getModuleRegistry().getModule(SkyShaderModule.class);
        if (module == null || !module.isState()) return;

        module.render();
    }

    private void render() {
        if (!initialized) initPipelines();
        if (vertexBuffer == null) return;

        Minecraft mc = Minecraft.getInstance();
        int width = mc.getWindow().getWidth();
        int height = mc.getWindow().getHeight();
        if (width <= 0 || height <= 0) return;

        Camera camera = mc.gameRenderer.getMainCamera();
        int baseColor = color.getColor().getRGB();
        Color c = new Color(baseColor, true);
        float time = (System.nanoTime() % 1_000_000_000_000L) / 1_000_000_000.0f;
        float yawRad = (float) Math.toRadians(-camera.yRot());
        float pitchRad = (float) Math.toRadians(camera.xRot());
        float fov = mc.gameRenderer.getFov(camera, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), true);
        float r = c.getRed() / 255f;
        float g = c.getGreen() / 255f;
        float b = c.getBlue() / 255f;

        GpuDevice device = RenderSystem.getDevice();
        CommandEncoder encoder = device.createCommandEncoder();

        writeUniforms(encoder, time, width, height, r, g, b, alpha.getValue(), speed.getValue(), scale.getValue(), intensity.getValue(), yawRad, pitchRad, fov);
        RenderPipeline pipeline;
        String passName;
        switch (mode.getCurrentMode()) {
            case "Caustic" -> { pipeline = LookStarRenderPipelines.SKYSHADER_CAUSTIC_PIPELINE; passName = "skyshader_caustic"; }
            case "Nebula" -> { pipeline = LookStarRenderPipelines.SKYSHADER_NEBULA_PIPELINE; passName = "skyshader_nebula"; }
            case "End" -> { pipeline = LookStarRenderPipelines.SKYSHADER_END_PIPELINE; passName = "skyshader_end"; }
            case "Cobweb" -> { pipeline = LookStarRenderPipelines.SKYSHADER_COBWEB_PIPELINE; passName = "skyshader_cobweb"; }
            case "Aurora" -> { pipeline = LookStarRenderPipelines.SKYSHADER_AURORA_PIPELINE; passName = "skyshader_aurora"; }
            case "Aurora 2" -> { pipeline = LookStarRenderPipelines.SKYSHADER_AURORA2_PIPELINE; passName = "skyshader_aurora2"; }
            case "NebulaSky" -> { pipeline = LookStarRenderPipelines.SKYSHADER_NEBULASKY_PIPELINE; passName = "skyshader_nebulasky"; }
            case "SolarFlare" -> { pipeline = LookStarRenderPipelines.SKYSHADER_SOLARFLARE_PIPELINE; passName = "skyshader_solarflare"; }
            case "Galaxy" -> { pipeline = LookStarRenderPipelines.SKYSHADER_GALAXY_PIPELINE; passName = "skyshader_galaxy"; }
            case "StarFall" -> { pipeline = LookStarRenderPipelines.SKYSHADER_STARFALL_PIPELINE; passName = "skyshader_starfall"; }
            case "CustomSky" -> { pipeline = LookStarRenderPipelines.SKYSHADER_CUSTOMSKY_PIPELINE; passName = "skyshader_customsky"; }
            case "Overcast" -> { pipeline = LookStarRenderPipelines.SKYSHADER_OVERCAST_PIPELINE; passName = "skyshader_overcast"; }
            case "Purple" -> { pipeline = LookStarRenderPipelines.SKYSHADER_PURPLE_PIPELINE; passName = "skyshader_purple"; }
            case "Aqua" -> { pipeline = LookStarRenderPipelines.SKYSHADER_AQUA_PIPELINE; passName = "skyshader_aqua"; }
            case "Gradient" -> { pipeline = LookStarRenderPipelines.SKYSHADER_GRADIENT_PIPELINE; passName = "skyshader_gradient"; }
            default -> { pipeline = LookStarRenderPipelines.SKYSHADER_WATER_PIPELINE; passName = "skyshader_water"; }
        }

        GpuTextureView colorView = mc.getMainRenderTarget().getColorTextureView();
        GpuTextureView depthView = mc.getMainRenderTarget().getDepthTextureView();
        if (colorView == null || depthView == null) return;
        try (RenderPass pass = encoder.createRenderPass(() -> passName, colorView, OptionalInt.empty(), depthView, OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setVertexBuffer(0, vertexBuffer);
            pass.setUniform("uTime", timeBuffer.slice());
            pass.setUniform("uResolution", resolutionBuffer.slice());
            pass.setUniform("uColor", colorBuffer.slice());
            pass.setUniform("uParams", paramsBuffer.slice());
            pass.setUniform("uCamera", cameraBuffer.slice());
            boolean fogEnabled = FogModule.INSTANCE != null && FogModule.INSTANCE.isState();
            GpuBufferSlice fogSlice = (fogEnabled && pendingFog != null) ? pendingFog : noFogBuffer.slice();
            pass.setUniform("Fog", fogSlice);
            pass.draw(0, 3);
        }
    }

    private static synchronized void initPipelines() {
        if (initialized) return;
        try {
            GpuDevice device = RenderSystem.getDevice();

            VertexFormat format = VertexFormat.builder().add("Position", VertexFormatElement.POSITION).build();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                ByteBuffer buffer = stack.malloc(3 * 3 * Float.BYTES);
                buffer.asFloatBuffer().put(-1f).put(-1f).put(1f).put(3f).put(-1f).put(1f).put(-1f).put(3f).put(1f);
                vertexBuffer = format.uploadImmediateVertexBuffer(buffer);
            }

            timeBuffer = device.createBuffer(() -> "skyshader_time", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            resolutionBuffer = device.createBuffer(() -> "skyshader_resolution", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            colorBuffer = device.createBuffer(() -> "skyshader_color", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            paramsBuffer = device.createBuffer(() -> "skyshader_params", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            cameraBuffer = device.createBuffer(() -> "skyshader_camera", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 16L);
            noFogBuffer = device.createBuffer(() -> "skyshader_nofog", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, 48L);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                CommandEncoder encoder = device.createCommandEncoder();
                encoder.writeToBuffer(noFogBuffer.slice(), Std140Builder.onStack(stack, 48).get());
            }

            initialized = true;
        } catch (Exception e) {
            LookStarClient.LOGGER.error("SkyShader: init failed", e);
        }
    }

    private void writeUniforms(CommandEncoder encoder, float time, int width, int height, float r, float g, float b, float alpha, float speed, float scale, float intensity, float yawRad, float pitchRad, float fov) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            encoder.writeToBuffer(timeBuffer.slice(), Std140Builder.onStack(stack, 16).putFloat(time).get());
            encoder.writeToBuffer(resolutionBuffer.slice(), Std140Builder.onStack(stack, 16).putVec2(width, height).get());
            encoder.writeToBuffer(colorBuffer.slice(), Std140Builder.onStack(stack, 16).putVec3(r, g, b).get());
            encoder.writeToBuffer(paramsBuffer.slice(), Std140Builder.onStack(stack, 16).putVec4(alpha, speed, scale, intensity).get());
            encoder.writeToBuffer(cameraBuffer.slice(), Std140Builder.onStack(stack, 16).putVec4(yawRad, pitchRad, fov, 0f).get());
        }
    }
}