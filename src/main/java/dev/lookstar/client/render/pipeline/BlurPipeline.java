package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.shader.LookStarShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Рисует блюр-ректы поверх захваченного кадра (ScreenBlur) — порт BlurPipeline
 * из visauls без DrawBatcher: uniform-данные каждого ректа пишутся в свой буфер
 * из кольца, все накопленные ректы рисуются одним RenderPass (по setUniform+draw
 * на рект). Скругления, тинт и «стеклянное» искажение края — как у них.
 */
public final class BlurPipeline {


    private static final RenderPipeline PIPELINE = RenderPipelines.register(
            RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                    .withLocation(LookStarShaders.id("pipeline/blur"))
                    .withVertexShader(LookStarShaders.BLUR.vertex())
                    .withFragmentShader(LookStarShaders.BLUR.fragment())
                    .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES)
                    .withUniform("BlurData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build()
    );

    private static final Vector4f COLOR_MODULATOR = new Vector4f(1f, 1f, 1f, 1f);
    private static final Vector3f MODEL_OFFSET = new Vector3f(0, 0, 0);
    private static final Matrix4f TEXTURE_MATRIX = new Matrix4f();

    private static final int BUFFER_SIZE = 128;
    // Кольцо uniform-буферов: один общий буфер нельзя перезаписывать несколько
    // раз за кадр — GPU исполняет draw позже записи, и панели рисуются с чужими
    // данными (случайно «пропадают»). Аналогично KawaseBlurPipeline (буфер на проход).
    private static final int UNIFORM_RING = 64;

    private static GpuBuffer[] uniformBuffers;
    private static int uniformRingIndex = 0;
    private static GpuBuffer dummyVertexBuffer;
    private static ByteBuffer dataBuffer;
    private static boolean initialized = false;

    // Накопленные блюр-ректы: uniform-данные уже загружены, осталось забиндить и нарисовать
    private static final ArrayList<GpuBuffer> pendingDraws = new ArrayList<>();

    private BlurPipeline() {
    }

    private static int getFixedScaledWidth() {
        Minecraft client = Minecraft.getInstance();
        return (int) Math.ceil((double) client.getWindow().getWidth() / GuiRenderer.FIXED_SCALE);
    }

    private static int getFixedScaledHeight() {
        Minecraft client = Minecraft.getInstance();
        return (int) Math.ceil((double) client.getWindow().getHeight() / GuiRenderer.FIXED_SCALE);
    }

    private static void ensureInitialized() {
        if (initialized) return;

        dataBuffer = MemoryUtil.memAlloc(BUFFER_SIZE);

        ByteBuffer dummyData = MemoryUtil.memAlloc(4);
        dummyData.putInt(0);
        dummyData.flip();
        dummyVertexBuffer = RenderSystem.getDevice().createBuffer(
                () -> "lookstar:blur_vertex",
                GpuBuffer.USAGE_VERTEX,
                dummyData
        );
        MemoryUtil.memFree(dummyData);

        uniformBuffers = new GpuBuffer[UNIFORM_RING];

        initialized = true;
    }

    private static GpuBuffer nextUniformBuffer() {
        GpuBuffer buf = uniformBuffers[uniformRingIndex];
        if (buf == null) {
            final int idx = uniformRingIndex;
            buf = RenderSystem.getDevice().createBuffer(
                    () -> "lookstar:blur_uniform_" + idx,
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    BUFFER_SIZE
            );
            uniformBuffers[uniformRingIndex] = buf;
        }
        uniformRingIndex = (uniformRingIndex + 1) % UNIFORM_RING;
        return buf;
    }

    public static void drawBlur(float x, float y, float width, float height,
                                float alpha, float radius, int color) {
        drawBlur(x, y, width, height, alpha, radius, radius, radius, radius, color);
    }

    public static void drawGlassBlur(float x, float y, float width, float height,
                                     float alpha, float radius, int tintColor,
                                     float distortion, float waveSize, float edgeLight, float shine) {
        drawBlur(x, y, width, height, alpha, radius, radius, radius, radius, tintColor,
                distortion, waveSize, edgeLight, shine);
    }

    public static void drawBlur(float x, float y, float width, float height,
                                float alpha, float radius, int color,
                                float distortion, float waveSize, float edgeLight, float shine) {
        drawBlur(x, y, width, height, alpha, radius, radius, radius, radius, color,
                distortion, waveSize, edgeLight, shine);
    }

    private static void drawBlur(float x, float y, float width, float height,
                                 float alpha, float tl, float tr, float br, float bl, int color) {
        drawBlur(x, y, width, height, alpha, tl, tr, br, bl, color, 0f, 0f, 0f, 0f);
    }

    private static void drawBlur(float x, float y, float width, float height,
                                 float alpha, float tl, float tr, float br, float bl, int color,
                                 float distortion, float waveSize, float edgeLight, float shine) {
        // Отмечаем ДО проверки isReady — иначе захват никогда не включится
        ScreenBlur.markUsed();
        if (!ScreenBlur.isReady()) return;

        Minecraft client = Minecraft.getInstance();
        var framebuffer = client.getMainRenderTarget();

        ensureInitialized();

        int fbWidth = ScreenBlur.getCachedWidth();
        int fbHeight = ScreenBlur.getCachedHeight();
        int fixedScreenWidth = getFixedScaledWidth();
        int fixedScreenHeight = getFixedScaledHeight();

        float[] radii = {tl, tr, br, bl};
        prepareUniformData(x, y, width, height,
                fixedScreenWidth, fixedScreenHeight,
                fbWidth, fbHeight,
                GuiRenderer.FIXED_SCALE, alpha, radii, color,
                distortion, waveSize, edgeLight, shine);

        GpuBuffer uniformBuffer = nextUniformBuffer();
        RenderSystem.getDevice().createCommandEncoder()
                .writeToBuffer(uniformBuffer.slice(0, dataBuffer.remaining()), dataBuffer);
        pendingDraws.add(uniformBuffer);

        // Кольцо буферов не резиновое — при переполнении сбрасываем досрочно
        if (pendingDraws.size() >= UNIFORM_RING) {
            flush();
        }
    }

    /** Рисует все накопленные блюр-ректы одним собственным пассом. */
    public static void flush() {
        if (pendingDraws.isEmpty()) return;
        if (!ScreenBlur.isReady()) {
            pendingDraws.clear();
            return;
        }

        Minecraft client = Minecraft.getInstance();
        var framebuffer = client.getMainRenderTarget();
        if (framebuffer.getColorTextureView() == null) {
            pendingDraws.clear();
            return;
        }

        var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        var dynamicTransforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), COLOR_MODULATOR, MODEL_OFFSET, TEXTURE_MATRIX);

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        try (RenderPass pass = encoder.createRenderPass(
                () -> "lookstar:blur_pass",
                framebuffer.getColorTextureView(),
                OptionalInt.empty(),
                framebuffer.getDepthTextureView(),
                OptionalDouble.empty())) {

            pass.setPipeline(PIPELINE);
            pass.setVertexBuffer(0, dummyVertexBuffer);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", dynamicTransforms);
            pass.bindTexture("Sampler0", ScreenBlur.getBlurredView(), sampler);

            for (GpuBuffer uniformBuffer : pendingDraws) {
                pass.setUniform("BlurData", uniformBuffer);
                pass.draw(0, 6);
            }
        } finally {
            pendingDraws.clear();
        }
    }

    private static void prepareUniformData(float x, float y, float width, float height,
                                           float screenWidth, float screenHeight,
                                           int fbWidth, int fbHeight,
                                           float guiScale, float blurRadius,
                                           float[] radii, int color,
                                           float distortion, float waveSize, float edgeLight, float shine) {
        dataBuffer.clear();

        dataBuffer.putFloat(x);
        dataBuffer.putFloat(y);
        dataBuffer.putFloat(width);
        dataBuffer.putFloat(height);

        dataBuffer.putFloat(screenWidth);
        dataBuffer.putFloat(screenHeight);
        dataBuffer.putFloat(guiScale);
        dataBuffer.putFloat(blurRadius);

        dataBuffer.putFloat(fbWidth);
        dataBuffer.putFloat(fbHeight);
        dataBuffer.putFloat(0);
        dataBuffer.putFloat(0);

        dataBuffer.putFloat(radii[0]);
        dataBuffer.putFloat(radii[1]);
        dataBuffer.putFloat(radii[2]);
        dataBuffer.putFloat(radii[3]);

        float a = ((color >> 24) & 0xFF) / 255.0f;
        float r = ((color >> 16) & 0xFF) / 255.0f;
        float g = ((color >> 8) & 0xFF) / 255.0f;
        float b = (color & 0xFF) / 255.0f;
        dataBuffer.putFloat(r);
        dataBuffer.putFloat(g);
        dataBuffer.putFloat(b);
        dataBuffer.putFloat(a);

        dataBuffer.putFloat(Math.max(0f, distortion));
        dataBuffer.putFloat(Math.max(0f, waveSize));
        dataBuffer.putFloat(Math.max(0f, edgeLight));
        dataBuffer.putFloat(Math.max(0f, shine));

        dataBuffer.flip();
    }

    public static void close() {
        pendingDraws.clear();
        if (uniformBuffers != null) {
            for (GpuBuffer buf : uniformBuffers) {
                if (buf != null) buf.close();
            }
            uniformBuffers = null;
        }
        uniformRingIndex = 0;
        if (dummyVertexBuffer != null) {
            dummyVertexBuffer.close();
            dummyVertexBuffer = null;
        }
        if (dataBuffer != null) {
            MemoryUtil.memFree(dataBuffer);
            dataBuffer = null;
        }
        initialized = false;
    }
}

