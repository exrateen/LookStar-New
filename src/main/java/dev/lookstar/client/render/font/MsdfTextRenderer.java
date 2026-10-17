package dev.lookstar.client.render.font;

import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.pipeline.MsdfTextRenderPipeline;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public class MsdfTextRenderer {

    public static MsdfFont BIKO;
    public static MsdfFont BOLD;
    public static MsdfFont ICONS;
    public static MsdfFont HUDICONS;
    public static MsdfFont HUDICONSNEW;
    public static MsdfFont MUSIC;
    public static MsdfFont MEDIUM;
    public static MsdfFont REGULAR;
    public static MsdfFont ROUNDBOLD;
    public static MsdfFont SEMIBOLD;
    public static MsdfFont MAINMENUICON;

    private static boolean useFallback = false;

    public static void setFallback(boolean enabled) {
        useFallback = enabled;
    }

    public static boolean hasFonts() {
        MsdfFontRegistry.init();
        MsdfTextRenderPipeline.init();

        BIKO = MsdfFontRegistry.BIKO;
        BOLD = MsdfFontRegistry.BOLD;
        ICONS = MsdfFontRegistry.ICONS;
        HUDICONS = MsdfFontRegistry.HUDICONS;
        HUDICONSNEW = MsdfFontRegistry.HUDICONSNEW;
        MUSIC = MsdfFontRegistry.MUSIC;
        MEDIUM = MsdfFontRegistry.MEDIUM;
        REGULAR = MsdfFontRegistry.REGULAR;
        ROUNDBOLD = MsdfFontRegistry.ROUNDBOLD;
        SEMIBOLD = MsdfFontRegistry.SEMIBOLD;
        MAINMENUICON = MsdfFontRegistry.MAINMENUICON;

        return MsdfFontRegistry.getDefault() == null || MsdfFontRegistry.getDefault().isLoaded();
    }

    public static void text(GuiGraphics context, String text, float x, float y, float size, int color) {
        text(context, text, x, y, size, color, false);
    }

    public static void text(GuiGraphics context, String text, float x, float y, float size, int color, boolean overrideContext) {
        if (useFallback || hasFonts()) {
            fallbackText(context, text, x, y, size, color);
            return;
        }
        text(context, MsdfFontRegistry.getDefault(), text, x, y, size, color, overrideContext);
    }

    public static void text(GuiGraphics context, String fontName, String text, float x, float y, float size, int color, boolean overrideContext) {
        MsdfFont font = MsdfFontRegistry.get(fontName);
        if (useFallback || font == null || font.isLoaded()) {
            fallbackText(context, text, x, y, size, color);
            return;
        }
        text(context, font, text, x, y, size, color, overrideContext);
    }

    public static void text(GuiGraphics context, MsdfFont font, String text, float x, float y, float size, int color, boolean overrideContext) {
        text(context, font, text, x, y, size, color, 0.0f, overrideContext);
    }

    public static void text(GuiGraphics context, MsdfFont font, String text, float x, float y, float size, int color, float rotation, boolean overrideContext) {
        if (hasFonts())
            return;

        if (font == null) {
            font = MsdfFontRegistry.getDefault();
        }

        if (overrideContext) {
            MsdfFont finalFont = font;
            GuiRenderer.addOverrideTask(
                    () -> MsdfTextRenderPipeline.drawString(GuiRenderer.currentProjection(), finalFont, text, x, y, size, color, rotation,
                            500.0f));
            return;
        }
        if (font == null || font.isLoaded()) {
            fallbackText(context, text, x, y, size, color);
            return;
        }
        MsdfTextRenderPipeline.drawString(GuiRenderer.currentProjection(), font, text, x, y, size, color, rotation, 0.0f);
    }

    public static void text(Matrix4f matrix, String text, float x, float y, float size, int color) {
        MsdfTextRenderPipeline.drawString(matrix, MsdfFontRegistry.getDefault(), text, x, y, size, color, 0.0f, 0.0f);
    }

    public static void text(Matrix4f matrix, String fontName, String text, float x, float y, float size, int color) {
        MsdfTextRenderPipeline.drawString(matrix, MsdfFontRegistry.get(fontName), text, x, y, size, color, 0.0f, 0.0f);
    }

    public static void text(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size, int color) {
        MsdfTextRenderPipeline.drawString(matrix, font, text, x, y, size, color, 0.0f, 0.0f);
    }

    /**
     * Рендер шрифтов: та же строка, но шейдером с эффектами.
     *
     * @param effect настройки раскрытия/растворения/блика/свечения, см. {@link LyricTextEffect}
     */
    public static void textFx(GuiGraphics context, MsdfFont font, String text, float x, float y, float size,
                              int color, LyricTextEffect effect) {
        textFx(context, font, text, x, y, size, color, effect, false);
    }

    public static void textFx(GuiGraphics context, MsdfFont font, String text, float x, float y, float size,
                              int color, LyricTextEffect effect, boolean overrideContext) {
        if (hasFonts()) {
            return;
        }

        if (font == null) {
            font = MsdfFontRegistry.getDefault();
        }
        if (font == null || font.isLoaded() || effect == null) {
            return;
        }

        if (overrideContext) {
            MsdfFont finalFont = font;
            LyricTextEffect finalEffect = effect;
            GuiRenderer.addOverrideTask(() -> MsdfTextRenderPipeline.drawString(
                    GuiRenderer.currentProjection(), finalFont, text, x, y, size, color, 0.0f, 500.0f, finalEffect));
            return;
        }

        MsdfTextRenderPipeline.drawString(GuiRenderer.currentProjection(), font, text, x, y, size, color, 0.0f, 0.0f,
                effect);
    }

    public static void textFx(GuiGraphics context, String text, float x, float y, float size, int color,
                              LyricTextEffect effect) {
        textFx(context, MsdfFontRegistry.getDefault(), text, x, y, size, color, effect, false);
    }

    public static void textFx(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size, int color,
                              LyricTextEffect effect) {
        MsdfTextRenderPipeline.drawString(matrix, font, text, x, y, size, color, 0.0f, 0.0f, effect);
    }

    public static void textFx(Matrix4f matrix, String text, float x, float y, float size, int color,
                              LyricTextEffect effect) {
        textFx(matrix, MsdfFontRegistry.getDefault(), text, x, y, size, color, effect);
    }

    public static void textColored(Matrix4f matrix, String text, float x, float y, float size, int[] colors) {
        textColored(matrix, MsdfFontRegistry.getDefault(), text, x, y, size, colors);
    }

    public static void textColored(Matrix4f matrix, String fontName, String text, float x, float y, float size, int[] colors) {
        textColored(matrix, MsdfFontRegistry.get(fontName), text, x, y, size, colors);
    }

    public static void textColored(Matrix4f matrix, MsdfFont font, String text, float x, float y, float size, int[] colors) {
        MsdfTextRenderPipeline.drawStringColored(matrix, font, text, x, y, size, colors, 0.0f);
    }

    private static void fallbackText(GuiGraphics context, String text, float x, float y, float size, int color) {
        var client = Minecraft.getInstance();
        context.drawString(client.font, text, (int) x, (int) y, color, false);
    }

    public static float width(String text, float size) {
        return width(MsdfFontRegistry.getDefault(), text, size);
    }

    public static float width(String fontName, String text, float size) {
        return width(MsdfFontRegistry.get(fontName), text, size);
    }

    public static float width(MsdfFont font, String text, float size) {
        if (font == null)
            return 0;
        return font.getStringWidth(text, size);
    }

    public static float height(float size) {
        return height(MsdfFontRegistry.getDefault(), size);
    }

    public static float height(String fontName, float size) {
        return height(MsdfFontRegistry.get(fontName), size);
    }

    public static float height(MsdfFont font, float size) {
        if (font == null)
            return size;
        return font.getLineHeight() * size;
    }

    public static void textCentered(GuiGraphics context, String text, float x, float y, float size, int color) {
        text(context, text, x - width(text, size) / 2, y, size, color, false);
    }

    public static void textCentered(GuiGraphics context, String fontName, String text, float x, float y, float size, int color) {
        text(context, fontName, text, x - width(fontName, text, size) / 2, y, size, color, false);
    }

    public static void textRight(GuiGraphics context, String text, float x, float y, float size, int color) {
        text(context, text, x - width(text, size), y, size, color, false);
    }

    public static void textRight(GuiGraphics context, String fontName, String text, float x, float y, float size, int color) {
        text(context, fontName, text, x - width(fontName, text, size), y, size, color, false);
    }

    public static void textRight(GuiGraphics context, String fontName, String text, float x, float y, float size,
                                 int color, boolean overrideContext) {
        text(context, fontName, text, x - width(fontName, text, size), y, size, color, overrideContext);
    }

    public static void textWithShadow(GuiGraphics context, String text, float x, float y, float size, int color) {
        text(context, text, x + 1, y + 1, size, 0x44000000, false);
        text(context, text, x, y, size, color, false);
    }

    public static void textWithShadow(GuiGraphics context, String fontName, String text, float x, float y, float size, int color) {
        text(context, fontName, text, x + 1, y + 1, size, 0x44000000, false);
        text(context, fontName, text, x, y, size, color, false);
    }

    public static void glowText(GuiGraphics context, String text, float x, float y, float size, int textColor, int glowColor, float glowIntensity, boolean overrideContext) {
        glowText(context, MsdfFontRegistry.getDefault(), text, x, y, size, textColor, glowColor, glowIntensity,
                overrideContext);
    }

    public static void glowText(GuiGraphics context, MsdfFont font, String text, float x, float y, float size, int textColor, int glowColor, float glowIntensity, boolean overrideContext) {
        if (hasFonts())
            return;

        if (font == null) {
            font = MsdfFontRegistry.getDefault();
        }

        if (overrideContext) {
            MsdfFont finalFont = font;
            GuiRenderer.addOverrideTask(
                    () -> MsdfTextRenderPipeline.drawStringGlow(GuiRenderer.currentProjection(), finalFont, text, x, y, size,
                            textColor, glowColor, glowIntensity, 500.0f));
            return;
        }
        if (font == null || font.isLoaded())
            return;
        MsdfTextRenderPipeline.drawStringGlow(GuiRenderer.currentProjection(), font, text, x, y, size, textColor, glowColor, glowIntensity,
                0.0f);
    }

    public static void glowText(GuiGraphics context, String fontName, String text, float x, float y, float size, int textColor, int glowColor, float glowIntensity, boolean overrideContext) {
        MsdfFont font = MsdfFontRegistry.get(fontName);
        glowText(context, font, text, x, y, size, textColor, glowColor, glowIntensity, overrideContext);
    }

    public static void textRainbow(GuiGraphics context, String text, float x, float y, float size, float speed) {
        textRainbow(context, MsdfFontRegistry.getDefault(), text, x, y, size, speed, false);
    }

    public static void textRainbow(GuiGraphics context, MsdfFont font, String text, float x, float y, float size, float speed) {
        textRainbow(context, font, text, x, y, size, speed, false);
    }

    public static void textRainbow(GuiGraphics context, MsdfFont font, String text, float x, float y, float size, float speed, boolean overrideContext) {
        if (overrideContext) {
            GuiRenderer.addOverrideTask(() -> textRainbow(context, font, text, x, y, size, speed, false));
            return;
        }
        if (font == null || text.isEmpty())
            return;
        float z = GuiRenderer.isOverrideActive() ? 500.0f : 0.0f;
        double base = cycleOffset(speed);
        int[] colors = new int[text.length()];
        for (int i = 0; i < text.length(); i++) {
            float hue = (float) (((base + i * 0.07) % 1.0 + 1.0) % 1.0);
            colors[i] = hsbToRgb(hue, 1.0f, 1.0f);
        }
        MsdfTextRenderPipeline.drawStringColored(GuiRenderer.currentProjection(), font, text, x, y, size, colors, z);
    }

    public static void textGradient(GuiGraphics context, String text, float x, float y, float size, int startColor, int endColor) {
        textGradient(context, MsdfFontRegistry.getDefault(), text, x, y, size, startColor, endColor, false);
    }

    public static void textGradientLooping(GuiGraphics context, String text, float x, float y, float size, int startColor,
                                          int endColor, float speed) {
        textGradientLooping(context, MsdfFontRegistry.getDefault(), text, x, y, size, startColor, endColor, speed, false);
    }

    public static void textGradientLooping(GuiGraphics context, MsdfFont font, String text, float x, float y, float size,
                                          int startColor, int endColor, float speed) {
        textGradientLooping(context, font, text, x, y, size, startColor, endColor, speed, false);
    }

    public static void textGradientLooping(GuiGraphics context, MsdfFont font, String text, float x, float y, float size,
                                          int startColor, int endColor, float speed, boolean overrideContext) {
        if (overrideContext) {
            GuiRenderer.addOverrideTask(() -> textGradientLooping(context, font, text, x, y, size, startColor, endColor,
                    speed, false));
            return;
        }
        if (font == null || text.isEmpty())
            return;
        float z = GuiRenderer.isOverrideActive() ? 500.0f : 0.0f;
        int start = ColorUtil.setAlpha(startColor, 255);
        int end = ColorUtil.setAlpha(endColor, 255);
        double base = cycleOffset(speed);
        int n = text.length();
        int[] colors = new int[n];
        for (int i = 0; i < n; i++) {
            double p = ((base + (n > 1 ? (double) i / (n - 1) : 0.0) * 0.5) % 1.0 + 1.0) % 1.0;
            float tri = (float) (1.0 - Math.abs(2.0 * p - 1.0));
            colors[i] = ColorUtil.lerpColor(start, end, tri);
        }
        MsdfTextRenderPipeline.drawStringColored(GuiRenderer.currentProjection(), font, text, x, y, size, colors, z);
    }

    public static void textGradient(GuiGraphics context, MsdfFont font, String text, float x, float y, float size, int startColor, int endColor) {
        textGradient(context, font, text, x, y, size, startColor, endColor, false);
    }

    public static void textGradient(GuiGraphics context, MsdfFont font, String text, float x, float y, float size, int startColor, int endColor, boolean overrideContext) {
        if (overrideContext) {
            GuiRenderer.addOverrideTask(() -> textGradient(context, font, text, x, y, size, startColor, endColor, false));
            return;
        }
        if (font == null || text.isEmpty())
            return;
        int[] colors = new int[text.length()];
        float z = GuiRenderer.isOverrideActive() ? 500.0f : 0.0f;
        for (int i = 0; i < text.length(); i++) {
            float t = text.length() > 1 ? (float) i / (text.length() - 1) : 0;
            colors[i] = ColorUtil.lerpColor(startColor, endColor, t);
        }
        MsdfTextRenderPipeline.drawStringColored(GuiRenderer.currentProjection(), font, text, x, y, size, colors, z);
    }

    public static void textColored(GuiGraphics context, String text, float x, float y, float size, int... colors) {
        textColored(context, MsdfFontRegistry.getDefault(), text, x, y, size, false, colors);
    }

    public static void textColored(GuiGraphics context, MsdfFont font, String text, float x, float y, float size,
                                   boolean overrideContext, int... colors) {
        if (overrideContext) {
            GuiRenderer.addOverrideTask(() -> textColored(context, font, text, x, y, size, false, colors));
            return;
        }
        if (font == null || text.isEmpty() || colors.length == 0)
            return;
        float z = GuiRenderer.isOverrideActive() ? 500.0f : 0.0f;
        MsdfTextRenderPipeline.drawStringColored(GuiRenderer.currentProjection(), font, text, x, y, size, colors, z);
    }

    private static double cycleOffset(float speed) {
        double seconds = (System.currentTimeMillis() % 3_600_000L) / 1000.0;
        return (seconds * speed / 1000.0) % 1.0;
    }

    private static int hsbToRgb(float hue, float saturation, float brightness) {
        int r = 0, g = 0, b = 0;
        if (saturation == 0) {
            r = g = b = (int) (brightness * 255.0f + 0.5f);
        } else {
            float h = (hue - (float) Math.floor(hue)) * 6.0f;
            float f = h - (float) Math.floor(h);
            float p = brightness * (1.0f - saturation);
            float q = brightness * (1.0f - saturation * f);
            float t = brightness * (1.0f - (saturation * (1.0f - f)));
            switch ((int) h) {
                case 0 -> {
                    r = (int) (brightness * 255.0f + 0.5f);
                    g = (int) (t * 255.0f + 0.5f);
                    b = (int) (p * 255.0f + 0.5f);
                }
                case 1 -> {
                    r = (int) (q * 255.0f + 0.5f);
                    g = (int) (brightness * 255.0f + 0.5f);
                    b = (int) (p * 255.0f + 0.5f);
                }
                case 2 -> {
                    r = (int) (p * 255.0f + 0.5f);
                    g = (int) (brightness * 255.0f + 0.5f);
                    b = (int) (t * 255.0f + 0.5f);
                }
                case 3 -> {
                    r = (int) (p * 255.0f + 0.5f);
                    g = (int) (q * 255.0f + 0.5f);
                    b = (int) (brightness * 255.0f + 0.5f);
                }
                case 4 -> {
                    r = (int) (t * 255.0f + 0.5f);
                    g = (int) (p * 255.0f + 0.5f);
                    b = (int) (brightness * 255.0f + 0.5f);
                }
                case 5 -> {
                    r = (int) (brightness * 255.0f + 0.5f);
                    g = (int) (p * 255.0f + 0.5f);
                    b = (int) (q * 255.0f + 0.5f);
                }
            }
        }
        return ColorUtil.getColor(r, g, b, 255);
    }
}
