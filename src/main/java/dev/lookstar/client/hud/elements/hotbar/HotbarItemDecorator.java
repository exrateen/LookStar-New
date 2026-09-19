package dev.lookstar.client.hud.elements.hotbar;

import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

public class HotbarItemDecorator {
    private static final float ITEM_SIZE = 14.0f;

    private final Minecraft mc = Minecraft.getInstance();

    public void drawDecorations(GuiGraphics ctx, ItemStack stack, float x, float y, float alpha) {
        if (stack.isEmpty() || alpha <= 0.01f) return;
        drawCooldownOverlay(ctx, stack, x, y, alpha);
        drawDurabilityBar(ctx, stack, x, y, alpha);
    }

    public void drawDurabilityBar(GuiGraphics ctx, ItemStack stack, float x, float y, float alpha) {
        if (!stack.isBarVisible()) return;

        float barWidth = Math.max(7.0f, ITEM_SIZE * 0.78f);
        float barHeight = Math.max(1.2f, ITEM_SIZE * 0.08f);
        float barX = x + (ITEM_SIZE - barWidth) * 0.5f;
        float barY = y + ITEM_SIZE - barHeight - Math.max(0.8f, ITEM_SIZE * 0.08f);
        float fill = Math.max(0.0f, Math.min(1.0f, stack.getBarWidth() / 13.0f));
        int barColor = stack.getBarColor();

        GuiRenderer.drawRoundedRect(ctx, barX, barY, barWidth, barHeight, barHeight * 0.5f, rgba(0, 0, 0, Math.round(150.0f * alpha)), false);
        GuiRenderer.drawRoundedRect(ctx, barX, barY, Math.max(1.0f, barWidth * fill), barHeight, barHeight * 0.5f, rgba((barColor >>> 16) & 0xFF, (barColor >>> 8) & 0xFF, barColor & 0xFF, Math.round(240.0f * alpha)), false);
    }

    public void drawCooldownOverlay(GuiGraphics ctx, ItemStack stack, float x, float y, float alpha) {
        if (mc.player == null) return;
        float cooldown = mc.player.getCooldowns().getCooldownPercent(stack, 0.0f);
        if (cooldown <= 0.0f) return;

        float overlayHeight = ITEM_SIZE * Math.max(0.0f, Math.min(1.0f, cooldown));
        GuiRenderer.drawRoundedRect(ctx, x, y + ITEM_SIZE - overlayHeight, ITEM_SIZE, overlayHeight, 1.0f, rgba(0, 0, 0, Math.round(145.0f * alpha)), false);
    }

    public void drawSlotNumber(GuiGraphics ctx, int index, float sx, float y, float slot) {
        String number = String.valueOf(index + 1);
        float textSize = 7.0f;
        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.SEMIBOLD, number, textSize);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.SEMIBOLD, number, sx + (slot - textWidth) * 0.5f, y + (slot - textSize) * 0.4f, textSize, 0xFF969696, false);
    }

    public void drawStackCount(GuiGraphics ctx, ItemStack stack, float sx, float y, float slot, float alpha) {
        if (stack.isEmpty() || stack.getCount() <= 1) return;

        String count = stack.getCount() > 99 ? "99+" : String.valueOf(stack.getCount());
        float textSize = 5.5f;
        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.SEMIBOLD, count, textSize);
        float textX = sx + slot - textWidth - 0.5f;
        float textY = y + slot - textSize - 0.5f;

        MsdfTextRenderer.text(ctx, MsdfTextRenderer.SEMIBOLD, count, textX + 0.7f, textY + 0.7f, textSize, multAlpha(0xAA000000, alpha), false);
        MsdfTextRenderer.text(ctx, MsdfTextRenderer.SEMIBOLD, count, textX, textY, textSize, multAlpha(0xFFFFFFFF, alpha), false);
    }

    private static int multAlpha(int color, float alpha) {
        int a = Math.round(((color >>> 24) & 0xFF) * clamp(alpha));
        return (color & 0x00FFFFFF) | (a << 24);
    }

    private static int rgba(int r, int g, int b, int a) {
        return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(255, value));
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
