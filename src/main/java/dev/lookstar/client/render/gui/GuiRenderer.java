package dev.lookstar.client.render.gui;

import dev.lookstar.client.render.pipeline.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

public class GuiRenderer {
    private static final List<Runnable> OVERRIDE_TASKS = new ArrayList<>();
    private static final float Z_OVERRIDE = 0.0f;

    /** Единственный источник фиксированного скейла GUI — больше нигде не дублируется. */
    public static final float FIXED_SCALE = 2.0f;

    private static final Matrix4f DEFAULT_PROJECTION = new Matrix4f();
    private static Matrix4f projectionOverride;
    private static int projectionWidth = -1;
    private static int projectionHeight = -1;

    public static int getFixedScaledWidth() {
        var window = Minecraft.getInstance().getWindow();
        return (int) Math.ceil((double) window.getScreenWidth() / FIXED_SCALE);
    }

    public static int getFixedScaledHeight() {
        var window = Minecraft.getInstance().getWindow();
        return (int) Math.ceil((double) window.getScreenHeight() / FIXED_SCALE);
    }

    public static void drawSprite(TextureAtlasSprite sprite, float x, float y, float w, float h, int color) {
        if (sprite == null) return;

        float u = sprite.getU0();
        float v = sprite.getV0();
        float uw = sprite.getU1() - u;
        float vh = sprite.getV1() - v;

        Identifier atlasLocation = sprite.atlasLocation();
        drawTextureUV(currentProjection(), x, y, w, h, atlasLocation, color, u, v, uw, vh, 0, false);
    }

    public static float getScaleFactor() {
        var window = Minecraft.getInstance().getWindow();
        int currentScale = window.getGuiScale();
        return (float) currentScale / FIXED_SCALE;
    }

    /** Мышь в координатах фиксированного скейла (raw / 2). */
    public static float mouseFixedX() {
        return (float) (Minecraft.getInstance().mouseHandler.xpos() / FIXED_SCALE);
    }

    public static float mouseFixedY() {
        return (float) (Minecraft.getInstance().mouseHandler.ypos() / FIXED_SCALE);
    }

    public static float convertX(float x) {
        return x * getScaleFactor();
    }

    public static float convertY(float y) {
        return y * getScaleFactor();
    }

    public static float convertSize(float size) {
        return size * getScaleFactor();
    }

    public static Matrix4f createProjection() {
        return new Matrix4f(currentProjection());
    }

    public static Matrix4f currentProjection() {
        if (projectionOverride != null) {
            return projectionOverride;
        }
        return getDefaultProjection();
    }

    public static void withProjection(Matrix4f projection, Runnable runnable) {
        Matrix4f previous = projectionOverride;
        projectionOverride = new Matrix4f(projection);
        try {
            runnable.run();
        } finally {
            projectionOverride = previous;
        }
    }

    private static Matrix4f projectionFor(boolean overrideContext) {
        return overrideContext ? createProjection() : currentProjection();
    }

    private static Matrix4f getDefaultProjection() {
        int width = getFixedScaledWidth();
        int height = getFixedScaledHeight();
        if (width != projectionWidth || height != projectionHeight) {
            DEFAULT_PROJECTION.identity().ortho(0, (float) width, (float) height, 0, -1000, 1000);
            projectionWidth = width;
            projectionHeight = height;
        }
        return DEFAULT_PROJECTION;
    }

    public static boolean hasScreenOpen() {
        var client = Minecraft.getInstance();
        return client.screen != null && !(client.screen instanceof ChatScreen);
    }

    public static void drawRoundedRect(GuiGraphics context, float x, float y, float width, float height, float radius, int color, boolean overrideContext) {
        drawRoundedRect(projectionFor(overrideContext), x, y, width, height, radius, color, overrideContext);
    }

    public static void drawRoundedRect(GuiGraphics context, float x, float y, float width, float height, float radius, boolean overrideContext, int... colors) {
        drawRoundedRect(projectionFor(overrideContext), x, y, width, height, radius, radius, radius, radius, overrideContext, colors);
    }

    public static void drawRoundedRect(GuiGraphics context, float x, float y, float width, float height, float tl, float tr, float br, float bl, boolean overrideContext, int... colors) {
        drawRoundedRect(projectionFor(overrideContext), x, y, width, height, tl, tr, br, bl, overrideContext, colors);
    }

    public static void drawRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius, int color,
                                       boolean overrideContext) {
        drawRoundedRect(matrix, x, y, width, height, radius, radius, radius, radius, overrideContext, color);
    }

    public static void drawRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float tl, float tr, float br,
                                       float bl,
                                       boolean overrideContext, int... colors) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> RoundedRectanglePipeline.draw(matrix, x, y, width, height, tl, tr, br, bl, Z_OVERRIDE, colors));
            return;
        }
        RoundedRectanglePipeline.draw(matrix, x, y, width, height, tl, tr, br, bl, Z_OVERRIDE, colors);
    }

    public static void drawRoundedRect(Matrix4f matrix, float x, float y, float width, float height, float radius,
                                       boolean overrideContext, int... colors) {
        drawRoundedRect(matrix, x, y, width, height, radius, radius, radius, radius, overrideContext, colors);
    }

    public static void drawOutline(GuiGraphics context, float x, float y, float width, float height, float radius,
                                   float thickness, int color, boolean overrideContext) {
        drawOutline(projectionFor(overrideContext), x, y, width, height, radius, radius, radius, radius, thickness, color,
                overrideContext);
    }

    public static void drawOutline(GuiGraphics context, float x, float y, float width, float height, float tl, float tr,
                                   float br, float bl,
                                   float thickness, int color, boolean overrideContext) {
        drawOutline(projectionFor(overrideContext), x, y, width, height, tl, tr, br, bl, thickness, color, overrideContext);
    }

    public static void drawOutline(GuiGraphics context, float x, float y, float width, float height, float radius,
                                   float thickness, boolean overrideContext, int... colors) {
        drawOutline(projectionFor(overrideContext), x, y, width, height, radius, radius, radius, radius, thickness, overrideContext,
                colors);
    }

    public static void drawOutline(GuiGraphics context, float x, float y, float width, float height, float tl, float tr,
                                   float br, float bl,
                                   float thickness, boolean overrideContext, int... colors) {
        drawOutline(projectionFor(overrideContext), x, y, width, height, tl, tr, br, bl, thickness, overrideContext, colors);
    }

    public static void drawOutline(Matrix4f matrix, float x, float y, float width, float height, float radius,
                                   float thickness, int color, boolean overrideContext) {
        drawOutline(matrix, x, y, width, height, radius, radius, radius, radius, thickness, color, overrideContext);
    }

    public static void drawOutline(Matrix4f matrix, float x, float y, float width, float height, float tl, float tr,
                                   float br, float bl,
                                   float thickness, int color, boolean overrideContext) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> RoundedOutlinePipeline.draw(matrix, x, y, width, height, tl, tr, br, bl, thickness, Z_OVERRIDE, color));
            return;
        }
        RoundedOutlinePipeline.draw(matrix, x, y, width, height, tl, tr, br, bl, thickness, Z_OVERRIDE, color);
    }

    public static void drawOutline(Matrix4f matrix, float x, float y, float width, float height, float radius,
                                   float thickness, boolean overrideContext, int... colors) {
        drawOutline(matrix, x, y, width, height, radius, radius, radius, radius, thickness, overrideContext, colors);
    }

    public static void drawOutline(Matrix4f matrix, float x, float y, float width, float height, float tl, float tr,
                                   float br, float bl,
                                   float thickness, boolean overrideContext, int... colors) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> RoundedOutlinePipeline.draw(matrix, x, y, width, height, tl, tr, br, bl, thickness, Z_OVERRIDE, colors));
            return;
        }
        RoundedOutlinePipeline.draw(matrix, x, y, width, height, tl, tr, br, bl, thickness, Z_OVERRIDE, colors);
    }

    public static void drawBlur(GuiGraphics context, float x, float y, float width, float height, float radius,
                                float strength, boolean overrideContext) {
        Matrix4f projection = projectionFor(overrideContext);
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> BlurRenderPipeline.draw(projection, x, y, width, height, radius, strength, Z_OVERRIDE));
            return;
        }
        BlurRenderPipeline.draw(projection, x, y, width, height, radius, strength, Z_OVERRIDE);
    }

    public static void drawArc(GuiGraphics context, float x, float y, float size, float thickness, float degree,
                               float rotation, int color, boolean overrideContext) {
        drawArc(projectionFor(overrideContext), x, y, size, thickness, degree, rotation, color, overrideContext);
    }

    public static void drawArc(GuiGraphics context, float x, float y, float size, float thickness, float degree,
                               float rotation, boolean overrideContext, int... colors) {
        drawArc(projectionFor(overrideContext), x, y, size, thickness, degree, rotation, overrideContext, colors);
    }

    public static void drawArc(Matrix4f matrix, float x, float y, float size, float thickness, float degree, float rotation,
                               int color, boolean overrideContext) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> ArcRenderPipeline.draw(matrix, x, y, size, thickness, degree, rotation, Z_OVERRIDE, color));
            return;
        }
        ArcRenderPipeline.draw(matrix, x, y, size, thickness, degree, rotation, Z_OVERRIDE, color);
    }

    public static void drawArc(Matrix4f matrix, float x, float y, float size, float thickness, float degree, float rotation,
                               boolean overrideContext, int... colors) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> ArcRenderPipeline.draw(matrix, x, y, size, thickness, degree, rotation, Z_OVERRIDE, colors));
            return;
        }
        ArcRenderPipeline.draw(matrix, x, y, size, thickness, degree, rotation, Z_OVERRIDE, colors);
    }

    public static void arcOutline(GuiGraphics context, float x, float y, float size, float arcThickness,
                                  float degree, float rotation, float outlineThickness, int fillColor, int outlineColor,
                                  boolean overrideContext) {
        arcOutline(projectionFor(overrideContext), x, y, size, arcThickness, degree, rotation, outlineThickness, fillColor,
                outlineColor, overrideContext);
    }

    public static void arcOutline(Matrix4f matrix, float x, float y, float size, float arcThickness,
                                  float degree, float rotation, float outlineThickness, int fillColor, int outlineColor,
                                  boolean overrideContext) {
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> ArcRenderPipeline.drawOutline(matrix, x, y, size, arcThickness, degree, rotation,
                    outlineThickness, fillColor, outlineColor, Z_OVERRIDE));
            return;
        }
        ArcRenderPipeline.drawOutline(matrix, x, y, size, arcThickness, degree, rotation, outlineThickness, fillColor, outlineColor,
                Z_OVERRIDE);
    }

    public static void drawHead(GuiGraphics context, float x, float y, float size, Identifier texture, float radius, boolean overrideContext) {
        drawHead(context, x, y, size, texture, radius, 0xFFFFFFFF, overrideContext);
    }

    public static void drawHead(GuiGraphics context, float x, float y, float size, Identifier texture, float radius, int color,
                                boolean overrideContext) {
        float u = 8f / 64f;
        float v = 8f / 64f;
        float uw = 8f / 64f;
        float vh = 8f / 64f;

        drawTextureUV(projectionFor(overrideContext), x, y, size, size, texture, color, u, v, uw, vh, radius, overrideContext);
    }

    public static void drawHead3D(
            GuiGraphics context,
            float x,
            float y,
            float size,
            Identifier texture,
            float radius,
            int color,
            boolean overrideContext
    ) {
        Matrix4f matrix = projectionFor(overrideContext);

        float u = 8f / 64f;
        float v = 8f / 64f;
        float uw = 8f / 64f;
        float vh = 8f / 64f;

        drawTextureUV(matrix, x, y, size, size, texture, color, u, v, uw, vh, radius, overrideContext);

        int overlayColor = (color & 0x00FFFFFF) | 0xFF000000;

        float hatU = 40f / 64f;
        float hatV = 8f / 64f;
        float hatUW = 8f / 64f;
        float hatVH = 8f / 64f;

        drawTextureUV(matrix, x, y, size, size, texture, overlayColor, hatU, hatV, hatUW, hatVH, radius, overrideContext);
    }

    public static void drawTextureUV(Matrix4f matrix, float x, float y, float w, float h, Identifier texture, int color,
                                     float u, float v, float uw, float vh, float radius, boolean overrideContext) {
        var client = Minecraft.getInstance();
        var tex = client.getTextureManager().getTexture(texture);

        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> TexturedQuadPipeline.drawUV(matrix, x, y, w, h, tex.getTextureView(), color, u, v, uw, vh, radius, Z_OVERRIDE));
            return;
        }
        TexturedQuadPipeline.drawUV(matrix, x, y, w, h, tex.getTextureView(), color, u, v, uw, vh, radius, Z_OVERRIDE);
    }

    public static void drawTexture(GuiGraphics context, float x, float y, float size, Identifier texture, int color,
                                   float radius, boolean overrideContext) {
        drawTexture(projectionFor(overrideContext), x, y, size, texture, color, radius, overrideContext);
    }

    public static void drawTexture(Matrix4f matrix, float x, float y, float size, Identifier texture, int color, float radius,
                                   boolean overrideContext) {
        var client = Minecraft.getInstance();
        var tex = client.getTextureManager().getTexture(texture);
        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> TexturedQuadPipeline.draw(matrix, x, y, size, tex.getTextureView(), color, radius, Z_OVERRIDE));
            return;
        }
        TexturedQuadPipeline.draw(matrix, x, y, size, tex.getTextureView(), color, radius, Z_OVERRIDE);
    }

    public static void drawMenuBackground(float width, float height, float speed, int accentColor, float alpha) {
        MenuBackgroundPipeline.draw(currentProjection(), width, height, speed, accentColor, alpha);
    }

    public static void drawLiquidGlass(GuiGraphics context, float x, float y, float width, float height,
                                       float squirt, float power, float radius, int color, boolean overrideContext) {

        Matrix4f projection = projectionFor(overrideContext);
        float glassRadius = radius * squirt / 2.0f;
        float globalAlpha = ((color >> 24) & 0xFF) / 255.0f;
        float fresnelPower = height == 240.0f ? 100.0f : 50.0f;
        int fresnelColor = color | 0xFF000000;
        float baseAlpha = 1.0f;
        boolean fresnelInvert = true;
        float fresnelMix = 0.0f;

        if (overrideContext) {
            OVERRIDE_TASKS.add(() -> LiquidGlassRenderPipeline.draw(
                    projection, x, y, width, height, glassRadius, glassRadius, glassRadius, glassRadius,
                    color, globalAlpha, fresnelPower,
                    fresnelColor, baseAlpha, fresnelInvert, fresnelMix, power, squirt, Z_OVERRIDE));
            return;
        }
        LiquidGlassRenderPipeline.draw(
                projection, x, y, width, height, glassRadius, glassRadius, glassRadius, glassRadius,
                color, globalAlpha, fresnelPower,
                fresnelColor, baseAlpha, fresnelInvert, fresnelMix, power, squirt, Z_OVERRIDE);
    }

    // ── Пайплайны кадра — единая точка входа через GuiRenderer ──

    /** Блюр-рект поверх захваченного кадра (BlurPipeline). */
    public static void drawFrameBlur(float x, float y, float width, float height, float alpha, float radius, int color) {
        BlurPipeline.drawBlur(x, y, width, height, alpha, radius, color);
    }

    /** «Жидкое стекло» на захвате кадра (BlurPipeline). */
    public static void drawGlassFrameBlur(float x, float y, float width, float height, float alpha, float radius,
                                          int tintColor, float distortion, float waveSize, float edgeLight, float shine) {
        BlurPipeline.drawGlassBlur(x, y, width, height, alpha, radius, tintColor,
                distortion, waveSize, edgeLight, shine);
    }

    public static void flushFrameBlurs() {
        BlurPipeline.flush();
    }

    public static void markScreenBlurUsed() {
        ScreenBlur.markUsed();
    }

    public static void screenBlurFrame() {
        ScreenBlur.frame();
    }

    public static void captureScreen(int size) {
        ScreenBlur.capture(size);
    }

    public static void captureScreen() {
        ScreenBlur.capture();
    }

    public static boolean isScreenBlurReady() {
        return ScreenBlur.isReady();
    }

    public static void invalidateScreenBlur() {
        ScreenBlur.invalidate();
    }

    /** Треугольный паттерн-фон клик-гуя (ClickGuiDotsPipeline). */
    public static void drawClickGuiDots(float mouseX, float mouseY, float alpha, int primaryColor, int secondaryColor) {
        ClickGuiDotsPipeline.draw(mouseX, mouseY, alpha, primaryColor, secondaryColor);
    }

    /** Чёрно-белый пост-эффект кадра (GrayscalePipeline), 0..1. */
    public static void drawGrayscale(float state) {
        GrayscalePipeline.draw(state);
    }

    /** Полутоновая сетка точек на весь экран (HalftoneDotsPipeline). */
    public static void drawHalftoneDots(float width, float height, float mouseX, float mouseY, float alpha, int color,
                                        float spacing, float minRadius, float maxRadius, float reach) {
        HalftoneDotsPipeline.draw(width, height, mouseX, mouseY, alpha, color, spacing, minRadius, maxRadius, reach);
    }

    /** Лучи фона меню (MenuRaysPipeline). */
    public static void drawMenuRays(float alpha, int colorA, int colorB, float intensity, float rays, float reach) {
        MenuRaysPipeline.draw(alpha, colorA, colorB, intensity, rays, reach);
    }

    /** Скан-линии фона меню (ScanLinesPipeline). */
    public static void drawScanLines(float width, float height, float alpha, int color,
                                     float step, float lineWidth, float edgeFade, float period, float tower) {
        ScanLinesPipeline.draw(width, height, alpha, color, step, lineWidth, edgeFade, period, tower);
    }

    /** Сырая текстура с UV и скруглением через TexturePipeline. */
    public static void drawRawTexture(Identifier textureId, float x, float y, float width, float height,
                                      float u0, float v0, float u1, float v1,
                                      int[] colors, float[] radii, float smoothness) {
        TexturePipeline.drawTexture(textureId, x, y, width, height, u0, v0, u1, v1, colors, radii, smoothness);
    }

    /** Свечение текстуры через TexturePipeline. */
    public static void drawRawGlowTexture(Identifier textureId, float x, float y, float width, float height,
                                          float u0, float v0, float u1, float v1,
                                          int[] colors, float[] radii, float smoothness) {
        TexturePipeline.drawGlowTexture(textureId, x, y, width, height, u0, v0, u1, v1, colors, radii, smoothness, 0f);
    }

    public static void flushTextures() {
        TexturePipeline.flush();
    }

    public static void addOverrideTask(Runnable task) {
        OVERRIDE_TASKS.add(task);
    }

    public static void renderOverrides(GuiGraphics context) {
        if (OVERRIDE_TASKS.isEmpty())
            return;

        GL11.glDisable(GL11.GL_DEPTH_TEST);
        OVERRIDE_TASKS.forEach(Runnable::run);
        OVERRIDE_TASKS.clear();
        GL11.glEnable(GL11.GL_DEPTH_TEST);
    }

    public static void clearOverrideTasks() {
        OVERRIDE_TASKS.clear();
    }

    public static boolean hasOverrideTasks() {
        return !OVERRIDE_TASKS.isEmpty();
    }

    public static boolean isOverrideActive() {
        var client = Minecraft.getInstance();
        return client.screen == null || client.screen instanceof ChatScreen;
    }
}