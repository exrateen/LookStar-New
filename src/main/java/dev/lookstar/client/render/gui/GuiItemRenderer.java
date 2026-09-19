package dev.lookstar.client.render.gui;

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
        return mc.getWindow().getGuiScale();
    }

    private static float getScaleCompensation() {
        return (float) FORCED_GUI_SCALE / (float) getCurrentGuiScale();
    }

    public static boolean needsContextRender(ItemStack stack) {
        return true;
    }

    public static void drawItem(ItemStack stack,
                                float x,
                                float y,
                                float scale,
                                float alpha) {
    }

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
                (x + size * 0.5f) * compensation,
                (y + size * 0.5f) * compensation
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
                (x + size * 0.5f) * compensation,
                (y + size * 0.5f) * compensation
        );

        pose.scale(finalScale, finalScale);
        pose.translate(-8.0f, -8.0f);

        gui.renderItem(stack, 0, 0);

        pose.popMatrix();
    }

    public static void drawItem(GuiGraphics gui,
                                ItemStack stack,
                                float x,
                                float y,
                                float scale,
                                float alpha) {
        drawItemWithContext(gui, stack, x, y, scale, alpha);
    }
}
