package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.input.KeyInputEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.util.inventory.InventoryActions;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@ModuleMetadata(
        name = "ElytraSwap",
        description = "Помощник с элитрами",
        category = ModuleCategory.PVP
)
public class ElytraSwapModule extends ClientModule {

    private final KeyBindSetting swapKey =
            new KeyBindSetting("Swap Key", -1);


    private final BooleanSetting flyAfterSwap =
            new BooleanSetting("Fly After Swap", true);

    private SwapTask swapTask;

    public ElytraSwapModule() {
        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "skytime" , "gulpvp");
        addSettings(
                swapKey,
                flyAfterSwap
        );
    }

    @SubscribeEvent
    public void onKey(KeyInputEvent e) {
        if (!this.isState()) return;
        if (mc.player == null) {
            return;
        }

        if (e.getAction() != 1) {
            return;
        }

        if (e.getKeyCode() == swapKey.getKeyCode()) {
            startSwap();
        }
    }

    @SubscribeEvent
    public void onUpdate(ClientTickEvent e) {
        if (mc.player == null || swapTask == null) {
            return;
        }

        switch (swapTask.stage) {
            case 0 -> {
                if (mc.screen == null) {
                    mc.setScreen(new InventoryScreen(mc.player));
                    swapTask.stage++;
                    // Устанавливаем время первого действия
                    swapTask.lastActionTime = System.currentTimeMillis();
                }
            }

            case 1, 2, 3 -> {
                // Задержка между кликами (в мс)
                long delay = 5;

                if (System.currentTimeMillis() - swapTask.lastActionTime >= delay) {
                    if (swapTask.stage == 1) {
                        InventoryActions.click(swapTask.from.index, 0, ClickType.PICKUP);
                    } else if (swapTask.stage == 2) {
                        InventoryActions.click(swapTask.chest.index, 0, ClickType.PICKUP);
                    } else if (swapTask.stage == 3) {
                        InventoryActions.click(swapTask.from.index, 0, ClickType.PICKUP);
                    }

                    swapTask.lastActionTime = System.currentTimeMillis();
                    swapTask.stage++;
                }
            }

            default -> {
                mc.setScreen(null);

                if (flyAfterSwap.isEnabled() && swapTask.equipingElytra) {
                    mc.player.connection.sendCommand("fly");
                }

                swapTask = null;
            }
        }
    }

    private void startSwap() {

        Slot chestSlot = getChestSlot();

        if (chestSlot == null) {
            return;
        }

        boolean wearingElytra =
                chestSlot.getItem().getItem() == Items.ELYTRA;

        if (!wearingElytra) {

            Slot elytra = findElytra();

            if (elytra != null) {
                swapTask = new SwapTask(
                        elytra,
                        chestSlot,
                        true
                );
            }

        } else {

            Slot armor = findChestplate();

            if (armor != null) {
                swapTask = new SwapTask(
                        armor,
                        chestSlot,
                        false
                );
            }
        }
    }

    private Slot getChestSlot() {

        if (mc.player != null) {
            return mc.player.containerMenu.slots.stream()
                    .filter(slot -> slot.index == 6)
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private Slot findElytra() {

        if (mc.player != null) {
            return mc.player.containerMenu.slots.stream()
                    .filter(slot -> {
                        ItemStack stack = slot.getItem();

                        return !stack.isEmpty()
                                && stack.getItem() == Items.ELYTRA;
                    })
                    .findFirst()
                    .orElse(null);
        }
        return null;
    }

    private Slot findChestplate() {
        if (mc.player == null) {
            return null;
        }

        return mc.player.containerMenu.slots.stream()
                .filter(slot -> {
                    ItemStack stack = slot.getItem();

                    if (stack.isEmpty()) {
                        return false;
                    }

                    return stack.is(Items.DIAMOND_CHESTPLATE)
                            || stack.is(Items.NETHERITE_CHESTPLATE)
                            || stack.is(Items.IRON_CHESTPLATE)
                            || stack.is(Items.GOLDEN_CHESTPLATE)
                            || stack.is(Items.CHAINMAIL_CHESTPLATE)
                            || stack.is(Items.LEATHER_CHESTPLATE);
                })
                .findFirst()
                .orElse(null);
    }

    private static class SwapTask {
        int stage;
        final Slot from;
        final Slot chest;
        final boolean equipingElytra;
        long lastActionTime; // Поле для задержки

        SwapTask(Slot from, Slot chest, boolean equipingElytra) {
            this.from = from;
            this.chest = chest;
            this.equipingElytra = equipingElytra;
            this.lastActionTime = System.currentTimeMillis(); // Инициализация
        }
    }
//    private static class SwapTask {
//
//        int stage;
//
//        final Slot from;
//        final Slot chest;
//        final boolean equipingElytra;
//
//        SwapTask(
//                Slot from,
//                Slot chest,
//                boolean equipingElytra
//        ) {
//            this.from = from;
//            this.chest = chest;
//            this.equipingElytra = equipingElytra;
//        }
//    }
}