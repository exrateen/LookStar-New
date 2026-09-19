package dev.lookstar.client.hud.elements.armor;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ArmorWarningService {
    private static final EquipmentSlot[] SLOT_IDS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final List<ItemStack> lastStacks = new ArrayList<>(Collections.nCopies(SLOT_IDS.length, ItemStack.EMPTY));

    public List<ItemStack> getArmorItems(Player player, String displayMode, double minPercent) {
        List<ItemStack> items = new ArrayList<>();

        for (EquipmentSlot slot : SLOT_IDS) {
            items.add(player.getItemBySlot(slot));
        }

        return switch (displayMode) {
            case "Если есть" -> items.stream().allMatch(ItemStack::isEmpty) ? Collections.emptyList() : items;
            case "Не пустые" -> items.stream().filter(s -> !s.isEmpty()).toList();
            case "Поврежденные" -> items.stream().filter(s -> shouldShowWarning(s, minPercent)).toList();
            default -> items;
        };
    }

    public boolean shouldPlayBreakSound(Player player, double minPercent) {
        boolean play = false;

        for (int i = 0; i < SLOT_IDS.length; i++) {
            ItemStack current = player.getItemBySlot(SLOT_IDS[i]);
            ItemStack last = lastStacks.set(i, current.copy());

            if (!last.isEmpty()
                    && !current.isEmpty()
                    && last.getDamageValue() != current.getDamageValue()
                    && shouldShowWarning(current, minPercent)) {
                play = true;
            }
        }
        return play;
    }

    public boolean shouldShowWarning(ItemStack stack, double minPercent) {
        if (stack.isEmpty() || !stack.isDamageableItem()) return false;

        int dmg = stack.getDamageValue();
        int max = stack.getMaxDamage();

        double percent = 1.0 - ((double) dmg / max);

        return percent * 100 <= minPercent;
    }

    public void reset() {
        Collections.fill(lastStacks, ItemStack.EMPTY);
    }
}
