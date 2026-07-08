package dev.lookstar.client.module.impl.visual.wave;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;

public record WaveRenderContext(PoseStack matrices, Matrix4f combinedMatrix, Vec3 cameraPos, BlockPos blockPos,
                                Color color, float alpha, float fillAlpha, String shaderType, double surfaceYOffset,
                                double offsetX, double offsetY, double offsetZ) {
}
