package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HotbarRenderEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.hotbar.HotbarAnimator;
import dev.lookstar.client.hud.elements.hotbar.HotbarItemDecorator;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.gui.GuiItemRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

@ModuleMetadata(name = "CustomHotbar", description = "Кастомная панель предметов", category = ModuleCategory.HUD)
public class HotbarElement extends HudElement {

    private final HotbarAnimator animator = new HotbarAnimator();
    private final HotbarItemDecorator decorator = new HotbarItemDecorator();

    public HotbarElement() {
        super(0, 0, 182, 22);
    }

    @SubscribeEvent
    public void onHotbarRender(HotbarRenderEvent event) {
        if (isState()) {
            event.setCancelled(true);
        }
    }

    @SubscribeEvent
    public void onHudRender(HudRenderEvent event) {
        if (mc.options.hideGui) return;
        if (mc.player == null) return;

        var player = mc.player;
        var inventory = player.getInventory();

        GuiGraphics ctx = event.getContext();
        updateDrag(ctx);

        int sw = mc.getWindow().getGuiScaledWidth();
        int sh = mc.getWindow().getGuiScaledHeight();

        float slot = 17.5f;
        float gap = 2.5f;
        float width = slot * 9.0f + gap * 8.0f;
        float x = sw / 2.0f - width / 2.0f;
        float y = sh - 21;
        float offhandX = x - gap - slot;
        ItemStack offhandStack = player.getOffhandItem();
        animator.updateLastOffhandStack(offhandStack);
        float offhandAlpha = animator.offhandProgress(!offhandStack.isEmpty());
        float offhandArea = (slot + gap) * offhandAlpha;
        float fullX = x - offhandArea;
        float fullWidth = width + offhandArea;
        float paddingX = 4.0f;
        float paddingY = 3.0f;
        int background = 0xBB111116;
        int tint = 0x22000000;

        GuiRenderer.drawRoundedRect(ctx, fullX - paddingX, y - paddingY, fullWidth + paddingX * 2.0f, slot + paddingY * 2.0f, 6.0f, background, false);
        GuiRenderer.drawRoundedRect(ctx, fullX - paddingX, y - paddingY, fullWidth + paddingX * 2.0f, slot + paddingY * 2.0f, 6.0f, tint, false);

        if (offhandAlpha > 0.01f) {
            GuiRenderer.drawRoundedRect(ctx, x - gap * 0.5f - 0.5f, y + 3.0f, 1.0f, slot - 6.0f, 0.0f, multAlpha(offhandAlpha), false);
        }
        for (int i = 1; i < 9; i++) {
            float sx = x + i * (slot + gap);
            GuiRenderer.drawRoundedRect(ctx, sx - gap * 0.5f - 0.5f, y + 3.0f, 1.0f, slot - 6.0f, 0.0f, 0x22FFFFFF, false);
        }

        float selX = animator.selectedX(inventory, x, y, slot, gap);
        GuiRenderer.drawRoundedRect(ctx, selX, y, slot, slot, 5.0f, 0xFFFFFFFF, false);

        for (int i = 0; i < 9; i++) {
            float sx = x + i * (slot + gap);
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) {
                GuiItemRenderer.drawItemNoDecorations(ctx, stack, sx + 1.5f, y + 1.5f, 14.0f / 16.0f, 1.0f);
            }
        }
        if (offhandAlpha > 0.01f && !animator.getLastOffhandStack().isEmpty()) {
            GuiItemRenderer.drawItemNoDecorations(ctx, animator.getLastOffhandStack(), offhandX + 1.5f, y + 1.5f, 14.0f / 16.0f, offhandAlpha);
        }

        for (int i = 0; i < 9; i++) {
            float sx = x + i * (slot + gap);
            ItemStack stack = inventory.getItem(i);

            if (stack.isEmpty()) {
                decorator.drawSlotNumber(ctx, i, sx, y, slot);
            } else {
                decorator.drawDecorations(ctx, stack, sx + 1.5f, y + 1.5f, 1.0f);
                decorator.drawStackCount(ctx, stack, sx, y, slot, 1.0f);
            }
        }
        if (!animator.getLastOffhandStack().isEmpty()) {
            decorator.drawDecorations(ctx, animator.getLastOffhandStack(), offhandX + 1.5f, y + 1.5f, offhandAlpha);
            decorator.drawStackCount(ctx, animator.getLastOffhandStack(), offhandX, y, slot, offhandAlpha);
        }
        animator.clearOffhandStackIfHidden(offhandStack, offhandAlpha);
    }

    private static int multAlpha(float alpha) {
        int a = Math.round(((0x22FFFFFF >>> 24) & 0xFF) * clamp(alpha));
        return (0x22FFFFFF & 0x00FFFFFF) | (a << 24);
    }

    private static float clamp(float value) {
        return Math.max(0.0f, Math.min(1.0f, value));
    }
}
