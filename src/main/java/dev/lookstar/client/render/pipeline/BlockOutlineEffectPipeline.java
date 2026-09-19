package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import dev.lookstar.client.render.shader.LookStarShaders;
import dev.lookstar.client.render.shader.ShaderUniformWriter;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.OptionalDouble;
import java.util.OptionalInt;

public class BlockOutlineEffectPipeline {
    private static final int UNIFORM_SLOTS = 4096;

    private static final VertexFormat XYZ_UV = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("UV0", VertexFormatElement.UV0)
            .build();
    private final String name;
    private final int effectMode;
    private RenderPipeline pipeline;
    private GpuBuffer uniformBuffer;
    private ByteBuffer uniformData;
    private int uniformSlot;

    public BlockOutlineEffectPipeline(String shaderName) {
        this.name = shaderName;
        this.effectMode = effectModeFor(shaderName);
    }

    public BlockOutlineEffectPipeline(String pipelineName, int effectMode) {
        this.name = pipelineName;
        this.effectMode = effectMode;
    }

    private static int effectModeFor(String shaderName) {
        return switch (shaderName) {
            case "nebula" -> 1;
            case "starfield" -> 2;
            case "cobweb" -> 3;
            case "solid" -> 4;
            default -> 0;
        };
    }

    public void init() {
        if (pipeline != null) return;

        pipeline = RenderPipeline.builder()
                .withLocation(LookStarShaders.id("block_outline/" + name))
                .withVertexShader(LookStarShaders.BLOCK_OUTLINE.vertex())
                .withFragmentShader(LookStarShaders.BLOCK_OUTLINE.fragment())
                .withVertexFormat(XYZ_UV, VertexFormat.Mode.TRIANGLES)
                .withUniform("Uniforms", UniformType.UNIFORM_BUFFER)
                .withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
                .withCull(true)
                .withDepthWrite(false)

                .withDepthBias(-1.0f, -1.0f)
                .build();

        uniformBuffer = RenderSystem.getDevice().createBuffer(() -> name + " Uniforms",
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, ShaderUniformWriter.UNIFORM_SIZE * UNIFORM_SLOTS);
        uniformData = MemoryUtil.memAlloc(ShaderUniformWriter.UNIFORM_SIZE);
    }

    public void draw(Matrix4f matrix, GpuBuffer vertexBuffer, int vertexCount, int color, float alpha) {
        if (pipeline == null) init();
        if (pipeline == null || uniformBuffer == null || uniformData == null) return;

        Minecraft mc = Minecraft.getInstance();
        float screenWidth = (float) mc.getWindow().getGuiScaledWidth();
        float screenHeight = (float) mc.getWindow().getGuiScaledHeight();

        ByteBuffer uBuf = uniformData;
        uBuf.clear();
        ShaderUniformWriter.writeStandardUniforms(uBuf, matrix, screenWidth, screenHeight, alpha, color, effectMode);
        uBuf.flip();

        CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
        GpuBufferSlice uniforms = nextUniformSlice();
        encoder.writeToBuffer(uniforms, uBuf);

        RenderTarget fb = mc.getMainRenderTarget();
        GpuTextureView colorTexture = fb.getColorTextureView();
        GpuTextureView depthTexture = fb.getDepthTextureView();
        if (colorTexture != null && depthTexture != null) {
            try (RenderPass pass = encoder.createRenderPass(() -> name + "Pass", colorTexture,
                    OptionalInt.empty(), depthTexture, OptionalDouble.empty())) {

                pass.setPipeline(pipeline);
                pass.setUniform("Uniforms", uniforms);
                pass.setVertexBuffer(0, vertexBuffer);
                pass.draw(0, vertexCount);
            }
        }
    }

    private GpuBufferSlice nextUniformSlice() {
        int slot = uniformSlot++ & (UNIFORM_SLOTS - 1);
        return uniformBuffer.slice((long) slot * ShaderUniformWriter.UNIFORM_SIZE, ShaderUniformWriter.UNIFORM_SIZE);
    }
}
