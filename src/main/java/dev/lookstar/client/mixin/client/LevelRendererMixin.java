package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.lookstar.client.hooks.LevelRendererHooks;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @ModifyVariable(method = "renderLevel", at = @At(value = "HEAD"), ordinal = 0, argsOnly = true)
    private boolean lookstar$onRenderLevel(boolean original) {
        return LevelRendererHooks.renderLevelStart(original);
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void lookstar$onRenderLevelReturn(GraphicsResourceAllocator allocator, DeltaTracker tickCounter, boolean renderBlockOutline, Camera camera, Matrix4f positionMatrix, Matrix4f basicProjectionMatrix, Matrix4f projectionMatrix, GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky, CallbackInfo ci) {
        LevelRendererHooks.renderLevelEnd(fogBuffer, tickCounter, positionMatrix, basicProjectionMatrix, projectionMatrix);
    }

    @Redirect(method = "method_75413", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"))
    private void lookstar$keepMainDepth(CommandEncoder encoder, GpuTexture texture, double depth) {
    }

    @Inject(method = "doesMobEffectBlockSky", at = @At("HEAD"), cancellable = true)
    private void lookstar$onDoesMobEffectBlockSky(Camera camera, CallbackInfoReturnable<Boolean> cir) {
        LevelRendererHooks.mobEffectBlockSkyStart(camera, cir);
    }

    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true)
    private void lookstar$onAddSkyPass(FrameGraphBuilder frameGraphBuilder, Camera camera, GpuBufferSlice fog, CallbackInfo ci) {
        LevelRendererHooks.skyPassStart(ci);
    }

    @Inject(method = "addCloudsPass", at = @At("HEAD"), cancellable = true)
    private void lookstar$onAddCloudsPass(FrameGraphBuilder frameGraphBuilder, CloudStatus mode, Vec3 cameraPos, long ticks, float tickProgress, int cloudHeight, float cloudRenderDistance, CallbackInfo ci) {
        LevelRendererHooks.cloudsPassStart(ci);
    }
}
