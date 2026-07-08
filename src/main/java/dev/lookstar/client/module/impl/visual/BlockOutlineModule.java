package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.BlockOutlineEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.pvp.AspectRatioModule;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.BlockOutlineRenderer;
import dev.lookstar.client.render.WorldRenderQueue;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.awt.*;

@ModuleMetadata(name = "BlockOutline", description = "Подсвечивает выбранный блок настраиваемой обводкой", category = ModuleCategory.VISUAL)
public class BlockOutlineModule extends ClientModule {

    public final ModeSetting mode = new ModeSetting("Режим", "Ванилла", "Ванилла", "Шейдер");
    public final ModeSetting shaderType = new ModeSetting("Тип Шейдера", "Plasma", "Plasma", "Nebula", "Starfield", "Cobweb", "Solid");

    public final BooleanSetting animation = new BooleanSetting("Анимация", true);
    public final NumberSetting animSpeed = new NumberSetting("Скорость", 0.01, 0.15, 1.0);

    public ColorSetting color = new ColorSetting("Цвет", new Color(131, 166, 232, 255));
    public BooleanSetting fill = new BooleanSetting("Заливка", true);
    public NumberSetting fillAlpha = new NumberSetting("Прозрачность заливки", 0, 60, 255);
    public BooleanSetting outline = new BooleanSetting("Обводка", true);

    private double animX, animY, animZ;
    private BlockPos lastPos;
    private boolean firstSelection = true;
    private long lastMS = System.currentTimeMillis();

    public BlockOutlineModule() {
        addSettings(mode, shaderType, animation, animSpeed, color, fill, fillAlpha, outline);
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent event) {
        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
        if (mc.level == null || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) {
            firstSelection = true;
            lastPos = null;
            return;
        }

        BlockHitResult blockHit = (BlockHitResult) mc.hitResult;
        BlockPos targetPos = blockHit.getBlockPos();
        BlockState state = mc.level.getBlockState(targetPos);
        VoxelShape shape = state.getShape(mc.level, targetPos);
        if (shape.isEmpty()) return;

        long currentMS = System.currentTimeMillis();
        long deltaMS = currentMS - lastMS;
        lastMS = currentMS;

        updateAnimation(targetPos, deltaMS);
        lastPos = targetPos;

        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cameraPos = camera.position();
        PoseStack matrices = event.getMatrices();
        Color c = color.getColor();

        if (mode.is("Ванилла")) {
            renderVanilla(matrices, shape, cameraPos, c);
        } else {
            renderShader(targetPos.getBottomCenter(), cameraPos, c, camera);
        }
    }

    @SubscribeEvent
    public void onBlockOutline(BlockOutlineEvent event) {
        if (this.isState() && !this.mode.is("Ванилла")) {
            event.cancel();
        }
    }

    private void updateAnimation(BlockPos targetPos, long deltaMS) {
        if (animation.isEnabled()) {
            double frameSpeed = 1.0 - Math.pow(1.0 - animSpeed.getValue(), deltaMS / 50.0);
            if (firstSelection || lastPos == null) {
                animX = targetPos.getX();
                animY = targetPos.getY();
                animZ = targetPos.getZ();
                firstSelection = false;
            } else {
                animX = lerp(animX, targetPos.getX(), frameSpeed);
                animY = lerp(animY, targetPos.getY(), frameSpeed);
                animZ = lerp(animZ, targetPos.getZ(), frameSpeed);
            }
        } else {
            animX = targetPos.getX();
            animY = targetPos.getY();
            animZ = targetPos.getZ();
        }
    }

    private void renderVanilla(PoseStack matrices, VoxelShape shape, Vec3 cameraPos, Color c) {
        matrices.pushPose();
        matrices.translate(animX - cameraPos.x, animY - cameraPos.y, animZ - cameraPos.z);

        Matrix4f matrix = matrices.last().pose();
        var source = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = source.getBuffer(RenderTypes.debugQuads());

        float r = c.getRed() / 255f, g = c.getGreen() / 255f, b = c.getBlue() / 255f;
        float fA = (float) (fillAlpha.getValue() / 255.0);
        float lineAlpha = c.getAlpha() / 255f;
        float eps = 0.002f;

        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
            if (fill.isEnabled()) {
                drawFilledBox(matrix, buffer, (float) x1 - eps, (float) y1 - eps, (float) z1 - eps, (float) x2 + eps, (float) y2 + eps, (float) z2 + eps, r, g, b, fA);
            }
            if (outline.isEnabled()) {
                drawOutline(matrix, buffer, (float) x1 - eps, (float) y1 - eps, (float) z1 - eps, (float) x2 + eps, (float) y2 + eps, (float) z2 + eps, r, g, b, lineAlpha);
            }
        });

        source.endBatch(RenderTypes.debugQuads());
        matrices.popPose();
    }

    private void renderShader(Vec3 animatedPos, Vec3 camPos, Color c, Camera camera) {
        // КОМБИНИРУЕМ: Проекция (перспектива) * Вид (поворот камеры)
        // Это создает полноценную MVP-базу для шейдера
        Matrix4f matrix = new Matrix4f(WorldRenderQueue.lastProjMat);
        matrix.mul(WorldRenderQueue.lastWorldSpaceMatrix);

        var pipeline = switch (shaderType.getCurrentMode()) {
            case "Nebula" -> dev.lookstar.client.render.BlockOutlineRenderer.NEBULA;
            case "Starfield" -> dev.lookstar.client.render.BlockOutlineRenderer.STARFIELD;
            case "Cobweb" -> dev.lookstar.client.render.BlockOutlineRenderer.COBWEB;
            case "Solid" -> dev.lookstar.client.render.BlockOutlineRenderer.SOLID;
            default -> dev.lookstar.client.render.BlockOutlineRenderer.PLASMA;
        };

        float alpha = (fill.isEnabled()) ? (fillAlpha.getValue() / 255.0f) * 1.5f : 0.0f;

        if (fill.isEnabled() && alpha < 0.2f) {
            alpha = 0.2f;
        }

        Vec3 smoothPos = new Vec3(animX, animY, animZ);

        // Передаем скомбинированную матрицу
        BlockOutlineRenderer.render(pipeline, smoothPos, lastPos, matrix, camPos, c.getRGB(), alpha);
    }

    private Matrix4f calculateCameraProjectionMatrix(Camera camera) {
        float currentFov = mc.gameRenderer.getFov(camera, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), true);

        float aspectRatio;

        AspectRatioModule aspectModule = LookStarClient.getInstance().getModuleRegistry().getModule(AspectRatioModule.class);

        if (aspectModule != null && aspectModule.isState()) {
            aspectRatio = (float) aspectModule.ratio.getCurrent();
        } else {
            aspectRatio = (float) mc.getWindow().getWidth() / (float) mc.getWindow().getHeight();
        }

        Matrix4f projMatrix = new Matrix4f().setPerspective((float) Math.toRadians(currentFov), aspectRatio, 0.05f, 1000f);
        Matrix4f viewMatrix = new Matrix4f().rotation(camera.rotation().conjugate());
        return projMatrix.mul(viewMatrix);
    }

    private void drawOutline(Matrix4f mat, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {
        float lw = 0.004f;
        drawFilledBox(mat, vc, x1, y1, z1, x2, y1 + lw, z1 + lw, r, g, b, a);
        drawFilledBox(mat, vc, x1, y1, z2 - lw, x2, y1 + lw, z2, r, g, b, a);
        drawFilledBox(mat, vc, x1, y1, z1, x1 + lw, y1 + lw, z2, r, g, b, a);
        drawFilledBox(mat, vc, x2 - lw, y1, z1, x2, y1 + lw, z2, r, g, b, a);
        drawFilledBox(mat, vc, x1, y2 - lw, z1, x2, y2, z1 + lw, r, g, b, a);
        drawFilledBox(mat, vc, x1, y2 - lw, z2 - lw, x2, y2, z2, r, g, b, a);
        drawFilledBox(mat, vc, x1, y2 - lw, z1, x1 + lw, y2, z2, r, g, b, a);
        drawFilledBox(mat, vc, x2 - lw, y2 - lw, z1, x2, y2, z2, r, g, b, a);
        drawFilledBox(mat, vc, x1, y1, z1, x1 + lw, y2, z1 + lw, r, g, b, a);
        drawFilledBox(mat, vc, x2 - lw, y1, z1, x2, y2, z1 + lw, r, g, b, a);
        drawFilledBox(mat, vc, x1, y1, z2 - lw, x1 + lw, y2, z2, r, g, b, a);
        drawFilledBox(mat, vc, x2 - lw, y1, z2 - lw, x2, y2, z2, r, g, b, a);
    }

    private void drawFilledBox(Matrix4f mat, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, a);
        WorldRenderQueue.quad(vc, mat, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, r, g, b, a);
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, b, a);
        WorldRenderQueue.quad(vc, mat, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, a);
        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, a);
        WorldRenderQueue.quad(vc, mat, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, b, a);
    }


    private double lerp(double start, double end, double delta) {
        return start + (end - start) * delta;
    }
}


//package dev.lookstar.client.module.impl.visual;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.blaze3d.vertex.VertexConsumer;
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.impl.pvp.AspectRatioModule;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.ColorSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.BlockOutlineRenderer;
//import dev.lookstar.client.render.WorldRenderQueue;
//import net.minecraft.client.Camera;
//import net.minecraft.client.renderer.rendertype.RenderTypes;
//import net.minecraft.core.BlockPos;
//import net.minecraft.world.level.block.state.BlockState;
//import net.minecraft.world.phys.BlockHitResult;
//import net.minecraft.world.phys.HitResult;
//import net.minecraft.world.phys.Vec3;
//import net.minecraft.world.phys.shapes.VoxelShape;
//import org.joml.Matrix4f;
//
//import java.awt.*;
//
//@ModuleMetadata(name = "BlockOutline", description = "Подсвечивает выбранный блок настраиваемой обводкой", category = ModuleCategory.VISUAL)
//public class BlockOutlineModule extends ClientModule {
//
//    public final ModeSetting mode = new ModeSetting("Режим", "Ванилла", "Ванилла", "Шейдер");
//    public final ModeSetting shaderType = new ModeSetting("Тип Шейдера", "Plasma", "Plasma", "Nebula", "Starfield", "Cobweb", "Solid");
//
//    public final BooleanSetting animation = new BooleanSetting("Анимация", true);
//    public final NumberSetting animSpeed = new NumberSetting("Скорость", 0.01, 0.15, 1.0);
//
//    public ColorSetting color = new ColorSetting("Цвет", new Color(131, 166, 232, 255));
//    public BooleanSetting fill = new BooleanSetting("Заливка", true);
//    public NumberSetting fillAlpha = new NumberSetting("Прозрачность заливки", 0, 60, 255);
//    public BooleanSetting outline = new BooleanSetting("Обводка", true);
//
//    private double animX, animY, animZ;
//    private BlockPos lastPos;
//    private boolean firstSelection = true;
//    private long lastMS = System.currentTimeMillis();
//
//    public BlockOutlineModule() {
//        addSettings(mode, shaderType, animation, animSpeed, color, fill, fillAlpha, outline);
//    }
//
//    @SubscribeEvent
//    public void onRender3D(WorldRenderEvent event) {
//        if (event.getStage() != WorldRenderEvent.Stage.AFTER_LEVEL) return;
//        if (mc.level == null || mc.hitResult == null || mc.hitResult.getType() != HitResult.Type.BLOCK) {
//            firstSelection = true;
//            lastPos = null;
//            return;
//        }
//
//        BlockHitResult blockHit = (BlockHitResult) mc.hitResult;
//        BlockPos targetPos = blockHit.getBlockPos();
//        BlockState state = mc.level.getBlockState(targetPos);
//        VoxelShape shape = state.getShape(mc.level, targetPos);
//        if (shape.isEmpty()) return;
//
//        long currentMS = System.currentTimeMillis();
//        long deltaMS = currentMS - lastMS;
//        lastMS = currentMS;
//
//        updateAnimation(targetPos, deltaMS);
//        lastPos = targetPos;
//
//        Camera camera = mc.gameRenderer.getMainCamera();
//        Vec3 cameraPos = camera.position();
//        PoseStack matrices = event.getMatrices();
//        Color c = color.getColor();
//
//        if (mode.is("Ванилла")) {
//            renderVanilla(matrices, shape, cameraPos, c);
//        } else {
//            renderShader(targetPos.getBottomCenter(), cameraPos, c, camera, event.getWorldProjectionMatrix());
//        }
//    }
//
//    private void updateAnimation(BlockPos targetPos, long deltaMS) {
//        if (animation.isEnabled()) {
//            double frameSpeed = 1.0 - Math.pow(1.0 - animSpeed.getValue(), deltaMS / 50.0);
//            if (firstSelection || lastPos == null) {
//                animX = targetPos.getX();
//                animY = targetPos.getY();
//                animZ = targetPos.getZ();
//                firstSelection = false;
//            } else {
//                animX = lerp(animX, targetPos.getX(), frameSpeed);
//                animY = lerp(animY, targetPos.getY(), frameSpeed);
//                animZ = lerp(animZ, targetPos.getZ(), frameSpeed);
//            }
//        } else {
//            animX = targetPos.getX();
//            animY = targetPos.getY();
//            animZ = targetPos.getZ();
//        }
//    }
//
//    private void renderVanilla(PoseStack matrices, VoxelShape shape, Vec3 cameraPos, Color c) {
//        matrices.pushPose();
//        matrices.translate(animX - cameraPos.x, animY - cameraPos.y, animZ - cameraPos.z);
//
//        Matrix4f matrix = matrices.last().pose();
//        var source = mc.renderBuffers().bufferSource();
//        VertexConsumer buffer = source.getBuffer(RenderTypes.debugQuads());
//
//        float r = c.getRed() / 255f, g = c.getGreen() / 255f, b = c.getBlue() / 255f;
//        float fA = (float) (fillAlpha.getValue() / 255.0);
//        float lineAlpha = c.getAlpha() / 255f;
//        float eps = 0.002f;
//
//        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> {
//            if (fill.isEnabled()) {
//                drawFilledBox(matrix, buffer, (float) x1 - eps, (float) y1 - eps, (float) z1 - eps, (float) x2 + eps, (float) y2 + eps, (float) z2 + eps, r, g, b, fA);
//            }
//            if (outline.isEnabled()) {
//                drawOutline(matrix, buffer, (float) x1 - eps, (float) y1 - eps, (float) z1 - eps, (float) x2 + eps, (float) y2 + eps, (float) z2 + eps, r, g, b, lineAlpha);
//            }
//        });
//
//        source.endBatch(RenderTypes.debugQuads());
//        matrices.popPose();
//    }
//
//    private void renderShader(Vec3 animatedPos, Vec3 camPos, Color c, Camera camera, Matrix4f worldProjectionMatrix) {
//
//        Matrix4f combined = worldProjectionMatrix != null
//                ? worldProjectionMatrix
//                : calculateCameraProjectionMatrix(camera);
//
//        var pipeline = switch (shaderType.getCurrentMode()) {
//
//            case "Nebula" -> dev.lookstar.client.render.BlockOutlineRenderer.NEBULA;
//            case "Starfield" -> dev.lookstar.client.render.BlockOutlineRenderer.STARFIELD;
//            case "Cobweb" -> dev.lookstar.client.render.BlockOutlineRenderer.COBWEB;
//            case "Solid" -> dev.lookstar.client.render.BlockOutlineRenderer.SOLID;
//            default -> dev.lookstar.client.render.BlockOutlineRenderer.PLASMA;
//        };
//
//        float alpha = (fillAlpha.getValue() / 255.0f) * 1.5f;
//
//        if (!fill.isEnabled()) {
//            alpha = 0.0f;
//        }
//
//        if (fill.isEnabled() && alpha < 0.2f) {
//            alpha = 0.2f;
//        }
//
//        Vec3 smoothPos = new Vec3(animX, animY, animZ);
//
//        BlockOutlineRenderer.render(pipeline, smoothPos, lastPos, combined, camPos, c.getRGB(), alpha);
//    }
//
//    private Matrix4f calculateCameraProjectionMatrix(Camera camera) {
//        float currentFov = mc.gameRenderer.getFov(camera, mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), true);
//
//        float aspectRatio;
//
//        AspectRatioModule aspectModule = LookStarClient.getInstance().getModuleRegistry().getModule(AspectRatioModule.class);
//
//        if (aspectModule != null && aspectModule.isState()) {
//            aspectRatio = (float) aspectModule.ratio.getCurrent();
//        } else {
//            aspectRatio = (float) mc.getWindow().getWidth() / (float) mc.getWindow().getHeight();
//        }
//
//        Matrix4f projMatrix = new Matrix4f().setPerspective((float) Math.toRadians(currentFov), aspectRatio, 0.05f, 1000f);
//        Matrix4f viewMatrix = new Matrix4f().rotation(camera.rotation().conjugate());
//        return projMatrix.mul(viewMatrix);
//    }
//
//    private void drawOutline(Matrix4f mat, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {
//        float lw = 0.004f;
//        drawFilledBox(mat, vc, x1, y1, z1, x2, y1 + lw, z1 + lw, r, g, b, a);
//        drawFilledBox(mat, vc, x1, y1, z2 - lw, x2, y1 + lw, z2, r, g, b, a);
//        drawFilledBox(mat, vc, x1, y1, z1, x1 + lw, y1 + lw, z2, r, g, b, a);
//        drawFilledBox(mat, vc, x2 - lw, y1, z1, x2, y1 + lw, z2, r, g, b, a);
//        drawFilledBox(mat, vc, x1, y2 - lw, z1, x2, y2, z1 + lw, r, g, b, a);
//        drawFilledBox(mat, vc, x1, y2 - lw, z2 - lw, x2, y2, z2, r, g, b, a);
//        drawFilledBox(mat, vc, x1, y2 - lw, z1, x1 + lw, y2, z2, r, g, b, a);
//        drawFilledBox(mat, vc, x2 - lw, y2 - lw, z1, x2, y2, z2, r, g, b, a);
//        drawFilledBox(mat, vc, x1, y1, z1, x1 + lw, y2, z1 + lw, r, g, b, a);
//        drawFilledBox(mat, vc, x2 - lw, y1, z1, x2, y2, z1 + lw, r, g, b, a);
//        drawFilledBox(mat, vc, x1, y1, z2 - lw, x1 + lw, y2, z2, r, g, b, a);
//        drawFilledBox(mat, vc, x2 - lw, y1, z2 - lw, x2, y2, z2, r, g, b, a);
//    }
//
//    private void drawFilledBox(Matrix4f mat, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2, float r, float g, float b, float a) {
//        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2, r, g, b, a);
//        WorldRenderQueue.quad(vc, mat, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1, r, g, b, a);
//        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1, r, g, b, a);
//        WorldRenderQueue.quad(vc, mat, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2, r, g, b, a);
//        WorldRenderQueue.quad(vc, mat, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1, r, g, b, a);
//        WorldRenderQueue.quad(vc, mat, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2, r, g, b, a);
//    }
//
//
//    private double lerp(double start, double end, double delta) {
//        return start + (end - start) * delta;
//    }
//}
