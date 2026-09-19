package dev.lookstar.client.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.*;
import dev.lookstar.client.gui.TopLayerScreen;
import dev.lookstar.client.module.impl.pvp.AspectRatioModule;
import dev.lookstar.client.render.hand.HandGlowRenderer;
import dev.lookstar.client.render.hand.HandsFlameRenderer;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Unique
    private static final Minecraft mc = Minecraft.getInstance();

    @Shadow
    @Final
    private FeatureRenderDispatcher featureRenderDispatcher;

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Unique
    private final PoseStack lookstar$matrices = new PoseStack();

    @Shadow
    private float renderDistance;

    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    @Final
    private Camera mainCamera;

    @Shadow
    protected abstract void bobView(PoseStack matrices, float tickDelta);

    @Shadow
    protected abstract void bobHurt(PoseStack matrices, float tickDelta);

    @Inject(method = "getProjectionMatrix", at = @At("TAIL"), cancellable = true)
    private void lookstar$onGetProjectionMatrix(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        if (!LookStarClient.isInitialized()) return;

        ProjectionMatrixEvent event = new ProjectionMatrixEvent(fovDegrees, renderDistance);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.getMatrix() != null)
            cir.setReturnValue(event.getMatrix());
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", shift = At.Shift.AFTER))
    private void lookstar$renderClickGuiTopLayer(DeltaTracker tickCounter, boolean renderLevel, CallbackInfo ci,
                                                 @Local(ordinal = 0) GuiGraphics context) {
        if (minecraft.screen instanceof TopLayerScreen gui) {
            context.pose().pushMatrix();
            try {
                gui.renderTopLayer(context);
            } finally {
                context.pose().popMatrix();
            }
        }
    }

    @ModifyReturnValue(method = "shouldRenderBlockOutline", at = @At("TAIL"))
    private boolean lookstar$onShouldRenderBlockOutline(boolean original) {
        if (!LookStarClient.isInitialized()) return original;

        BlockOutlineEvent event = new BlockOutlineEvent(original);
        LookStarClient.getInstance().getEventBus().post(event);

        return !event.isCancelled() && original;
    }

    @Inject(
            method = "renderLevel",
            at = @At(
                    value = "INVOKE_STRING",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V",
                    args = "ldc=hand"
            )
    )
    private void lookstar$hookWorldRender(
            DeltaTracker tickCounter,
            CallbackInfo ci,
            @Local(ordinal = 1) Matrix4f view,
            @Local(ordinal = 0) float tickDelta,
            @Local PoseStack matrixStack
    ) {
        if (minecraft.level == null || minecraft.player == null) return;

        PoseStack worldSpaceStack = new PoseStack();
        worldSpaceStack.mulPose(Axis.XP.rotationDegrees(mainCamera.xRot()));
        worldSpaceStack.mulPose(Axis.YP.rotationDegrees(mainCamera.yRot() + 180.0F));

        GameRenderer gameRenderer = (GameRenderer) (Object) this;

        // Текущая проекция мира — Zoomify влияет на getFov()
        float zoomedFov = gameRenderer.getFov(mainCamera, tickDelta, true);
        Matrix4f zoomedProjection = gameRenderer.getProjectionMatrix(zoomedFov);

        // Обычная проекция без Zoomify
        float normalFov = minecraft.options.fov().get().floatValue();
        Matrix4f normalProjection = gameRenderer.getProjectionMatrix(normalFov);

        WorldRenderQueue.lastProjMat.set(zoomedProjection);
        WorldRenderQueue.lastWorldSpaceMatrix.set(worldSpaceStack.last().pose());

        WorldRenderQueue.setLastWorldSpaceEntry(matrixStack.last());
        WorldRenderQueue.setLastTickDelta(tickDelta);
        WorldRenderQueue.setLastCameraPos(mainCamera.position());
        WorldRenderQueue.setLastCameraRotation(new Quaternionf(mainCamera.rotation()));

        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix().mul(view);

        lookstar$matrices.pushPose();

        HurtCameraEvent hurtEvent = new HurtCameraEvent();
        LookStarClient.getInstance().getEventBus().post(hurtEvent);

        if (!hurtEvent.isCancelled()) {
            bobHurt(lookstar$matrices, tickDelta);
        }

        if (minecraft.options.bobView().get()) {
            bobView(lookstar$matrices, tickDelta);
        }

        Matrix4f invertedBob =
                new Matrix4f(lookstar$matrices.last().pose()).invert();

        modelViewStack.mul(invertedBob);

        WorldRenderQueue.lastModMat.set(RenderSystem.getModelViewMatrix());

        lookstar$matrices.popPose();

        WorldRenderEvent event = new WorldRenderEvent(
                matrixStack,
                tickDelta,
                WorldRenderEvent.Stage.BEFORE_HAND,
                view,
                zoomedProjection,
                normalProjection
        );

        LookStarClient.getInstance().getEventBus().post(event);
        WorldRenderQueue.onWorldRender(event);

        modelViewStack.popMatrix();
    }
//    @Inject(method = "renderLevel", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=hand"))
//    private void lookstar$hookWorldRender(DeltaTracker tickCounter, CallbackInfo ci, @Local(ordinal = 1) Matrix4f view, @Local(ordinal = 0) float tickDelta, @Local PoseStack matrixStack) {
//        if (minecraft.level == null || minecraft.player == null) return;
//
//        PoseStack worldSpaceStack = new PoseStack();
//        worldSpaceStack.mulPose(Axis.XP.rotationDegrees(mainCamera.xRot()));
//        worldSpaceStack.mulPose(Axis.YP.rotationDegrees(mainCamera.yRot() + 180.0F));
//
//        GameRenderer gameRenderer = (GameRenderer) (Object) this;
//        WorldRenderQueue.lastProjMat.set(gameRenderer.getProjectionMatrix(gameRenderer.getFov(mainCamera, tickDelta, true)));
//        WorldRenderQueue.lastWorldSpaceMatrix.set(worldSpaceStack.last().pose());
//
//        WorldRenderQueue.setLastWorldSpaceEntry(matrixStack.last());
//        WorldRenderQueue.setLastTickDelta(tickDelta);
//        WorldRenderQueue.setLastCameraPos(mainCamera.position());
//        WorldRenderQueue.setLastCameraRotation(new Quaternionf(mainCamera.rotation()));
//
//        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
//        modelViewStack.pushMatrix().mul(view);
//
//        lookstar$matrices.pushPose();
//        HurtCameraEvent hurtEvent = new HurtCameraEvent();
//        LookStarClient.getInstance().getEventBus().post(hurtEvent);
//        if (!hurtEvent.isCancelled()) {
//            bobHurt(lookstar$matrices, tickDelta);
//        }
//        if (minecraft.options.bobView().get()) bobView(lookstar$matrices, tickDelta);
//
//        Matrix4f invertedBob = new Matrix4f(lookstar$matrices.last().pose()).invert();
//        modelViewStack.mul(invertedBob);
//        WorldRenderQueue.lastModMat.set(RenderSystem.getModelViewMatrix());
//        lookstar$matrices.popPose();
//
//        WorldRenderEvent event = new WorldRenderEvent(matrixStack, tickDelta, WorldRenderEvent.Stage.BEFORE_HAND);
//        LookStarClient.getInstance().getEventBus().post(event);
//        WorldRenderQueue.onWorldRender(event);
//
//        modelViewStack.popMatrix();
//    }

    @Inject(method = "render", at = @At("HEAD"))
    private void lookstar$resetHandGlow(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
        HandGlowRenderer.resetOverrides();
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V",
            shift = At.Shift.BEFORE))
    public void hookRender(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
        if (mc.screen instanceof ProgressScreen) return;
        if (!tick || mc.level == null || mc.player == null) return;

        LookStarClient.getInstance().getEventBus().post(new HandGlowEvent(HandGlowEvent.Stage.RENDER));
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"))
    private void lookstar$preHandGlow(float tickDelta, boolean notAffectingFov, Matrix4f viewMatrix, CallbackInfo ci) {
        LookStarClient.getInstance().getEventBus().post(new HandGlowEvent(HandGlowEvent.Stage.PRE_CAPTURE));
    }

    @Inject(method = "renderItemInHand", at = @At("TAIL"))
    private void lookstar$postHandGlow(float tickDelta, boolean notAffectingFov, Matrix4f viewMatrix, CallbackInfo ci) {
        LookStarClient.getInstance().getEventBus().post(new HandGlowEvent(HandGlowEvent.Stage.POST_CAPTURE));
    }
    @Inject(method = "renderItemInHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V"), require = 0)
    private void lookstar$captureHandsScene(float partialTicks, boolean renderBlockOutline, Matrix4f projectionMatrix, CallbackInfo ci) {
        HandsFlameRenderer.captureBeforeHandRender();
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;renderScreenEffect(ZFLnet/minecraft/client/renderer/SubmitNodeCollector;)V"), require = 0)
    private void lookstar$renderHandsFlameBeforeScreenEffects(DeltaTracker deltaTracker, CallbackInfo ci) {
        if (!HandsFlameRenderer.hasCapturedHands()) {
            return;
        }

        featureRenderDispatcher.renderAllFeatures();
        renderBuffers.bufferSource().endBatch();
        HandsFlameRenderer.renderCapturedHandsFlame();
    }
}