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

import java.util.List;

@ModuleMetadata(name = "ShulkerTooltip", description = "Показывает содержимое шалкера", category = ModuleCategory.UTILITIES)
public class ShulkerTooltipModule extends ClientModule {

    public final ModeSetting showMode = new ModeSetting("Режим показа", "Всегда", "Всегда", "По клавише");
    public final KeyBindSetting showKey = new KeyBindSetting("Клавиша показа", 342);
    public final BooleanSetting enableChests = new BooleanSetting("Сундуки", false);

    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/gui/shulker_parts.png");

    public ShulkerTooltipModule() {
        addSettings(showMode, showKey, enableChests);
    }

    @SubscribeEvent
    public void onScreenRender(ContainerScreenRenderEvent event) {
        if (!isState() || mc.player == null) return;
        if (event.stage() == ContainerScreenRenderEvent.Stage.PRE) return;

        Slot slot = event.hoveredSlot();
        if (slot == null || !slot.hasItem()) return;

        ItemStack stack = slot.getItem();
        if (!isStorageItem(stack)) return;
        if (!shouldShowPreview()) return;

        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents == null) return;
        List<ItemStack> items = contents.stream().toList();
        if (items.isEmpty()) return;

        String title = stack.getHoverName().getString();

        renderClassic(event.guiGraphics(), event.mouseX(), event.mouseY(), items, title, getShulkerColor(stack));
    }

    @SubscribeEvent
    public void onTooltip(RenderTooltipEvent event) {
        if (!isState() || mc.player == null) return;

        Slot slot = event.hoveredSlot();
        if (slot == null || !slot.hasItem()) return;

        ItemStack stack = slot.getItem();
        if (!isStorageItem(stack)) return;
        if (!shouldShowPreview()) return;

        ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
        if (contents == null) return;

        for (ItemStack content : contents.stream().toList()) {
            if (!content.isEmpty()) {
                event.cancel();
                return;
            }
        }
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean shouldShowPreview() {
        if (showMode.is("Всегда")) return true;
        return showKey.isPressed(mc.getWindow().handle());
    }

    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    private boolean isStorageItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (isShulkerBox(stack)) return true;
        return enableChests.isEnabled() && stack.has(DataComponents.CONTAINER);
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

    private void renderClassic(GuiGraphics g, int mouseX, int mouseY, List<ItemStack> items, String title, int color) {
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

        for (ItemStack item : items) {
            if (slot > boxWidth) {
                slot = 0;
                row++;
                boxPart(g, drawX, drawY + 5 + 18 * row, 0, 4, 5, 18, color);
                boxPart(g, drawX + (boxWidth + 1) * 18 + 5, drawY + 5 + 18 * row, 23, 5, 5, 18, color);
            }
            x = drawX + 6 + 18 * slot;
            y = drawY + 6 + 18 * row;
            boxPart(g, x - 1, y - 1, 5, 17, 18, 18, color);
            renderSmallItem(g, item, x, y);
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

    private void renderSmallItem(GuiGraphics g, ItemStack stack, int x, int y) {
        g.renderItem(stack, x, y);
        g.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
    }
}