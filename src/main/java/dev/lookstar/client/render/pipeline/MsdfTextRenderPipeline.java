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
import dev.lookstar.client.render.font.MsdfFont;
import dev.lookstar.client.render.font.MsdfGlyph;
import dev.lookstar.client.render.shader.LookStarShaders;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class MsdfTextRenderPipeline {

    private static final int MAX_GLYPHS = 128;
    private static final int MSDF_DATA_SIZE = 128;
    private static final int GLYPH_DATA_SIZE = MAX_GLYPHS * 2 * 16;

    private static RenderPipeline pipeline;
    private static RenderPipeline glowPipeline;
    private static GpuBuffer msdfBuffer;
    private static GpuBuffer glyphBuffer;
    private static ByteBuffer msdfData;
    private static ByteBuffer glyphData;
    private static boolean initialized = false;

    public static void init() {
        if (initialized) {
            initGlow();
            return;
        }

        try {
            LookStarClient.LOGGER.info("Initializing MSDF text shaders and buffers");
            pipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("msdf"))
                    .withVertexShader(LookStarShaders.MSDF_TEXT.vertex())
                    .withFragmentShader(LookStarShaders.MSDF_TEXT.fragment())
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                    .withUniform("MsdfData", UniformType.UNIFORM_BUFFER)
                    .withUniform("GlyphData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();

            msdfBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "Msdf2D MsdfData",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    MSDF_DATA_SIZE);

            glyphBuffer = RenderSystem.getDevice().createBuffer(
                    () -> "Msdf2D GlyphData",
                    GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                    GLYPH_DATA_SIZE);

            msdfData = MemoryUtil.memAlloc(MSDF_DATA_SIZE);
            glyphData = MemoryUtil.memAlloc(GLYPH_DATA_SIZE);
            initialized = true;
            initGlow();
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to initialize MSDF text pipeline", e);
        }
    }

    private static void initGlow() {
        if (glowPipeline != null) return;

        try {
            glowPipeline = RenderPipeline.builder()
                    .withLocation(LookStarShaders.id("msdf_glow"))
                    .withVertexShader(LookStarShaders.MSDF_GLOW.vertex())
                    .withFragmentShader(LookStarShaders.MSDF_GLOW.fragment())
                    .withVertexFormat(VertexFormat.builder().build(), VertexFormat.Mode.TRIANGLES)
                    .withUniform("MsdfData", UniformType.UNIFORM_BUFFER)
                    .withUniform("GlyphData", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withBlend(BlendFunction.TRANSLUCENT)
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(false)
                    .withCull(false)
                    .build();
        } catch (Exception e) {
            LookStarClient.LOGGER.error("Failed to initialize MSDF glow pipeline", e);
        }
    }

    public static void drawString(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size,
                                  int color, float rotation, float z) {
        if (!initialized || font == null || font.isLoaded() || text.isEmpty())
            return;

        float scale = size / font.getEmSize();
        float baseline = y + font.getAscender() * scale;

        msdfData.clear();
        putMatrix(msdfData, matrix);
        putColor(msdfData, color);
        msdfData.putFloat(font.getPxRange()).putFloat((float) Math.toRadians(rotation)).putFloat(0).putFloat(0);
        msdfData.putFloat(z).putFloat(0).putFloat(0).putFloat(0);
        msdfData.flip();

        int glyphCount = writeGlyphs(font, text, x, baseline, scale);
        if (glyphCount == 0) return;

        render(font, glyphCount);
    }

    public static void drawStringGlow(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size,
                                      int textColor, int glowColor, float glowIntensity, float z) {
        if (!initialized || glowPipeline == null || font == null || font.isLoaded() || text.isEmpty())
            return;

        float scale = size / font.getEmSize();
        float baseline = y + font.getAscender() * scale;

        msdfData.clear();
        putMatrix(msdfData, matrix);
        putColor(msdfData, textColor);
        putColor(msdfData, glowColor);
        msdfData.putFloat(font.getPxRange()).putFloat(glowIntensity).putFloat(0).putFloat(0);
        msdfData.putFloat(z).putFloat(0).putFloat(0).putFloat(0);
        msdfData.flip();

        int glyphCount = writeGlyphs(font, text, x, baseline, scale);
        if (glyphCount == 0) return;

        renderGlow(font, glyphCount);
    }

    public static void drawStringColored(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size,
                                         int[] colors, float z) {
        if (!initialized || font == null || font.isLoaded() || text.isEmpty())
            return;

        float scale = size / font.getEmSize();
        float cursorX = x;
        float baseline = y + font.getAscender() * scale;

        for (int i = 0; i < text.length(); i++) {
            int ch = text.charAt(i);
            MsdfGlyph glyph = font.getGlyph(ch);
            if (glyph == null) {
                glyph = font.getGlyph('?');
                if (glyph == null)
                    continue;
            }

            if (glyph.width() > 0 && glyph.height() > 0) {
                int color = colors[i % colors.length];
                drawGlyph(matrix, font, glyph, cursorX, baseline, scale, color, 0.0f, z);
            }

            cursorX += glyph.advance() * scale;
        }
    }

    public static float drawGlyph(Matrix4f matrix, MsdfFont font, MsdfGlyph glyph, float cursorX, float baseline,
                                  float scale, int color, float rotation, float z) {
        if (!initialized || font == null || glyph == null)
            return 0;

        msdfData.clear();
        putMatrix(msdfData, matrix);
        putColor(msdfData, color);
        msdfData.putFloat(font.getPxRange()).putFloat((float) Math.toRadians(rotation)).putFloat(0).putFloat(0);
        msdfData.putFloat(z).putFloat(0).putFloat(0).putFloat(0);
        msdfData.flip();

        glyphData.clear();
        putGlyph(glyphData, glyph, cursorX, baseline, scale);
        glyphData.flip();

        render(font, 1);
        return glyph.advance() * scale;
    }

    private static int writeGlyphs(MsdfFont font, String text, float cursorX, float baseline, float scale) {
        glyphData.clear();
        int glyphCount = 0;

        for (int i = 0; i < text.length() && glyphCount < MAX_GLYPHS; i++) {
            MsdfGlyph glyph = font.getGlyph(text.charAt(i));
            if (glyph == null) {
                glyph = font.getGlyph('?');
                if (glyph == null) continue;
            }

            if (glyph.width() > 0 && glyph.height() > 0) {
                putGlyph(glyphData, glyph, cursorX, baseline, scale);
                glyphCount++;
            }

            cursorX += glyph.advance() * scale;
        }

        glyphData.flip();
        return glyphCount;
    }

    private static void putGlyph(ByteBuffer buffer, MsdfGlyph glyph, float cursorX, float baseline, float scale) {
        float gx = cursorX + glyph.bearingX() * scale;
        float gy = baseline - glyph.bearingY() * scale;
        float gw = glyph.width() * scale;
        float gh = glyph.height() * scale;

        buffer.putFloat(gx).putFloat(gy).putFloat(gw).putFloat(gh);
        buffer.putFloat(glyph.u0()).putFloat(glyph.v0());
        buffer.putFloat(glyph.u1() - glyph.u0()).putFloat(glyph.v1() - glyph.v0());
    }

    private static void putMatrix(ByteBuffer buffer, Matrix4f matrix) {
        buffer.putFloat(matrix.m00()).putFloat(matrix.m01()).putFloat(matrix.m02()).putFloat(matrix.m03());
        buffer.putFloat(matrix.m10()).putFloat(matrix.m11()).putFloat(matrix.m12()).putFloat(matrix.m13());
        buffer.putFloat(matrix.m20()).putFloat(matrix.m21()).putFloat(matrix.m22()).putFloat(matrix.m23());
        buffer.putFloat(matrix.m30()).putFloat(matrix.m31()).putFloat(matrix.m32()).putFloat(matrix.m33());
    }

    private static void putColor(ByteBuffer buffer, int color) {
        buffer.putFloat(ColorUtil.redf(color));
        buffer.putFloat(ColorUtil.greenf(color));
        buffer.putFloat(ColorUtil.bluef(color));
        buffer.putFloat(ColorUtil.alphaf(color));
    }

    private static void render(MsdfFont font, int glyphCount) {
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
        GpuTextureView colorTexture = framebuffer.getColorTextureView();
        GpuTextureView depthTexture = framebuffer.getDepthTextureView();
        if (colorTexture == null || depthTexture == null || font.getTextureView() == null) return;
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

        encoder.writeToBuffer(msdfBuffer.slice(), msdfData);
        encoder.writeToBuffer(glyphBuffer.slice(), glyphData);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "Msdf2D",
                colorTexture,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            pass.setUniform("MsdfData", msdfBuffer);
            pass.setUniform("GlyphData", glyphBuffer);
            pass.bindTexture("Sampler0", font.getTextureView(), sampler);
            pass.draw(0, glyphCount * 6);
        }
    }

    private static void renderGlow(MsdfFont font, int glyphCount) {
        GpuSampler sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        RenderTarget framebuffer = Minecraft.getInstance().getMainRenderTarget();
        GpuTextureView colorTexture = framebuffer.getColorTextureView();
        GpuTextureView depthTexture = framebuffer.getDepthTextureView();
        if (colorTexture == null || depthTexture == null || font.getTextureView() == null) return;
        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

        encoder.writeToBuffer(msdfBuffer.slice(), msdfData);
        encoder.writeToBuffer(glyphBuffer.slice(), glyphData);

        try (RenderPass pass = encoder.createRenderPass(
                () -> "MsdfGlow2D",
                colorTexture,
                OptionalInt.empty(),
                null,
                OptionalDouble.empty())) {
            pass.setPipeline(glowPipeline);
            pass.setUniform("MsdfData", msdfBuffer);
            pass.setUniform("GlyphData", glyphBuffer);
            pass.bindTexture("Sampler0", font.getTextureView(), sampler);
            pass.draw(0, glyphCount * 6);
        }
    }

    public static void shutdown() {
        if (msdfBuffer != null) {
            msdfBuffer.close();
            msdfBuffer = null;
        }
        if (glyphBuffer != null) {
            glyphBuffer.close();
            glyphBuffer = null;
        }
        if (msdfData != null) {
            MemoryUtil.memFree(msdfData);
            msdfData = null;
        }
        if (glyphData != null) {
            MemoryUtil.memFree(glyphData);
            glyphData = null;
        }
        glowPipeline = null;
        initialized = false;
    }
}
