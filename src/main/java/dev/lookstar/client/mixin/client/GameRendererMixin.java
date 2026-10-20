package dev.lookstar.client.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.hooks.GameRendererHooks;
import dev.lookstar.client.render.hand.HandGlowRenderer;
import dev.lookstar.client.render.hand.HandsFlameRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderBuffers;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Shadow
    @Final
    private FeatureRenderDispatcher featureRenderDispatcher;

    @Shadow
    @Final
    private RenderBuffers renderBuffers;

    @Shadow
    private float renderDistance;

    @Shadow
    @Final
    private Camera mainCamera;

    @Shadow
    protected abstract void bobView(PoseStack matrices, float tickDelta);

    @Shadow
    protected abstract void bobHurt(PoseStack matrices, float tickDelta);

    @Inject(method = "getProjectionMatrix", at = @At("TAIL"), cancellable = true)
    private void lookstar$onGetProjectionMatrix(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
        GameRendererHooks.onGetProjectionMatrix(fovDegrees, renderDistance, cir);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", shift = At.Shift.AFTER))
    private void lookstar$renderClickGuiTopLayer(DeltaTracker tickCounter, boolean renderLevel, CallbackInfo ci, @Local(ordinal = 0) GuiGraphics context) {
        GameRendererHooks.renderTopLayer(context);
    }

    @ModifyReturnValue(method = "shouldRenderBlockOutline", at = @At("TAIL"))
    private boolean lookstar$onShouldRenderBlockOutline(boolean original) {
        return GameRendererHooks.onShouldRenderBlockOutline(original);
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=hand"))
    private void lookstar$hookWorldRender(DeltaTracker tickCounter, CallbackInfo ci, @Local(ordinal = 1) Matrix4f view, @Local(ordinal = 0) float tickDelta, @Local PoseStack matrixStack) {
        GameRendererHooks.onWorldRender(view, tickDelta, matrixStack, mainCamera, GameRendererMixin.this::bobHurt, GameRendererMixin.this::bobView);
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void lookstar$resetHandGlow(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
        HandGlowRenderer.resetOverrides();
    }

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private void lookstar$hookRender(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
        GameRendererHooks.onRenderGui(tick);
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"))
    private void lookstar$preHandGlow(float tickDelta, boolean notAffectingFov, Matrix4f viewMatrix, CallbackInfo ci) {
        GameRendererHooks.onPreCaptureHands();
    }

    @Inject(method = "renderItemInHand", at = @At("TAIL"))
    private void lookstar$postHandGlow(float tickDelta, boolean notAffectingFov, Matrix4f viewMatrix, CallbackInfo ci) {
        GameRendererHooks.onPostCaptureHands();
    }

    @Inject(method = "renderItemInHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/player/LocalPlayer;I)V"), require = 0)
    private void lookstar$captureHandsScene(float partialTicks, boolean renderBlockOutline, Matrix4f projectionMatrix, CallbackInfo ci) {
        HandsFlameRenderer.captureBeforeHandRender();
    }

    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ScreenEffectRenderer;renderScreenEffect(ZFLnet/minecraft/client/renderer/SubmitNodeCollector;)V"), require = 0)
    private void lookstar$renderHandsFlameBeforeScreenEffects(DeltaTracker deltaTracker, CallbackInfo ci) {
        GameRendererHooks.renderHandsFlameBeforeScreenEffects(featureRenderDispatcher, renderBuffers);
    }
}
