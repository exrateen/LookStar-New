package dev.lookstar.client.hooks;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.BlockOutlineEvent;
import dev.lookstar.client.event.payload.render.HandGlowEvent;
import dev.lookstar.client.event.payload.render.HurtCameraEvent;
import dev.lookstar.client.event.payload.render.ProjectionMatrixEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.gui.TopLayerScreen;
import dev.lookstar.client.render.hand.HandsFlameRenderer;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Quaternionf;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class GameRendererHooks {

    private GameRendererHooks() {
    }

    public interface BobApplier {
        void apply(@NonNull PoseStack poseStack, float tickDelta);
    }

    public static void renderTopLayer(@NonNull GuiGraphics context) {
        if (Minecraft.getInstance().screen instanceof TopLayerScreen gui) {
            context.pose().pushMatrix();
            try {
                gui.renderTopLayer(context);
            } finally {
                context.pose().popMatrix();
            }
        }
    }

    public static void onGetProjectionMatrix(float fovDegrees, float renderDistance, @NonNull CallbackInfoReturnable<Matrix4f> cir) {
        if (!LookStarClient.isInitialized()) {
            return;
        }

        ProjectionMatrixEvent event = new ProjectionMatrixEvent(fovDegrees, renderDistance);
        LookStarClient.getInstance().getEventBus().post(event);

        if (event.getMatrix() != null) {
            cir.setReturnValue(event.getMatrix());
        }
    }

    public static boolean onShouldRenderBlockOutline(boolean original) {
        if (!LookStarClient.isInitialized()) {
            return original;
        }

        BlockOutlineEvent event = new BlockOutlineEvent(original);
        LookStarClient.getInstance().getEventBus().post(event);
        return !event.isCancelled() && original;
    }

    public static void onWorldRender(
            @NonNull Matrix4f view,
            float tickDelta,
            @NonNull PoseStack matrixStack,
            @NonNull Camera camera,
            @NonNull BobApplier applyBobHurt,
            @NonNull BobApplier applyBobView
    ) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null || mc.player == null) {
            return;
        }

        PoseStack worldSpaceStack = new PoseStack();
        worldSpaceStack.mulPose(Axis.XP.rotationDegrees(camera.xRot()));
        worldSpaceStack.mulPose(Axis.YP.rotationDegrees(camera.yRot() + 180.0F));

        GameRenderer gameRenderer = mc.gameRenderer;

        float zoomedFov = gameRenderer.getFov(camera, tickDelta, true);
        Matrix4f zoomedProjection = gameRenderer.getProjectionMatrix(zoomedFov);

        float normalFov = mc.options.fov().get().floatValue();
        Matrix4f normalProjection = gameRenderer.getProjectionMatrix(normalFov);

        WorldRenderQueue.lastProjMat.set(zoomedProjection);
        WorldRenderQueue.lastWorldSpaceMatrix.set(worldSpaceStack.last().pose());

        WorldRenderQueue.setLastWorldSpaceEntry(matrixStack.last());
        WorldRenderQueue.setLastTickDelta(tickDelta);
        WorldRenderQueue.setLastCameraPos(camera.position());
        WorldRenderQueue.setLastCameraRotation(new Quaternionf(camera.rotation()));

        Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushMatrix().mul(view);

        PoseStack bobStack = new PoseStack();
        bobStack.pushPose();

        HurtCameraEvent hurtEvent = new HurtCameraEvent();
        LookStarClient.getInstance().getEventBus().post(hurtEvent);

        if (!hurtEvent.isCancelled()) {
            applyBobHurt.apply(bobStack, tickDelta);
        }

        if (mc.options.bobView().get()) {
            applyBobView.apply(bobStack, tickDelta);
        }

        Matrix4f invertedBob = new Matrix4f(bobStack.last().pose()).invert();

        modelViewStack.mul(invertedBob);

        WorldRenderQueue.lastModMat.set(RenderSystem.getModelViewMatrix());

        bobStack.popPose();

        WorldRenderEvent event = new WorldRenderEvent(
                matrixStack, tickDelta, WorldRenderEvent.Stage.BEFORE_HAND, view, zoomedProjection, normalProjection
        );

        LookStarClient.getInstance().getEventBus().post(event);
        WorldRenderQueue.onWorldRender(event);

        modelViewStack.popMatrix();
    }

    public static void onRenderGui(boolean tick) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.screen instanceof ProgressScreen) {
            return;
        }
        if (!tick || mc.level == null || mc.player == null) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new HandGlowEvent(HandGlowEvent.Stage.RENDER));
    }

    public static void onPreCaptureHands() {
        LookStarClient.getInstance().getEventBus().post(new HandGlowEvent(HandGlowEvent.Stage.PRE_CAPTURE));
    }

    public static void onPostCaptureHands() {
        LookStarClient.getInstance().getEventBus().post(new HandGlowEvent(HandGlowEvent.Stage.POST_CAPTURE));
    }

    public static void renderHandsFlameBeforeScreenEffects(
            @NonNull FeatureRenderDispatcher dispatcher,
            @NonNull RenderBuffers renderBuffers
    ) {
        if (!HandsFlameRenderer.hasCapturedHands()) {
            return;
        }

        dispatcher.renderAllFeatures();
        renderBuffers.bufferSource().endBatch();
        HandsFlameRenderer.renderCapturedHandsFlame();
    }
}
