package dev.lookstar.client.hooks;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.BlockOutlineEvent;
import dev.lookstar.client.event.payload.render.MobEffectBlockSkyEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.impl.visual.SkyShaderModule;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class LevelRendererHooks {

    private LevelRendererHooks() {
    }

    public static boolean renderLevelStart(boolean original) {
        if (!LookStarClient.isInitialized()) {
            return original;
        }

        BlockOutlineEvent event = new BlockOutlineEvent(original);
        LookStarClient.getInstance().getEventBus().post(event);
        return !event.isCancelled() && original;
    }

    public static void renderLevelEnd(
            @Nullable GpuBufferSlice fogBuffer,
            @NonNull DeltaTracker tickCounter,
            @NonNull Matrix4f positionMatrix,
            @NonNull Matrix4f basicProjectionMatrix,
            @NonNull Matrix4f projectionMatrix
    ) {
        SkyShaderModule.setFogBuffer(fogBuffer);
        SkyShaderModule.renderSky();

        PoseStack matrices = new PoseStack();
        matrices.mulPose(new Matrix4f(positionMatrix));

        float tickDelta = tickCounter.getGameTimeDeltaPartialTick(false);

        WorldRenderEvent event = new WorldRenderEvent(
                matrices, tickDelta, WorldRenderEvent.Stage.AFTER_LEVEL, positionMatrix, projectionMatrix, basicProjectionMatrix
        );

        LookStarClient.getInstance().getEventBus().post(event);
    }

    public static void mobEffectBlockSkyStart(@NonNull Camera camera, @NonNull CallbackInfoReturnable<Boolean> cir) {
        Entity entity = camera.entity();

        MobEffectBlockSkyEvent event = new MobEffectBlockSkyEvent(camera, entity);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.isCancelled()) {
            cir.setReturnValue(false);
        }
    }

    public static void skyPassStart(@NonNull CallbackInfo ci) {
        if (SkyShaderModule.shouldCancelSky()) {
            ci.cancel();
        }
    }

    public static void cloudsPassStart(@NonNull CallbackInfo ci) {
        if (SkyShaderModule.shouldCancelClouds()) {
            ci.cancel();
        }
    }
}
