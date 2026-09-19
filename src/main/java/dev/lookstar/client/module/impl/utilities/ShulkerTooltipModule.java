package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.ContainerScreenRenderEvent;
import dev.lookstar.client.event.payload.render.RenderTooltipEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.render.gui.GuiItemRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.lwjgl.glfw.GLFW;

import java.awt.*;
import java.util.List;

@ModuleMetadata(name = "ShulkerTooltip", description = "Показывает содержимое шалкера", category = ModuleCategory.UTILITIES)
public class ShulkerTooltipModule extends ClientModule {

    public final ModeSetting viewMode = new ModeSetting("Вид", "Classic", "Classic", "LookStar");
    public final ModeSetting showMode = new ModeSetting("Режим показа", "Всегда", "Всегда", "По клавише");
    public final KeyBindSetting showKey = new KeyBindSetting("Клавиша показа", 342);
    public final BooleanSetting enableChests = new BooleanSetting("Сундуки", false);

    private static final int SLOT_SIZE = 16;
    private static final int GAP = 2;
    private static final int PADDING = 5;
    private static final float ITEM_SCALE = 0.75f;

    private static final int BG = new Color(19, 17, 31, 255).getRGB();
    private static final int BORDER = new Color(30, 30, 30, 255).getRGB();

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/gui/shulker_parts.png");

    public ShulkerTooltipModule() {
        addSettings(viewMode, showMode, showKey, enableChests);
    }

    @SubscribeEvent
    public void onScreenRender(ContainerScreenRenderEvent event) {
        if (!isState() || mc.player == null) return;
        if (event.stage() == ContainerScreenRenderEvent.Stage.PRE) return;

        Slot slot = event.hoveredSlot();
        if (slot == null || !slot.hasItem()) return;
        if (!isStorageItem(slot.getItem())) return;
        if (!shouldShowPreview()) return;

        ItemContainerContents contents = slot.getItem().get(DataComponents.CONTAINER);
        if (contents == null) return;
        List<ItemStack> items = contents.stream().toList();
        if (items.isEmpty()) return;

        int color = getShulkerColor(slot.getItem());

        if (viewMode.is("Classic")) {
            renderClassic(event.guiGraphics(), event.mouseX(), event.mouseY(), items, slot.getItem().getHoverName().getString(), color, event.leftPos(), event.topPos(), event.imageWidth(), event.imageHeight());
        } else {
            renderLookStar(event.guiGraphics(), event.mouseX(), event.mouseY(), items, slot.getItem().getHoverName().getString(), event.leftPos(), event.topPos(), event.imageWidth(), event.imageHeight());
        }
    }

    @SubscribeEvent
    public void onTooltip(RenderTooltipEvent event) {
        if (!isState() || mc.player == null) return;
        Slot slot = event.hoveredSlot();
        if (slot == null || !slot.hasItem()) return;
        if (!isStorageItem(slot.getItem())) return;
        if (!shouldShowPreview()) return;

        ItemContainerContents contents = slot.getItem().get(DataComponents.CONTAINER);
        if (contents == null) return;
        for (ItemStack stack : contents.stream().toList()) {
            if (!stack.isEmpty()) {
                event.cancel();
                return;
            }
        }
    }

    private boolean shouldShowPreview() {
        if (showMode.is("Всегда")) return true;
        int code = showKey.getKeyCode();
        if (code == -1) return true;
        return GLFW.glfwGetKey(mc.getWindow().handle(), code) == GLFW.GLFW_PRESS;
    }

    private boolean isStorageItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isShulkerBox(stack)) return true;
        if (enableChests.isEnabled() && stack.has(DataComponents.CONTAINER)) return true;
        return false;
    }

    private boolean isShulkerBox(ItemStack stack) {
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock;
    }

    private int getShulkerColor(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock sb) {
            DyeColor c = sb.getColor();
            return c != null ? c.getTextureDiffuseColor() : -1;
        }
        return -1;
    }

    private int calcRows(List<ItemStack> items, int boxWidth) {
        return (items.size() - 1) / boxWidth + 1;
    }

    private void boxPart(GuiGraphics g, int atX, int atY, int fromX, int fromY, int toX, int toY, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, atX, atY, (float) fromX, (float) fromY, toX, toY, 256, 256, color);
    }

    private void drawBar(GuiGraphics g, int x, int y, int yStart, int boxWidth, int howTall, int color) {
        boxPart(g, x, y, 0, yStart, 5, howTall, color);
        for (int i = 0; i < boxWidth + 1; i++) {
            boxPart(g, x + 4 + i * 18, y, 4, yStart, 18, howTall, color);
        }
        boxPart(g, x + 4 + (boxWidth + 1) * 18, y, 22, yStart, 6, howTall, color);
    }

    private void renderClassic(GuiGraphics g, int mouseX, int mouseY, List<ItemStack> items, String title, int color,
                               int leftPos, int topPos, int imageWidth, int imageHeight) {
        int boxWidth = 8;
        int toolTipHeight = 8 + calcRows(items, boxWidth) * 18;
        int center = toolTipHeight / 2;

        int lengthOver = mouseX + 32 + boxWidth * 18 - g.guiWidth();
        int lengthAbove = mouseY - 23 - center;
        int lengthBelow = mouseY - 10 + toolTipHeight - g.guiHeight() - center;

        int drawX = mouseX + 4 - (Math.max(lengthOver, 0));
        int drawY = mouseY - 12 - center - (Math.max(lengthBelow, 0)) - (Math.min(lengthAbove, 0));

        drawBar(g, drawX, drawY - 11, 0, boxWidth, 16, color);

        int row = 0;
        int slot = 0;
        int x;
        int y = drawY + 6;

        boxPart(g, drawX, drawY + 5, 0, 4, 5, 18, color);
        boxPart(g, drawX + (boxWidth + 1) * 18 + 5, drawY + 5, 23, 5, 5, 18, color);

        for (int i = 0; i < items.size(); i++) {
            if (slot > boxWidth) {
                slot = 0;
                row++;
                boxPart(g, drawX, drawY + 5 + 18 * row, 0, 4, 5, 18, color);
                boxPart(g, drawX + (boxWidth + 1) * 18 + 5, drawY + 5 + 18 * row, 23, 5, 5, 18, color);
            }
            x = drawX + 6 + 18 * slot;
            y = drawY + 6 + 18 * row;
            boxPart(g, x - 1, y - 1, 5, 17, 18, 18, color);
            renderSmallItem(g, items.get(i), x, y);
            slot++;
        }

        while (boxWidth + 1 > slot) {
            x = drawX + 6 + 18 * slot;
            boxPart(g, x - 1, y - 1, 5, 17, 18, 18, color);
            slot++;
        }

        drawBar(g, drawX, drawY + (row + 1) * 18 + 5, 35, boxWidth, 5, color);
        g.drawString(Minecraft.getInstance().font, title.replace("[", "").replace("]", ""), drawX + 6, drawY - 6, -1, true);
    }

    private void renderLookStar(GuiGraphics g, int mouseX, int mouseY, List<ItemStack> items, String title,
                                int leftPos, int topPos, int imageWidth, int imageHeight) {
        int boxWidth = 9;
        int rows = calcRows(items, boxWidth);
        int contentW = boxWidth * (SLOT_SIZE + GAP) - GAP;
        int contentH = rows * (SLOT_SIZE + GAP) - GAP;
        int titleHeight = 12;
        int widgetWidth = contentW + PADDING * 2;
        int widgetHeight = titleHeight + PADDING + contentH + PADDING;

        int rightEdge = leftPos + imageWidth;
        int x = rightEdge + 6;
        int y = topPos + 10;
        if (x + widgetWidth > g.guiWidth() - 4) {
            x = g.guiWidth() - widgetWidth - 4;
            y = topPos + imageHeight + 6;
        }
        x = Math.max(4, x);
        y = Math.max(4, y);
        if (y + widgetHeight > g.guiHeight() - 4) {
            y = g.guiHeight() - widgetHeight - 4;
        }

        GuiRenderer.drawRoundedRect(g, x, y, widgetWidth, widgetHeight, 7, BG, false);
        GuiRenderer.drawOutline(g, x, y, widgetWidth, widgetHeight, 7, 0.5f, BORDER, false);

        g.drawString(Minecraft.getInstance().font, title, x + PADDING, y + 4, 0xFFFFFFFF, false);

        float startX = x + PADDING;
        float startY = y + titleHeight + PADDING;
        int slotBg = 0x64000000;

        for (int i = 0; i < items.size(); i++) {
            int col = i % boxWidth;
            int row = i / boxWidth;
            float sx = startX + col * (SLOT_SIZE + GAP);
            float sy = startY + row * (SLOT_SIZE + GAP);

            GuiRenderer.drawRoundedRect(g, sx, sy, SLOT_SIZE, SLOT_SIZE, 3, slotBg, false);

            ItemStack itemStack = items.get(i);
            if (itemStack.isEmpty()) continue;

            float itemSize = SLOT_SIZE * ITEM_SCALE;
            GuiItemRenderer.drawItem(g, itemStack,
                    sx + (SLOT_SIZE - itemSize) / 2,
                    sy + (SLOT_SIZE - itemSize) / 2,
                    ITEM_SCALE, 1f);
        }
    }

    private void renderSmallItem(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
        g.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
}
