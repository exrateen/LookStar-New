package dev.lookstar.client.render.pipeline;

import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;

/**
 * Захват и блюр текущего кадра (Kawase) — порт ScreenBlur из visauls.
 * Один захват на кадр, дальше все блюр-ректы сэмплят готовую текстуру.
 *
 * Kawase-цепочка — это ~2*N+1 рендер-пассов, поэтому ежекадровый prepare()
 * пропускается, если в предыдущем кадре блюр никто не рисовал
 * (BlurPipeline отмечает использование через markUsed()).
 */
public final class ScreenBlur {

    private static final KawaseBlurPipeline pipeline = KawaseBlurPipeline.get();

    /** Сила захвата по умолчанию — как capture() в visauls (3 итерации, offset 2). */
    private static final int DEFAULT_ITERATIONS = 3;
    private static final float DEFAULT_OFFSET = 2.0f;

    private static GpuTextureView blurredView = null;
    private static int cachedWidth = 0;
    private static int cachedHeight = 0;

    // Кадровая когерентность: рисовали ли блюр в этом/прошлом кадре
    private static boolean usedThisFrame = false;
    private static boolean usedLastFrame = true; // первый кадр захватываем всегда

    private ScreenBlur() {
    }

    /** BlurPipeline зовёт это при каждом запросе блюра. */
    public static void markUsed() {
        usedThisFrame = true;
    }

    /**
     * Ежекадровый захват из HUD, строго один раз за кадр.
     * Если в прошлом кадре блюр не использовался — вся Kawase-цепочка пропускается.
     */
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

    /** Безусловный захват (экраны: пере-захват посреди рендера). */
    public static void capture() {
        usedLastFrame = true;
        doCapture(DEFAULT_ITERATIONS, DEFAULT_OFFSET);
    }

    /** Безусловный захват с заданной силой (экраны знают, что будут рисовать блюр). */
    public static void capture(int size) {
        usedLastFrame = true;
        doCapture(size, size);
    }

    private static void doCapture(int iterations, float offset) {
        Minecraft mc = Minecraft.getInstance();
        var framebuffer = mc.getMainRenderTarget();

        // Захватываем кадр — всё накопленное должно быть уже отрисовано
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
