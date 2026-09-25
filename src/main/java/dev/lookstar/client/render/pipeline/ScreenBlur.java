package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;

public final class ScreenBlur {

    private static final KawaseBlurPipeline pipeline = KawaseBlurPipeline.get();

    private static final int DEFAULT_ITERATIONS = 3;
    private static final float DEFAULT_OFFSET = 2.0f;

    private static GpuTextureView blurredView = null;
    private static int cachedWidth = 0;
    private static int cachedHeight = 0;

    private static boolean usedThisFrame = false;
    private static boolean usedLastFrame = true;

    private ScreenBlur() {
    }

    public static void markUsed() {
        usedThisFrame = true;
    }

    public static void frame() {
        boolean wanted = usedThisFrame || usedLastFrame;
        usedLastFrame = usedThisFrame;
        usedThisFrame = false;

        if (!wanted) {
            blurredView = null;
            return;
        }

        doCapture(DEFAULT_ITERATIONS, DEFAULT_OFFSET);
    }

    public static void capture() {
        usedLastFrame = true;
        doCapture(DEFAULT_ITERATIONS, DEFAULT_OFFSET);
    }

    public static void capture(int size) {
        usedLastFrame = true;
        doCapture(size, size);
    }

    private static void doCapture(int iterations, float offset) {
        Minecraft mc = Minecraft.getInstance();
        var framebuffer = mc.getMainRenderTarget();

        try {
            var colorAttachment = framebuffer.getColorTexture();
            var colorAttachmentView = framebuffer.getColorTextureView();
            if (colorAttachment == null || colorAttachmentView == null) {
                blurredView = null;
                return;
            }

            int w = framebuffer.width;
            int h = framebuffer.height;
            if (w <= 0 || h <= 0) {
                blurredView = null;
                return;
            }

            blurredView = pipeline.blur(colorAttachment, colorAttachmentView, w, h, iterations, offset);
            if (blurredView != null) {
                cachedWidth = w;
                cachedHeight = h;
            }
        } catch (Exception e) {
            blurredView = null;
        }
    }

    public static boolean isReady() {
        return blurredView != null;
    }

    public static GpuTextureView getBlurredView() {
        return blurredView;
    }

    public static int getCachedWidth() {
        return cachedWidth;
    }

    public static int getCachedHeight() {
        return cachedHeight;
    }

    public static void invalidate() {
        blurredView = null;
    }

    public static void close() {
        blurredView = null;
        pipeline.close();
    }
}
