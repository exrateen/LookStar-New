package dev.lookstar.client.module.impl.utilities.macro;

import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public abstract class ItemMacroModule extends ClientModule {
    private final List<MacroBind> macroBinds = new ArrayList<>();
    private int lastUsedSlot = -1;

    protected void registerItemMacro(Item item, String name, int defaultKey) {
        registerMacro(stack -> stack.getItem() == item, name, defaultKey);
    }

    protected void registerShulkerMacro() {
        registerMacro(stack -> stack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof ShulkerBoxBlock, "Рюкзак", 67);
    }

    protected void handleMacroTick() {
        if (mc.player == null || mc.level == null || mc.screen != null) {
            return;
        }

        for (MacroBind bind : macroBinds) {
            if (bind.setting.isPressed(mc.getWindow().handle())) {
                if (!bind.latch) {
                    switchToFirstMatching(bind.itemMatcher);
                    bind.latch = true;
                }
            } else {
                bind.latch = false;
            }
        }
    }

    private void registerMacro(Predicate<ItemStack> itemMatcher, String name, int defaultKey) {
        KeyBindSetting setting = new KeyBindSetting(name, defaultKey);
        addSettings(setting);
        macroBinds.add(new MacroBind(itemMatcher, setting));
    }

    private void switchToFirstMatching(Predicate<ItemStack> itemMatcher) {
        if (mc.player == null) {
            return;
        }

        for (int i = 0; i < 9; ++i) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (itemMatcher.test(stack)) {
                selectSlot(i);
                return;
            }
        }
    }

    private void selectSlot(int slot) {
        if (mc.player == null) return;

        mc.player.getInventory().setSelectedSlot(slot);

        mc.options.keyHotbarSlots[slot].setDown(true);

        lastUsedSlot = slot;
    }


    protected void releaseMacroKeys() {
        if (lastUsedSlot != -1) {
            mc.options.keyHotbarSlots[lastUsedSlot].setDown(false);
            lastUsedSlot = -1;
        }
    }


    private static class MacroBind {
        final Predicate<ItemStack> itemMatcher;
        final KeyBindSetting setting;
        boolean latch;

        MacroBind(Predicate<ItemStack> itemMatcher, KeyBindSetting setting) {
            this.itemMatcher = itemMatcher;
            this.setting = setting;
        }
    }
}
