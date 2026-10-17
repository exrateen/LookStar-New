package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.render.font.LyricTextEffect;
import dev.lookstar.client.render.font.MsdfFont;
import dev.lookstar.client.render.shader.LookStarShaders;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

/**
 * Рендер шрифтов с эффектами.
 * <p>
 * Переиспользует геометрию и uniform-буферы обычного MSDF-пайплайна
 * ({@link MsdfTextRenderPipeline}), но рисует своим фрагментным шейдером:
 * раскрытие строки слева направо по шуму, растворение шумом, заливка «спетой»
 * части строки акцентом, бегущий блик, светящаяся кромка на фронте эффекта
 * и мягкое свечение вокруг глифов.
 * <p>
 * Все параметры приходят обычным uniform-буфером — никаких json-дескрипторов.
 */
public final class MsdfLyricsPipeline {

    /** Шесть vec4 в std140-блоке LyricsData. */
    private static final int LYRICS_DATA_SIZE = 6 * 16;

    private static RenderPipeline pipeline;
    private static GpuBuffer lyricsBuffer;
    private static ByteBuffer lyricsData;
    private static boolean initialized;

    private MsdfLyricsPipeline() {
    }

    public static void init() {
        if (initialized) {
            return;
        }

        try {
            pipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("msdf_lyrics"))
                    .withVertexShader(LookStarShaders.LYRICS_TEXT.vertex())
                    .withFragmentShader(LookStarShaders.LYRICS_TEXT.fragment())
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                    .withUniform("MsdfData", UniformType.UNIFORM_BUFFER)
                    .withUniform("GlyphData", UniformType.UNIFORM_BUFFER)
                    .withUniform("LyricsData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();

            lyricsBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "lookstar:msdf_lyrics_data",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    LYRICS_DATA_SIZE);

            lyricsData = MemoryUtil.memAlloc(LYRICS_DATA_SIZE);
            initialized = true;
            LookStarClient.LOGGER.info("MSDF lyrics render pipeline initialized");
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to init lyrics render pipeline", e);
            shutdown();
        }
    }

    /**
     * Рисует уже подготовленную строку.
     * <p>
     * Ожидает, что {@link MsdfTextRenderPipeline#msdfData} уже заполнен матрицей
     * и цветом строки, а {@link MsdfTextRenderPipeline#glyphData} — глифами.
     *
     * @param textX     левая граница строки (та же координата, что и x при отрисовке)
     * @param textWidth полная ширина строки — по ней считается позиция вдоль строки
     * @param effect    настройки эффектов, {@code enabled} здесь не проверяется
     */
    public static void render(MsdfFont font, int glyphCount, float textX, float textWidth, LyricTextEffect effect) {
        if (glyphCount == 0 || font == null || font.getTextureView() == null) {
            return;
        }
        if (!initialized) {
            init();
            if (!initialized) {
                return;
            }
        }

        RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
        GpuTextureView colorTexture = framebuffer.getColorTextureView();
        GpuTextureView depthTexture = framebuffer.getDepthTextureView();
        if (colorTexture == null || depthTexture == null) {
            return;
        }

        effect.bounds(textX, textWidth);

        lyricsData.clear();
        // uText: x — начало строки, y — ширина строки, z — время, w — масштаб для шума
        lyricsData.putFloat(effect.textPosX).putFloat(effect.maxWidth);
        lyricsData.putFloat(effect.time).putFloat(effect.scale);
        // uAccent
        lyricsData.putFloat(effect.accentR()).putFloat(effect.accentG());
        lyricsData.putFloat(effect.accentB()).putFloat(effect.accentA());
        // uGlow: x — радиус, y — сила, z — мягкость, w — толщина
        lyricsData.putFloat(effect.glowRadius).putFloat(effect.glowIntensity);
        lyricsData.putFloat(effect.softness).putFloat(effect.thickness);
        // uTiming: x — раскрытие, y — растворение, z — спето, w — градиент
        lyricsData.putFloat(effect.progress).putFloat(effect.fade);
        lyricsData.putFloat(effect.sung).putFloat(effect.tint);
        // uGlowColor
        lyricsData.putFloat(effect.glowR()).putFloat(effect.glowG());
        lyricsData.putFloat(effect.glowB()).putFloat(effect.glowA());
        // uShimmer: x — включён ли эффект, y — сила блика, z — частота шума, w — опорная Y
        lyricsData.putFloat(1.0f).putFloat(effect.shimmer);
        lyricsData.putFloat(effect.noiseFrequency).putFloat(effect.yOrigin);
        lyricsData.flip();

        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

        encoder.writeToBuffer(MsdfTextRenderPipeline.msdfBuffer.slice(), MsdfTextRenderPipeline.msdfData);
        encoder.writeToBuffer(MsdfTextRenderPipeline.glyphBuffer.slice(), MsdfTextRenderPipeline.glyphData);
        encoder.writeToBuffer(lyricsBuffer.slice(), lyricsData);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "MsdfLyrics",
                colorTexture,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("MsdfData", MsdfTextRenderPipeline.msdfBuffer);
            pass.setUniform("GlyphData", MsdfTextRenderPipeline.glyphBuffer);
            pass.setUniform("LyricsData", lyricsBuffer);
            pass.bindTexture("Sampler0", font.getTextureView(), sampler);
            pass.draw(0, glyphCount * 6);
        }
    }

    public static void shutdown() {
        if (lyricsBuffer != null) {
            lyricsBuffer.close();
            lyricsBuffer = null;
        }
        if (lyricsData != null) {
            MemoryUtil.memFree(lyricsData);
            lyricsData = null;
        }
        pipeline = null;
        initialized = false;
    }
}