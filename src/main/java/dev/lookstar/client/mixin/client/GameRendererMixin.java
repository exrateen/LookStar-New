package dev.lookstar.client.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.BlockOutlineEvent;
import dev.lookstar.client.event.payload.render.ProjectionMatrixEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.gui.clickgui.ClickGuiScreen;
import dev.lookstar.client.render.WorldRenderQueue;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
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
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ProjectionMatrixEvent event = new ProjectionMatrixEvent(fovDegrees, renderDistance);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.getMatrix() != null) {
            cir.setReturnValue(event.getMatrix());
        }
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V",
            shift = At.Shift.AFTER))
    private void lookstar$renderClickGuiTopLayer(DeltaTracker tickCounter, boolean renderLevel, CallbackInfo ci,
                                                 @Local(ordinal = 0) GuiGraphics context) {
        if (minecraft.screen instanceof ClickGuiScreen gui) {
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
        if (!LookStarClient.isInitialized()) {
            return original;
        }

        BlockOutlineEvent event = new BlockOutlineEvent(original);
        LookStarClient.getInstance().getEventBus().post(event);

        return !event.isCancelled() && original;
    }




    @Inject(method = "renderLevel", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=hand"))
    private void lookstar$hookWorldRender(DeltaTracker tickCounter, CallbackInfo ci,
                                          @Local(ordinal = 1) Matrix4f view,
                                          @Local(ordinal = 0) float tickDelta,
                                          @Local PoseStack matrixStack) {
        if (minecraft.level == null || minecraft.player == null) {
            return;
        }

        PoseStack worldSpaceStack = new PoseStack();
        worldSpaceStack.mulPose(Axis.XP.rotationDegrees(mainCamera.xRot()));
        worldSpaceStack.mulPose(Axis.YP.rotationDegrees(mainCamera.yRot() + 180.0F));

        GameRenderer gameRenderer = (GameRenderer) (Object) this;
        WorldRenderQueue.lastProjMat.set(gameRenderer.getProjectionMatrix(gameRenderer.getFov(mainCamera, tickDelta, true)));
        WorldRenderQueue.lastWorldSpaceMatrix.set(worldSpaceStack.last().pose());

        WorldRenderQueue.setLastWorldSpaceEntry(matrixStack.last());
        WorldRenderQueue.setLastTickDelta(tickDelta);
        WorldRenderQueue.setLastCameraPos(mainCamera.position());
        WorldRenderQueue.setLastCameraRotation(new Quaternionf(mainCamera.rotation()));

        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix().mul(view);

        lookstar$matrices.pushPose();
        bobHurt(lookstar$matrices, tickDelta);
        if (minecraft.options.bobView().get()) {
            bobView(lookstar$matrices, tickDelta);
        }

        Matrix4f invertedBob = new Matrix4f(lookstar$matrices.last().pose()).invert();
        modelViewStack.mul(invertedBob);
        WorldRenderQueue.lastModMat.set(RenderSystem.getModelViewMatrix());
        lookstar$matrices.popPose();

        WorldRenderEvent event = new WorldRenderEvent(matrixStack, tickDelta, WorldRenderEvent.Stage.BEFORE_HAND);

        LookStarClient.getInstance().getEventBus().post(event);
        WorldRenderQueue.onWorldRender(event);

        modelViewStack.popMatrix();
    }
}
