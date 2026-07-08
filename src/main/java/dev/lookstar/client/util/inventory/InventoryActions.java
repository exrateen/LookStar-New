package dev.lookstar.client.util.inventory;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.HashedStack;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class InventoryActions {

    public static final int OFFHAND_SLOT = 45;
    private static final Minecraft mc = Minecraft.getInstance();

    public static int toContainerSlot(int slot) {

        if (slot >= 0 && slot <= 8) {
            return slot + 36;
        }

        return slot;
    }

    public static int findItem(Item item) {

        if (mc.player == null) {
            return -1;
        }

        for (int i = 0; i < 45; i++) {

            ItemStack stack =
                    mc.player.getInventory().getItem(i);

            if (stack.is(item)) {
                return toContainerSlot(i);
            }
        }

        return -1;
    }

    public static int findSphere() {

        if (mc.player == null) {
            return -1;
        }

        for (int i = 0; i < 45; i++) {

            ItemStack stack =
                    mc.player.getInventory().getItem(i);

            if (!stack.isEmpty() && stack.is(Items.PLAYER_HEAD)) {
                return toContainerSlot(i);
            }
        }

        return -1;
    }

    public static void pickupSwap(int slot, int target) {

        click(slot);

        click(target);

        click(slot);
    }

    public static void click(int slot) {

        if (mc.player == null) {
            return;
        }

        Int2ObjectMap<HashedStack> changed =
                new Int2ObjectOpenHashMap<>();

        changed.put(slot, HashedStack.EMPTY);

        mc.player.connection.send(
                new ServerboundContainerClickPacket(
                        mc.player.containerMenu.containerId,
                        mc.player.containerMenu.getStateId(),

                        (short) slot, // FIX
                        (byte) 0,     // FIX

                        ClickType.PICKUP,
                        changed,
                        HashedStack.EMPTY
                )
        );
    }

    public static void click(int slot, int button, ClickType type) {
        if (mc.player == null || mc.gameMode == null || slot == -1) return;

        // Вызываем ванильный обработчик, который сам создаст нужный пакет и обновит клиент!
        mc.gameMode.handleInventoryMouseClick(
                mc.player.containerMenu.containerId,
                slot,
                button,
                type,
                mc.player
        );
    }

    public static void fastSwap(int hotbarSlot) {

        if (mc.player == null) {
            return;
        }

        int oldSlot =
                mc.player.getInventory().getSelectedSlot(); // FIX

        if (hotbarSlot != oldSlot) {

            mc.player.connection.send(
                    new ServerboundSetCarriedItemPacket(
                            hotbarSlot
                    )
            );
        }

        mc.player.connection.send(
                new ServerboundPlayerActionPacket(
                        ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
                        BlockPos.ZERO,
                        Direction.DOWN
                )
        );

        if (hotbarSlot != oldSlot) {

            mc.player.connection.send(
                    new ServerboundSetCarriedItemPacket(
                            oldSlot
                    )
            );
        }
    }
}