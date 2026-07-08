package dev.lookstar.client.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.lookstar.client.render.shader.BlockOutlineEffectPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

public class BlockOutlineRenderer {

    public static final BlockOutlineEffectPipeline PLASMA = new BlockOutlineEffectPipeline("plasma");
    public static final BlockOutlineEffectPipeline NEBULA = new BlockOutlineEffectPipeline("nebula");
    public static final BlockOutlineEffectPipeline STARFIELD = new BlockOutlineEffectPipeline("starfield");
    public static final BlockOutlineEffectPipeline COBWEB = new BlockOutlineEffectPipeline("cobweb");
    public static final BlockOutlineEffectPipeline SOLID = new BlockOutlineEffectPipeline("solid");

    private static GpuBuffer cubeBuffer;
    private static GpuBuffer topSurfaceBuffer;

    public static GpuBuffer getCubeBuffer() {
        if (cubeBuffer == null) {
            initCube();
        }
        return cubeBuffer;
    }

    public static GpuBuffer getTopSurfaceBuffer() {
        if (topSurfaceBuffer == null) {
            initTopSurface();
        }
        return topSurfaceBuffer;
    }

    private static void initCube() {
        if (cubeBuffer != null) return;

        float[] vertices = {

                // FRONT
                0, 0, 1, 0, 0,
                1, 0, 1, 1, 0,
                1, 1, 1, 1, 1,

                0, 0, 1, 0, 0,
                1, 1, 1, 1, 1,
                0, 1, 1, 0, 1,

                // BACK
                1, 0, 0, 0, 0,
                0, 0, 0, 1, 0,
                0, 1, 0, 1, 1,

                1, 0, 0, 0, 0,
                0, 1, 0, 1, 1,
                1, 1, 0, 0, 1,

                // LEFT
                0, 0, 0, 0, 0,
                0, 0, 1, 1, 0,
                0, 1, 1, 1, 1,

                0, 0, 0, 0, 0,
                0, 1, 1, 1, 1,
                0, 1, 0, 0, 1,

                // RIGHT
                1, 0, 1, 0, 0,
                1, 0, 0, 1, 0,
                1, 1, 0, 1, 1,

                1, 0, 1, 0, 0,
                1, 1, 0, 1, 1,
                1, 1, 1, 0, 1,

                // TOP
                0, 1, 1, 0, 0,
                1, 1, 1, 1, 0,
                1, 1, 0, 1, 1,

                0, 1, 1, 0, 0,
                1, 1, 0, 1, 1,
                0, 1, 0, 0, 1,

                // BOTTOM
                0, 0, 0, 0, 0,
                1, 0, 0, 1, 0,
                1, 0, 1, 1, 1,

                0, 0, 0, 0, 0,
                1, 0, 1, 1, 1,
                0, 0, 1, 0, 1
        };

        ByteBuffer data = MemoryUtil.memAlloc(vertices.length * 4);

        for (float f : vertices) {
            data.putFloat(f);
        }

        data.flip();

        cubeBuffer = RenderSystem.getDevice().createBuffer(
                () -> "LookStar Cube VBO",
                GpuBuffer.USAGE_VERTEX,
                data
        );

        MemoryUtil.memFree(data);
    }

    private static void initTopSurface() {
        if (topSurfaceBuffer != null) return;

        float[] vertices = {
                0, 0, 0, 0, 0,
                1, 0, 1, 1, 1,
                1, 0, 0, 1, 0,

                0, 0, 0, 0, 0,
                0, 0, 1, 0, 1,
                1, 0, 1, 1, 1
        };

        ByteBuffer data = MemoryUtil.memAlloc(vertices.length * 4);

        for (float vertex : vertices) {
            data.putFloat(vertex);
        }

        data.flip();

        topSurfaceBuffer = RenderSystem.getDevice().createBuffer(
                () -> "LookStar Block Surface VBO",
                GpuBuffer.USAGE_VERTEX,
                data
        );

        MemoryUtil.memFree(data);
    }

    public static void render(
            BlockOutlineEffectPipeline pipeline,
            Vec3 renderPos,
            BlockPos shapePos,
            Matrix4f worldMatrix,
            Vec3 camPos,
            int color,
            float alpha
    ) {

        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) return;

        BlockState state = mc.level.getBlockState(shapePos);
        VoxelShape shape = state.getShape(mc.level, shapePos);

        if (shape.isEmpty()) return;

        Matrix4f blockMatrix = new Matrix4f(worldMatrix);

        blockMatrix.translate(
                (float) (renderPos.x - camPos.x),
                (float) (renderPos.y - camPos.y),
                (float) (renderPos.z - camPos.z)
        );

        Matrix4f boxMatrix = new Matrix4f();

        shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) -> {

            boxMatrix.set(blockMatrix)
                    .translate((float) minX, (float) minY, (float) minZ);

            boxMatrix.scale(
                    (float) (maxX - minX),
                    (float) (maxY - minY),
                    (float) (maxZ - minZ)
            );

            pipeline.draw(
                    boxMatrix,
                    getCubeBuffer(),
                    36,
                    color,
                    alpha
            );
        });
    }

    public static void renderTopSurface(
            BlockOutlineEffectPipeline pipeline,
            Vec3 renderPos,
            Matrix4f worldMatrix,
            Vec3 camPos,
            int color,
            float alpha
    ) {
        Matrix4f surfaceMatrix = new Matrix4f(worldMatrix);

        surfaceMatrix.translate(
                (float) (renderPos.x - camPos.x),
                (float) (renderPos.y - camPos.y),
                (float) (renderPos.z - camPos.z)
        );

        pipeline.draw(
                surfaceMatrix,
                getTopSurfaceBuffer(),
                6,
                color,
                alpha
        );
    }
}
