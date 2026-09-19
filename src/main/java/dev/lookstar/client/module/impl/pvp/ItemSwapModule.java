package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.hud.notifications.NotificationType;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.util.inventory.InventoryActions;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.NonNull;
import org.lwjgl.glfw.GLFW;

@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
public class ItemSwapModule extends ClientModule {

    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
    private final BooleanSetting notifications = new BooleanSetting("Уведомления", true);

    private String lastItemName = "Unknown";
    private long lastSwapTime = 0L;
    private int currentStep = 0;
    private int targetSlot = -1;
    private boolean isPressed = false;

    public ItemSwapModule() {
        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "gulpvp");
        addSettings(swapBind, mode, swapMode, notifications);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (!this.isState()) return;
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;

        if (swapMode.is("Без открытия") && currentStep != 0) {
            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
        }

        if (currentStep == 0) {
            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
            if (keyDown && !isPressed) {
                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
                    handleSwapLogic(mc.player);
                }
                isPressed = true;
            } else if (!keyDown) {
                isPressed = false;
            }
            return;
        }

        processInventorySwap(mc.player);
    }

    private void handleSwapLogic(LocalPlayer player) {
        ItemStack offhand = player.getInventory().getItem(40);
        boolean wantTotem = true;

        if (mode.is("Sphere")) {
            wantTotem = false;
        } else if (mode.is("Toggle")) {
            wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
        }

        int slot = findItemOnly(player, wantTotem);
        if (slot == -1 && mode.is("Toggle")) {
            slot = findItemOnly(player, !wantTotem);
        }

        if (slot == -1) {
            if (notifications.isEnabled()) {
                LookStarClient.getInstance().getNotificationManager().post("Swap", "Item not found in inventory!", NotificationType.ERROR);
            }
            resetSwap();
            return;
        }

        lastItemName = getCleanName(offhand);

        if (slot >= 36) {
            ItemStack targetStack = player.getInventory().getItem(slot - 36);
            String targetItemName = getCleanName(targetStack);

            fastHotbarSwap(player, slot);

            postSwapNotification(lastItemName + " -> " + targetItemName);
            lastSwapTime = System.currentTimeMillis();
        } else {
            targetSlot = slot;
            mc.setScreen(swapMode.is("Без открытия") ? new GhostInventory(player) : new InventoryScreen(player));
            currentStep = 1;
        }
    }

    private void processInventorySwap(LocalPlayer player) {
        if (currentStep == 1) {
            sendOffhandSwapClick((short) targetSlot);
            player.closeContainer();
            mc.setScreen(null);

            ItemStack newOffhand = player.getInventory().getItem(40);
            postSwapNotification(lastItemName + " -> " + getCleanName(newOffhand));
            resetSwap();
        }
    }

    private void sendOffhandSwapClick(int slot) {
        if (mc.player == null || mc.gameMode == null) return;
        mc.gameMode.handleInventoryMouseClick(0, slot, 40, ClickType.SWAP, mc.player);
    }

    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
        }
        return -1;
    }

    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
        if (containerSlot < 36 || containerSlot > 44) return;
        int hotbarSlot = containerSlot - 36;
        int oldSlot = player.getInventory().getSelectedSlot();
        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(hotbarSlot));
        player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(oldSlot));
    }

    private String getCleanName(ItemStack stack) {
        if (stack.isEmpty()) return "Empty";

        String name = ChatFormatting.stripFormatting(stack.getHoverName().getString());

        name = name.replaceAll("(?i)FFF", "");

        name = name.replaceAll("&[0-9a-zA-Z]{1,10}", "")
                .replaceAll("[\\[\\]★]", "")
                .replaceAll("\\s+", " ")
                .trim();

        return name.isEmpty() ? "Item" : name;
    }
    private void postSwapNotification(String message) {
        if (!notifications.isEnabled()) return;
        LookStarClient.getInstance().getNotificationManager().post("Swap", message, NotificationType.ENABLE);
    }

    private boolean isSphere(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
    }

    private void resetSwap() {
        currentStep = 0;
        targetSlot = -1;
    }

    public static class GhostInventory extends InventoryScreen {
        public GhostInventory(Player player) { super(player); }
        @Override public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
        @Override public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
        @Override public boolean isPauseScreen() { return false; }
        @Override public boolean shouldCloseOnEsc() { return false; }
    }
}