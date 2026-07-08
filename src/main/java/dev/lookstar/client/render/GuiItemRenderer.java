package dev.lookstar.client.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

public final class GuiItemRenderer {

    private static final Minecraft mc = Minecraft.getInstance();
    private static final int FORCED_GUI_SCALE = 2;

    private GuiItemRenderer() {
    }

    private static int getCurrentGuiScale() {
        int scale = mc.options.guiScale().get();
        if (scale == 0) {
            scale = mc.getWindow().calculateScale(0, mc.isEnforceUnicode());
        }
        return scale;
    }

    private static float getScaleCompensation() {
        return (float) FORCED_GUI_SCALE / (float) getCurrentGuiScale();
    }

    /**
     * Оставлено для совместимости.
     * Теперь всегда используется полноценный renderItem().
     */
    public static boolean needsContextRender(ItemStack stack) {
        return true;
    }

    /**
     * Старый метод.
     * Оставлен чтобы не ломать существующий код.
     */
    public static void drawItem(ItemStack stack,
                                float x,
                                float y,
                                float scale,
                                float alpha) {
        // renderItem требует GuiGraphics.
        // Используй drawItemWithContext().
    }

    /**
     * Старый API.
     */
    public static void drawItemWithContext(GuiGraphics gui,
                                           ItemStack stack,
                                           float x,
                                           float y,
                                           float scale,
                                           float alpha) {

        if (stack.isEmpty() || alpha <= 0.01f)
            return;

        Matrix3x2fStack pose = gui.pose();

        float compensation = getScaleCompensation();
        float finalScale = scale * compensation;

        float size = 16.0f * scale;

        pose.pushMatrix();

        pose.translate(
                x + size * 0.5f,
                y + size * 0.5f
        );

        pose.scale(finalScale, finalScale);
        pose.translate(-8.0f, -8.0f);

        gui.renderItem(stack, 0, 0);
        gui.renderItemDecorations(mc.font, stack, 0, 0);

        pose.popMatrix();
    }

    public static void drawItemNoDecorations(GuiGraphics gui,
                                             ItemStack stack,
                                             float x,
                                             float y,
                                             float scale,
                                             float alpha) {

        if (stack.isEmpty() || alpha <= 0.01f)
            return;

        Matrix3x2fStack pose = gui.pose();

        float compensation = getScaleCompensation();
        float finalScale = scale * compensation;

        float size = 16.0f * scale;

        pose.pushMatrix();

        pose.translate(
                x + size * 0.5f,
                y + size * 0.5f
        );

        pose.scale(finalScale, finalScale);
        pose.translate(-8.0f, -8.0f);

        // только иконка, без renderItemDecorations
        gui.renderItem(stack, 0, 0);

        pose.popMatrix();
    }

    /**
     * Новый API.
     */
    public static void drawItem(GuiGraphics gui,
                                ItemStack stack,
                                float x,
                                float y,
                                float scale,
                                float alpha) {
        drawItemWithContext(gui, stack, x, y, scale, alpha);
    }
}

//package dev.lookstar.client.render;
//
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.world.item.ItemStack;
//import org.joml.Matrix3x2fStack;
//
//public final class GuiItemRenderer {
//
//    private static final Minecraft mc = Minecraft.getInstance();
//    private static final int FORCED_GUI_SCALE = 2;
//
//    private GuiItemRenderer() {}
//
//    private static int getCurrentGuiScale() {
//        int scale = mc.options.guiScale().get();
//        if (scale == 0) {
//            scale = mc.getWindow().calculateScale(0, mc.isEnforceUnicode());
//        }
//        return scale;
//    }
//
//    private static float getScaleCompensation() {
//        return (float) FORCED_GUI_SCALE / (float) getCurrentGuiScale();
//    }
//
//    public static void drawItem(GuiGraphics gui, ItemStack stack,
//                                float x, float y,
//                                float scale,
//                                float alpha) {
//
//        if (stack.isEmpty() || alpha <= 0.01f)
//            return;
//
//        Matrix3x2fStack pose = gui.pose();
//
//        float compensation = getScaleCompensation();
//        float finalScale = scale * compensation;
//
//        float size = 16.0f * scale;
//
//        pose.pushMatrix();
//
//        pose.translate(x + size * 0.5f, y + size * 0.5f);
//        pose.scale(finalScale, finalScale);
//        pose.translate(-8.0f, -8.0f);
//
//        gui.renderItem(stack, 0, 0);
//
//        if (alpha >= 0.999f) {
//            gui.renderItemDecorations(mc.font, stack, 0, 0);
//        }
//
//        pose.popMatrix();
//    }
//}
//
////package dev.lookstar.client.render;
////
////import net.minecraft.client.Minecraft;
////import net.minecraft.client.gui.GuiGraphics;
////import net.minecraft.client.renderer.item.ItemStackRenderState;
////import net.minecraft.client.renderer.texture.TextureAtlasSprite;
////import net.minecraft.util.RandomSource;
////import net.minecraft.world.item.BlockItem;
////import net.minecraft.world.item.ItemDisplayContext;
////import net.minecraft.world.item.ItemStack;
////import net.minecraft.world.item.Items;
////import org.joml.Matrix3x2fStack;
////
////import java.util.Map;
////import java.util.concurrent.ConcurrentHashMap;
////
////public class GuiItemRenderer {
////    private static final Minecraft mc = Minecraft.getInstance();
////    private static final Map<String, CachedSprite> SPRITE_CACHE = new ConcurrentHashMap<>();
////    private static final RandomSource RANDOM = RandomSource.create();
////    private static final int FORCED_GUI_SCALE = 2;
////
////    private static int getCurrentGuiScale() {
////        int scale = mc.options.guiScale().get();
////        if (scale == 0) {
////            scale = mc.getWindow().calculateScale(0, mc.isEnforceUnicode());
////        }
////        return scale;
////    }
////
////    private static float getScaleCompensation() {
////        return (float) FORCED_GUI_SCALE / (float) getCurrentGuiScale();
////    }
////
////    public static boolean isBlockItem(ItemStack stack) {
////        return stack.getItem() instanceof BlockItem;
////    }
////
////    public static boolean isPotionItem(ItemStack stack) {
////        return stack.getItem() == Items.POTION ||
////                stack.getItem() == Items.SPLASH_POTION ||
////                stack.getItem() == Items.LINGERING_POTION ||
////                stack.getItem() == Items.TIPPED_ARROW;
////    }
////
////    public static boolean hasGlint(ItemStack stack) {
////        return stack.hasFoil();
////    }
////
////    public static boolean needsContextRender(ItemStack stack) {
////        return isBlockItem(stack) || isPotionItem(stack) || hasGlint(stack);
////    }
////
////    public static void drawItem(ItemStack stack, float x, float y, float scale, float alpha) {
////        if (stack.isEmpty() || alpha <= 0.01f || needsContextRender(stack)) return;
////
////        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = getSpriteForStack(stack);
////        if (sprite != null) {
////            int a = (int) (255 * alpha);
////            int color = (a << 24) | 0xFFFFFF;
////            GuiRenderer.drawSprite(sprite, x, y, 16 * scale, 16 * scale, color);
////        }
////    }
////
////    public static void drawItemWithContext(GuiGraphics context, ItemStack stack, float x, float y, float scale, float alpha) {
////        if (stack.isEmpty() || alpha <= 0.01f) return;
////
////        float compensation = getScaleCompensation();
////        float finalScale = scale * compensation;
////
////        float size = 16 * scale;
////        float centerX = x + size / 2f;
////        float centerY = y + size / 2f;
////
////        Matrix3x2fStack matrices = context.pose();
////        matrices.pushMatrix();
////
////        matrices.translate(centerX, centerY);
////        matrices.scale(finalScale, finalScale);
////        matrices.translate(-8, -8);
////
////        context.renderItem(stack, 0, 0);
////
////        matrices.popMatrix();
////    }
////
////    private static TextureAtlasSprite getSpriteForStack(ItemStack stack) {
////        String cacheKey = stack.getItem().toString();
////        CachedSprite cached = SPRITE_CACHE.get(cacheKey);
////        if (cached != null) return cached.sprite;
////
////        try {
////            ItemStackRenderState state = new ItemStackRenderState();
////            mc.getItemModelResolver().updateForTopItem(state, stack, ItemDisplayContext.GUI, mc.level, null, 0);
////            TextureAtlasSprite sprite = state.pickParticleIcon(RANDOM);
////            if (sprite != null) {
////                SPRITE_CACHE.put(cacheKey, new CachedSprite(sprite));
////                return sprite;
////            }
////        } catch (Exception ignored) {
////        }
////        return null;
////    }
////
////    private record CachedSprite(TextureAtlasSprite sprite) {
////    }
////}