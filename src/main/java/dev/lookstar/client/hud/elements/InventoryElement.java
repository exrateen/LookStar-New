package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.render.GuiItemRenderer;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

@ModuleMetadata(
        name = "Inventory",
        description = "Показывает содержимое инвентаря отдельным HUD-виджетом",
        category = ModuleCategory.HUD
)
public class InventoryElement extends HudElement {

    private static final int SLOT_SIZE = 16;
    private static final int SLOTS_PER_ROW = 9;
    private static final int INVENTORY_ROWS = 3;

    private static final float ITEM_SCALE = 0.75f;

    private static final int COLOR_BG =
            new Color(19, 17, 31, 255).getRGB();

    private static final int COLOR_BORDER =
            new Color(30, 30, 30, 255).getRGB();

    private static final int COLOR_LINE =
            new Color(42, 37, 70, 255).getRGB();

    private static final int COLOR_ICON =
            new Color(132, 123, 217, 255).getRGB();

    private static final int COLOR_TEXT =
            new Color(255, 255, 255, 255).getRGB();


    private final Animation moduleFade =
            new Animation(350, Easing.CUBIC_IN_OUT);


    public InventoryElement() {
        super(5, 30, 172, 64);
    }


    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {

        if (mc.player == null) {
            moduleFade.reverse();
            return;
        }

        moduleFade.start();


        float alpha = (float) moduleFade.getOutput();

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


        int bg = modifyAlpha(COLOR_BG, (int) (240 * alpha));
        int border = modifyAlpha(COLOR_BORDER, a);
        int line = modifyAlpha(COLOR_LINE, a);
        int icon = modifyAlpha(COLOR_ICON, a);
        int text = modifyAlpha(COLOR_TEXT, a);

        int slotColor = modifyAlpha(0x000000, (int) (100 * alpha));


        GuiRenderer.drawRoundedRect(
                ctx,
                x,
                y,
                width,
                height,
                7,
                bg,
                false
        );


        GuiRenderer.drawOutline(
                ctx,
                x,
                y,
                width,
                height,
                7,
                0.5f,
                border,
                false
        );


        float startX = x + padding;
        float startY = y + 6;


        List<CountLabel> counts = new ArrayList<>();


        for (int row = 0; row < INVENTORY_ROWS; row++) {

            for (int col = 0; col < SLOTS_PER_ROW; col++) {


                int slot =
                        9 + row * SLOTS_PER_ROW + col;


                float slotX =
                        startX + col * (SLOT_SIZE + gap);

                float slotY =
                        startY + row * (SLOT_SIZE + gap);


                GuiRenderer.drawRoundedRect(
                        ctx,
                        slotX,
                        slotY,
                        SLOT_SIZE,
                        SLOT_SIZE,
                        3,
                        slotColor,
                        false
                );


                ItemStack stack =
                        mc.player.getInventory().getItem(slot);


                if (!stack.isEmpty()) {


                    float itemSize = 16 * ITEM_SCALE;


                    GuiItemRenderer.drawItem(
                            ctx,
                            stack,
                            slotX + (SLOT_SIZE - itemSize) / 2,
                            slotY + (SLOT_SIZE - itemSize) / 2,
                            ITEM_SCALE,
                            alpha
                    );


                    if (stack.getCount() > 1) {
                        counts.add(
                                new CountLabel(
                                        slotX,
                                        slotY,
                                        stack.getCount()
                                )
                        );
                    }
                }
            }
        }

    }


    private int modifyAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }


    private record CountLabel(
            float slotX,
            float slotY,
            int count
    ) {}
}

//package dev.lookstar.client.hud.elements;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.gui.clickgui.ClickGuiStyle;
//import dev.lookstar.client.hud.core.HudElement;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.render.GuiItemRenderer;
//import dev.lookstar.client.render.GuiRenderer;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.world.item.ItemStack;
//
//import java.util.ArrayList;
//import java.util.List;
//
//@ModuleMetadata(name = "Inventory", description = "Показывает содержимое инвентаря отдельным HUD-виджетом", category = ModuleCategory.HUD)
//public class InventoryElement extends HudElement {
//
//    private static final int SLOT_SIZE = 16;
//    private static final int SLOTS_PER_ROW = 9;
//    private static final int INVENTORY_ROWS = 3;
//    private static final float ITEM_SCALE = 0.75f;
//
//    private final Animation moduleFade = new Animation(300, Easing.CUBIC_IN_OUT);
//
//    public InventoryElement() {
//        super(5, 30, 172, 64);
//    }
//
//    @SubscribeEvent
//    public void onRender2D(HudRenderEvent event) {
//        if (mc.player == null) {
//            moduleFade.reverse();
//            return;
//        } else {
//            moduleFade.start();
//        }
//
//        float alpha = (float) moduleFade.getOutput();
//        if (alpha <= 0.001f) return;
//
//        GuiGraphics context = event.getContext();
//        updateDrag(context);
//
//        float x = drag.getX();
//        float y = drag.getY();
//        float padding = 5;
//        float slotGap = 2;
//
//        float totalW = drag.getWidth();
//        float totalH = drag.getHeight();
//
//        int a = (int) (255 * alpha);
//
//        int[] activeGrad = {
//                modifyAlpha(ClickGuiStyle.HUD_GRAD_TOP, a),
//                modifyAlpha(ClickGuiStyle.HUD_GRAD_BOT, a),
//                modifyAlpha(ClickGuiStyle.HUD_GRAD_TOP, a),
//                modifyAlpha(ClickGuiStyle.HUD_GRAD_BOT, a)
//        };
//
//        int outlineColor = modifyAlpha(ClickGuiStyle.COLOR_OUTLINE, a);
//        int textColor = modifyAlpha(ClickGuiStyle.TEXT_COLOR, a);
//        int slotColor = modifyAlpha(0x000000, (int) (100 * alpha));
//
//
//        GuiRenderer.drawRoundedRect(context, x, y, totalW, totalH, 4f, false, activeGrad);
//        GuiRenderer.drawOutline(context, x, y, totalW, totalH, 4f, 0.5f, outlineColor, false);
//
//        float slotsStartX = x + padding;
//        float slotsStartY = y + padding;
//
//        List<CountLabel> countLabels = new ArrayList<>();
//
//        for (int row = 0; row < INVENTORY_ROWS; row++) {
//            for (int col = 0; col < SLOTS_PER_ROW; col++) {
//                int slotIndex = 9 + row * SLOTS_PER_ROW + col;
//                float slotX = slotsStartX + col * (SLOT_SIZE + slotGap);
//                float slotY = slotsStartY + row * (SLOT_SIZE + slotGap);
//
//                ItemStack stack = mc.player.getInventory().getItem(slotIndex);
//
//
//                GuiRenderer.drawRoundedRect(context, slotX, slotY, SLOT_SIZE, SLOT_SIZE, 2f, slotColor, false);
//
//                if (!stack.isEmpty()) {
//                    float itemSize = 16 * ITEM_SCALE;
//                    float itemX = slotX + (SLOT_SIZE - itemSize) / 2;
//                    float itemY = slotY + (SLOT_SIZE - itemSize) / 2;
//
//                    if (GuiItemRenderer.needsContextRender(stack)) {
//                        GuiItemRenderer.drawItemWithContext(context, stack, itemX, itemY, ITEM_SCALE, alpha);
//                    } else {
//                        GuiItemRenderer.drawItem(stack, itemX, itemY, ITEM_SCALE, alpha);
//                    }
//
//                    if (stack.getCount() > 1) {
//                        countLabels.add(new CountLabel(slotX, slotY, stack.getCount()));
//                    }
//                }
//            }
//        }
//
//
//        for (CountLabel label : countLabels) {
//            String countText = String.valueOf(label.count);
//            float fontSize = 6f;
//
//        }
//    }
//
//    private int modifyAlpha(int color, int alpha) {
//        return (color & 0x00FFFFFF) | (alpha << 24);
//    }
//
//    private record CountLabel(float slotX, float slotY, int count) {
//    }
//}
