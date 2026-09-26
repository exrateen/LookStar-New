package dev.lookstar.client.mixin.client;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.BlockOutlineEvent;
import dev.lookstar.client.event.payload.render.MobEffectBlockSkyEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.impl.visual.SkyShaderModule;
import net.minecraft.client.Camera;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.entity.Entity;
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
        if (!LookStarClient.isInitialized()) {
            return original;
        }

        BlockOutlineEvent event = new BlockOutlineEvent(original);
        LookStarClient.getInstance().getEventBus().post(event);

        return !event.isCancelled() && original;
    }

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void lookstar$onRenderLevelReturn(GraphicsResourceAllocator allocator, DeltaTracker tickCounter, boolean renderBlockOutline, Camera camera, Matrix4f positionMatrix, Matrix4f basicProjectionMatrix, Matrix4f projectionMatrix, GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky, CallbackInfo ci) {
        SkyShaderModule.setFogBuffer(fogBuffer);
        SkyShaderModule.renderSky();

        PoseStack matrices = new PoseStack();
        matrices.mulPose(new Matrix4f(positionMatrix));

        float tickDelta = tickCounter.getGameTimeDeltaPartialTick(false);

        WorldRenderEvent event = new WorldRenderEvent(matrices, tickDelta, WorldRenderEvent.Stage.AFTER_LEVEL, positionMatrix, projectionMatrix,basicProjectionMatrix );

        if (LookStarClient.getInstance().getEventBus() != null) {
            LookStarClient.getInstance().getEventBus().post(event);
        }
    }

    @Redirect(method = "method_75413", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/CommandEncoder;clearDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;D)V"))
    private void lookstar$keepMainDepth(CommandEncoder encoder, GpuTexture texture, double depth) {
    }

    @Inject(method = "doesMobEffectBlockSky", at = @At("HEAD"), cancellable = true)
    private void lookstar$onDoesMobEffectBlockSky(Camera camera, CallbackInfoReturnable<Boolean> cir) {
        Entity entity = camera.entity();

        MobEffectBlockSkyEvent event = new MobEffectBlockSkyEvent(camera, entity);

        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true)
    private void lookstar$onAddSkyPass(FrameGraphBuilder frameGraphBuilder, Camera camera, GpuBufferSlice fog, CallbackInfo ci) {
        if (SkyShaderModule.shouldCancelSky()) {
            ci.cancel();
        }
    }

    @Inject(method = "addCloudsPass", at = @At("HEAD"), cancellable = true)
    private void lookstar$onAddCloudsPass(FrameGraphBuilder frameGraphBuilder, CloudStatus mode, Vec3 cameraPos, long ticks, float tickProgress, int cloudHeight, float cloudRenderDistance, CallbackInfo ci) {
        if (SkyShaderModule.shouldCancelClouds()) {
            ci.cancel();
        }
    }
}
