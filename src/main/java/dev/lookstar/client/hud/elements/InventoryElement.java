package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.gui.GuiItemRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

@ModuleMetadata(name = "Inventory", description = "Показывает содержимое инвентаря ", category = ModuleCategory.HUD)
public class InventoryElement extends HudElement {

    private static final int SLOT_SIZE = 16;
    private static final int SLOTS_PER_ROW = 9;
    private static final int INVENTORY_ROWS = 3;

    private static final float ITEM_SCALE = 0.75f;

    public InventoryElement() {
        super(5, 30, 172, 64);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        startFadeIn();
    }

    @Override
    public void onDisable() {
        startFadeOut();
    }

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (handleFade()) return;
        if (mc.options.hideGui) return;

        if (mc.player == null) {
            if (!fadingOut) fade.reverse();
            return;
        }
        if (!fadingOut) fade.start();

        float alpha = getFadeAlpha();

        if (alpha <= 0.01f)
            return;


        GuiGraphics ctx = event.getContext();

        updateDrag(ctx);


        float x = drag.getX();
        float y = drag.getY();


        float padding = 5;
        float gap = 2;


        float width = drag.getWidth();
        float height = drag.getHeight();


        int a = (int) (255 * alpha);


        int bg = ColorUtil.reAlphaInt(HudColors.BG, (int) (240 * alpha));
        int border = ColorUtil.reAlphaInt(HudColors.BORDER, a);
        int slotColor = ColorUtil.reAlphaInt(0x000000, (int) (100 * alpha));


        GuiRenderer.drawRoundedRect(ctx, x, y, width, height, 7, bg, false);
        GuiRenderer.drawOutline(ctx, x, y, width, height, 7, 0.5f, border, false);

        float startX = x + padding;
        float startY = y + 6;


        for (int row = 0; row < INVENTORY_ROWS; row++) {

            for (int col = 0; col < SLOTS_PER_ROW; col++) {


                int slot = 9 + row * SLOTS_PER_ROW + col;

                float slotX = startX + col * (SLOT_SIZE + gap);

                float slotY = startY + row * (SLOT_SIZE + gap);


                GuiRenderer.drawRoundedRect(ctx, slotX, slotY, SLOT_SIZE, SLOT_SIZE, 3, slotColor, false);


                ItemStack stack = mc.player.getInventory().getItem(slot);


                if (!stack.isEmpty()) {

                    float itemSize = 16 * ITEM_SCALE;


                    GuiItemRenderer.drawItem(ctx, stack, slotX + (SLOT_SIZE - itemSize) / 2, slotY + (SLOT_SIZE - itemSize) / 2, ITEM_SCALE, alpha);
                }
            }
        }
    }
}
