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

        // Сохраняем имя ДО свапа
        lastItemName = getCleanName(offhand);

        if (slot >= 36) {
            // Исправлено: просто вычитаем 36, чтобы получить правильный индекс хотбара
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

        // 1. Получаем имя и убираем цвета майнкрафта
        String name = ChatFormatting.stripFormatting(stack.getHoverName().getString());

        // 2. Удаляем все вхождения "FFF" (регистронезависимо)
        name = name.replaceAll("(?i)FFF", "");

        // 3. Удаляем цвета амперсанда (если остались), скобки, звезды и лишние пробелы
        name = name.replaceAll("&[0-9a-zA-Z]{1,10}", "")
                .replaceAll("[\\[\\]★]", "")
                .replaceAll("\\s+", " ") // Сворачиваем двойные пробелы в один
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

//package dev.lookstar.client.module.impl.pvp;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//import dev.lookstar.client.hud.notifications.NotificationType;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
//import dev.lookstar.client.module.setting.impl.KeyBindSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.util.inventory.InventoryActions;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//import net.minecraft.client.player.LocalPlayer;
//import net.minecraft.core.BlockPos;
//import net.minecraft.core.Direction;
//import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
//import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.inventory.ClickType;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//import org.jspecify.annotations.NonNull;
//import org.lwjgl.glfw.GLFW;
//
//@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
//public class ItemSwapModule extends ClientModule {
//
//    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
//    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
//    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
//
//    private String lastItemName = "Unknown";
//    private long lastSwapTime = 0L;
//    private int currentStep = 0;
//    private int targetSlot = -1;
//    private boolean isPressed = false;
//
//    public ItemSwapModule() {
//        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "gulpvp");
//        addSettings(swapBind, mode, swapMode);
//    }
//
//    @SubscribeEvent
//    public void onUpdate(LocalPlayerTickEvent event) {
//        if (!this.isState()) return;
//        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
//
//        if (swapMode.is("Без открытия") && currentStep != 0) {
//            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
//        }
//
//        if (currentStep == 0) {
//            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
//            if (keyDown && !isPressed) {
//                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
//                    handleSwapLogic(mc.player);
//                }
//                isPressed = true;
//            } else if (!keyDown) {
//                isPressed = false;
//            }
//            return;
//        }
//
//        processInventorySwap(mc.player);
//    }
//
//    private void handleSwapLogic(LocalPlayer player) {
//        ItemStack offhand = player.getInventory().getItem(40);
//
//        boolean wantTotem = true;
//        if (mode.is("Totem")) {
//            wantTotem = true;
//        } else if (mode.is("Sphere")) {
//            wantTotem = false;
//        } else if (mode.is("Toggle")) {
//            wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
//        }
//
//        int slot = findItemOnly(player, wantTotem);
//
//        if (slot == -1 && mode.is("Toggle")) {
//            slot = findItemOnly(player, !wantTotem);
//        }
//
//        if (slot == -1) {
//            LookStarClient.getInstance().getNotificationManager().post(
//                    "Swap", "Item not found in inventory!", NotificationType.ERROR
//            );
//            resetSwap();
//            return;
//        }
//
//        lastItemName = offhand.is(Items.TOTEM_OF_UNDYING) ? "Totem" : (isSphere(offhand) ? "Sphere" : "Empty");
//
//        if (slot >= 36) {
//            fastHotbarSwap(player, slot);
//
//            ItemStack newOffhand = player.getInventory().getItem(40);
//            String newItemName = newOffhand.is(Items.TOTEM_OF_UNDYING) ? "Totem" : (isSphere(newOffhand) ? "Sphere" : "Empty");
//
//            LookStarClient.getInstance().getNotificationManager().post(
//                    "Swap", lastItemName + " -> " + newItemName, NotificationType.ENABLE
//            );
//            lastSwapTime = System.currentTimeMillis();
//        } else {
//            targetSlot = slot;
//            mc.setScreen(swapMode.is("Без открытия") ? new GhostInventory(player) : new InventoryScreen(player));
//            currentStep = 1;
//        }
//    }
//
//    private void processInventorySwap(LocalPlayer player) {
//        if (currentStep == 1) {
//            sendOffhandSwapClick((short) targetSlot);
//            player.closeContainer();
//            mc.setScreen(null);
//
//            ItemStack newOffhand = player.getInventory().getItem(40);
//            String newItemName = newOffhand.is(Items.TOTEM_OF_UNDYING) ? "Totem" : (isSphere(newOffhand) ? "Sphere" : "Empty");
//
//            LookStarClient.getInstance().getNotificationManager().post(
//                    "Swap", lastItemName + " -> " + newItemName, NotificationType.ENABLE
//            );
//
//            resetSwap();
//        }
//    }
//
//    private void sendOffhandSwapClick(int slot) {
//        if (mc.player == null || mc.gameMode == null) return;
//
//        mc.gameMode.handleInventoryMouseClick(0, slot, 40, ClickType.SWAP, mc.player);
//    }
//
//    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
//        for (int i = 0; i < 36; i++) {
//            ItemStack stack = player.getInventory().getItem(i);
//            if (stack.isEmpty()) continue;
//
//            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
//            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
//        }
//        return -1;
//    }
//
//    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
//        if (containerSlot < 36 || containerSlot > 44) return;
//        int hotbarSlot = containerSlot - 36;
//        int oldSlot = player.getInventory().getSelectedSlot();
//
//        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(hotbarSlot));
//        player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
//        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(oldSlot));
//    }
//
//    private boolean isSphere(ItemStack stack) {
//        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
//    }
//
//    private void resetSwap() {
//        currentStep = 0;
//        targetSlot = -1;
//    }
//
//    public static class GhostInventory extends InventoryScreen {
//        public GhostInventory(Player player) { super(player); }
//        @Override public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
//        @Override public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
//        @Override public boolean isPauseScreen() { return false; }
//        @Override public boolean shouldCloseOnEsc() { return false; }
//    }
//}
//
//
////package dev.lookstar.client.module.impl.pvp;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
////import dev.lookstar.client.module.setting.impl.ModeSetting;
////import dev.lookstar.client.util.inventory.InventoryActions;
////import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
////import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
////import net.minecraft.client.gui.GuiGraphics;
////import net.minecraft.client.gui.screens.inventory.InventoryScreen;
////import net.minecraft.client.player.LocalPlayer;
////import net.minecraft.core.BlockPos;
////import net.minecraft.core.Direction;
////import net.minecraft.network.HashedStack;
////import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
////import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
////import net.minecraft.world.entity.player.Player;
////import net.minecraft.world.inventory.ClickType;
////import net.minecraft.world.item.ItemStack;
////import net.minecraft.world.item.Items;
////import org.jspecify.annotations.NonNull;
////import org.lwjgl.glfw.GLFW;
////
////@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
////public class ItemSwapModule extends ClientModule {
////
////    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
////    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
////    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
////
////    private long lastSwapTime = 0L;
////    private long lastClickTime = 0L;
////    private int currentStep = 0;
////    private int targetSlot = -1;
////    private boolean isPressed = false;
////
////    public ItemSwapModule() {
////        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "gulpvp");
////        addSettings(swapBind, mode, swapMode);
////    }
////
////    @SubscribeEvent
////    public void onUpdate(LocalPlayerTickEvent event) {
////        if (!this.isState()) return;
////        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
////
////        if (swapMode.is("Без открытия") && currentStep != 0) {
////            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
////        }
////
////        if (currentStep == 0) {
////            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
////            if (keyDown && !isPressed) {
////                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
////                    handleSwapLogic(mc.player);
////                }
////                isPressed = true;
////            } else if (!keyDown) {
////                isPressed = false;
////            }
////            return;
////        }
////
////        processInventorySwap(mc.player);
////    }
////
////    private void handleSwapLogic(LocalPlayer player) {
////        ItemStack offhand = player.getInventory().getItem(40);
////        int slot = -1;
////
////        if (mode.is("Totem")) {
////            slot = findItemOnly(player, true);
////        } else if (mode.is("Sphere")) {
////            slot = findItemOnly(player, false);
////        } else if (mode.is("Toggle")) {
////            boolean wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
////            slot = findItemOnly(player, wantTotem);
////            if (slot == -1) slot = findItemOnly(player, !wantTotem);
////        }
////
////        if (slot == -1) {
////            resetSwap();
////            return;
////        }
////
////        if (slot >= 36) {
////            fastHotbarSwap(player, slot);
////            lastSwapTime = System.currentTimeMillis();
////            return;
////        }
////
////        targetSlot = slot;
////        mc.setScreen(swapMode.is("Без открытия") ? new GhostInventory(player) : new InventoryScreen(player));
////        currentStep = 1;
////        lastClickTime = System.currentTimeMillis();
////    }
////
////    private void processInventorySwap(LocalPlayer player) {
////        long delay = 5; // Задержка в мс
////        if (System.currentTimeMillis() - lastClickTime < delay) return;
////
////        switch (currentStep) {
////            case 1 -> {
////                // Берем предмет
////                InventoryActions.click(targetSlot, 0, ClickType.PICKUP);
////                currentStep = 2;
////                lastClickTime = System.currentTimeMillis();
////            }
////            case 2 -> {
////                // Кликаем в офхенд
////                InventoryActions.click(45, 0, ClickType.PICKUP);
////                currentStep = 3;
////                lastClickTime = System.currentTimeMillis();
////            }
////            case 3 -> {
////                // Кладем обратно (если в офхенде что-то было)
////                InventoryActions.click(targetSlot, 0, ClickType.PICKUP);
////
////                // Завершение
////                player.closeContainer();
////                mc.setScreen(null);
////                if (swapMode.is("Без открытия")) mc.mouseHandler.grabMouse();
////
////                lastSwapTime = System.currentTimeMillis();
////                resetSwap();
////            }
////        }
////    }
////
////    private void clickSlot(short slot) {
////        if (mc.player == null) return;
////        HashedStack carried = HashedStack.EMPTY;
////        Int2ObjectMap<HashedStack> changes = new Int2ObjectOpenHashMap<>();
////        changes.put(slot, HashedStack.EMPTY);
////        mc.player.connection.send(new ServerboundContainerClickPacket(0, mc.player.containerMenu.getStateId(), slot, (byte) 0, ClickType.PICKUP, changes, carried));
////    }
////
////    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
////        for (int i = 0; i < 45; i++) {
////            ItemStack stack = player.getInventory().getItem(i);
////            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
////            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
////        }
////        return -1;
////    }
////
////    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
////        int hotbarSlot = containerSlot - 36;
////        int oldSlot = player.getInventory().getSelectedSlot();
////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(hotbarSlot));
////        player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(oldSlot));
////    }
////
////    private boolean isSphere(ItemStack stack) {
////        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
////    }
////
////    private void resetSwap() {
////        currentStep = 0;
////        targetSlot = -1;
////    }
////
////    public static class GhostInventory extends InventoryScreen {
////        public GhostInventory(Player player) { super(player); }
////        @Override public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
////        @Override public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
////        @Override public boolean isPauseScreen() { return false; }
////        @Override public boolean shouldCloseOnEsc() { return false; }
////    }
////}
////
//////package dev.lookstar.client.module.impl.pvp;
//////
//////import dev.lookstar.client.event.SubscribeEvent;
//////import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//////import dev.lookstar.client.module.api.ClientModule;
//////import dev.lookstar.client.module.api.ModuleCategory;
//////import dev.lookstar.client.module.api.ModuleMetadata;
//////import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
//////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
//////import dev.lookstar.client.module.setting.impl.ModeSetting;
//////import dev.lookstar.client.util.inventory.InventoryActions;
//////import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
//////import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
//////import net.minecraft.client.gui.GuiGraphics;
//////import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//////import net.minecraft.client.player.LocalPlayer;
//////import net.minecraft.core.BlockPos;
//////import net.minecraft.core.Direction;
//////import net.minecraft.network.HashedStack;
//////import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
//////import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
//////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
//////import net.minecraft.world.entity.player.Player;
//////import net.minecraft.world.inventory.ClickType;
//////import net.minecraft.world.item.ItemStack;
//////import net.minecraft.world.item.Items;
//////import org.jspecify.annotations.NonNull;
//////import org.lwjgl.glfw.GLFW;
//////
//////@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
//////public class ItemSwapModule extends ClientModule {
//////
//////    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
//////    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
//////    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
//////
//////    private long lastSwapTime = 0L;
//////    private int currentStep = 0;
//////    private int targetSlot = -1;
//////    private boolean isPressed = false;
//////
//////    public ItemSwapModule() {
//////        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime" , "gulpvp");
//////        addSettings(swapBind, mode, swapMode);
//////    }
//////
//////    @SubscribeEvent
//////    public void onUpdate(LocalPlayerTickEvent event) {
//////        if (!this.isState()) return;
//////        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
//////
//////        if (swapMode.is("Без открытия") && currentStep != 0) {
//////            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
//////        }
//////
//////        if (currentStep == 0) {
//////            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
//////            if (keyDown && !isPressed) {
//////                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
//////                    handleSwapLogic(mc.player);
//////                }
//////                isPressed = true;
//////            } else if (!keyDown) {
//////                isPressed = false;
//////            }
//////            return;
//////        }
//////
//////        processInventorySwap(mc.player);
//////    }
//////
//////    private void handleSwapLogic(LocalPlayer player) {
//////        ItemStack offhand = player.getInventory().getItem(40);
//////        int slot = -1;
//////
//////        if (mode.is("Totem")) {
//////            slot = findItemOnly(player, true);
//////        } else if (mode.is("Sphere")) {
//////            slot = findItemOnly(player, false);
//////        } else if (mode.is("Toggle")) {
//////            boolean wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
//////            slot = findItemOnly(player, wantTotem);
//////            if (slot == -1) {
//////                slot = findItemOnly(player, !wantTotem);
//////            }
//////        }
//////
//////        // Если слот равен -1, значит предмет не найден.
//////        // Мы просто выходим, не открывая GUI и не начиная процесс свапа.
//////        if (slot == -1) {
//////            resetSwap();
//////            return;
//////        }
//////
//////        if (slot >= 36) {
//////            fastHotbarSwap(player, slot);
//////            lastSwapTime = System.currentTimeMillis();
//////            return;
//////        }
//////
//////        targetSlot = slot;
//////
//////        mc.setScreen(swapMode.is("Без открытия") ? new GhostInventory(player) : new InventoryScreen(player));
//////
//////        currentStep = 1;
//////    }
//////
//////    private void processInventorySwap(LocalPlayer player) {
//////        if (currentStep == 1) {
//////            clickSlot((short) targetSlot);
//////            clickSlot((short) 45);
//////            clickSlot((short) targetSlot);
//////
//////            player.closeContainer();
//////            mc.setScreen(null);
//////
//////            if (swapMode.is("Без открытия")) {
//////                mc.mouseHandler.grabMouse();
//////            }
//////
//////            lastSwapTime = System.currentTimeMillis();
//////            resetSwap();
//////        }
//////    }
//////
//////    private void clickSlot(short slot) {
//////        if (mc.player == null) return;
//////        HashedStack carried = HashedStack.EMPTY;
//////        Int2ObjectMap<HashedStack> changes = new Int2ObjectOpenHashMap<>();
//////        changes.put(slot, HashedStack.EMPTY);
//////
//////        mc.player.connection.send(new ServerboundContainerClickPacket(0, mc.player.containerMenu.getStateId(), slot, (byte) 0, ClickType.PICKUP, changes, carried));
//////    }
//////
//////    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
//////        for (int i = 0; i < 45; i++) {
//////            ItemStack stack = player.getInventory().getItem(i);
//////            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
//////            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
//////        }
//////        return -1;
//////    }
//////
//////    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
//////        if (containerSlot < 36 || containerSlot > 44) return;
//////        int hotbarSlot = containerSlot - 36;
//////        int oldSlot = player.getInventory().getSelectedSlot();
//////
//////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(hotbarSlot));
//////        player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
//////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(oldSlot));
//////    }
//////
//////    private boolean isSphere(ItemStack stack) {
//////        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
//////    }
//////
//////    private void resetSwap() {
//////        currentStep = 0;
//////        targetSlot = -1;
//////    }
//////
//////    public static class GhostInventory extends InventoryScreen {
//////        public GhostInventory(Player player) { super(player); }
//////
//////        @Override public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
//////        @Override public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
//////        @Override public boolean isPauseScreen() { return false; }
//////        @Override public boolean shouldCloseOnEsc() { return false; }
//////    }
//////}
//////
////////package dev.lookstar.client.module.impl.pvp;
////////
////////import dev.lookstar.client.event.SubscribeEvent;
////////import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
////////import dev.lookstar.client.module.api.ClientModule;
////////import dev.lookstar.client.module.api.ModuleCategory;
////////import dev.lookstar.client.module.api.ModuleMetadata;
////////import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
////////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
////////import dev.lookstar.client.module.setting.impl.ModeSetting;
////////import dev.lookstar.client.util.inventory.InventoryActions;
////////import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
////////import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
////////import net.minecraft.client.gui.GuiGraphics;
////////import net.minecraft.client.gui.screens.inventory.InventoryScreen;
////////import net.minecraft.client.player.LocalPlayer;
////////import net.minecraft.core.BlockPos;
////////import net.minecraft.core.Direction;
////////import net.minecraft.network.HashedStack;
////////import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
////////import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
////////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
////////import net.minecraft.world.entity.player.Player;
////////import net.minecraft.world.inventory.ClickType;
////////import net.minecraft.world.item.ItemStack;
////////import net.minecraft.world.item.Items;
////////import org.jspecify.annotations.NonNull;
////////import org.lwjgl.glfw.GLFW;
////////
////////@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
////////public class ItemSwapModule extends ClientModule {
////////
////////    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
////////    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
////////    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
////////
////////    private long lastSwapTime = 0L;
////////    private int currentStep = 0;
////////    private int targetSlot = -1;
////////    private boolean isPressed = false;
////////
////////    public ItemSwapModule() {
////////        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime");
////////        addSettings(swapBind, mode, swapMode);
////////    }
////////
////////    @SubscribeEvent
////////    public void onUpdate(LocalPlayerTickEvent event) {
////////        if (!this.isState()) return;
////////        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
////////        if (swapMode.is("Без открытия") && currentStep != 0) {
////////            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
////////        }
////////
////////        if (currentStep == 0) {
////////            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
////////            if (keyDown && !isPressed) {
////////                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
////////                    handleSwapLogic(mc.player);
////////                }
////////                isPressed = true;
////////            } else if (!keyDown) {
////////                isPressed = false;
////////            }
////////            return;
////////        }
////////
////////        processInventorySwap(mc.player);
////////    }
////////
////////    private void handleSwapLogic(LocalPlayer player) {
////////        ItemStack offhand = player.getInventory().getItem(40);
////////
////////        int slot = -1;
////////
////////        if (mode.is("Totem")) {
////////            slot = findItemOnly(player, true);
////////        } else if (mode.is("Sphere")) {
////////            slot = findItemOnly(player, false);
////////        } else if (mode.is("Toggle")) {
////////
////////            boolean wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
////////
////////            slot = findItemOnly(player, wantTotem);
////////
////////            if (slot == -1) {
////////                slot = findItemOnly(player, !wantTotem);
////////            }
////////        }
////////
////////        if (slot == -1) {
////////            resetSwap();
////////            return;
//
//
//
////package dev.lookstar.client.module.impl.pvp;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
////import dev.lookstar.client.module.setting.impl.ModeSetting;
////import dev.lookstar.client.util.inventory.InventoryActions;
////import net.minecraft.client.gui.GuiGraphics;
////import net.minecraft.client.gui.screens.inventory.InventoryScreen;
////import net.minecraft.client.player.LocalPlayer;
////import net.minecraft.core.BlockPos;
////import net.minecraft.core.Direction;
////import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
////import net.minecraft.world.entity.player.Player;
////import net.minecraft.world.inventory.ClickType;
////import net.minecraft.world.item.ItemStack;
////import net.minecraft.world.item.Items;
////import org.jspecify.annotations.NonNull;
////import org.lwjgl.glfw.GLFW;
////
////@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
////public class ItemSwapModule extends ClientModule {
////
////    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
////    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
////    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
////
////    private long lastSwapTime = 0L;
////    private int currentStep = 0;
////    private int targetSlot = -1;
////    private boolean isPressed = false;
////
////    public ItemSwapModule() {
////        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "gulpvp");
////        addSettings(swapBind, mode, swapMode);
////    }
////
////    @SubscribeEvent
////    public void onUpdate(LocalPlayerTickEvent event) {
////        if (!this.isState()) return;
////        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
////
////        if (swapMode.is("Без открытия") && currentStep != 0) {
////            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
////        }
////
////        if (currentStep == 0) {
////            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
////            if (keyDown && !isPressed) {
////                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
////                    handleSwapLogic(mc.player);
////                }
////                isPressed = true;
////            } else if (!keyDown) {
////                isPressed = false;
////            }
////            return;
////        }
////
////        processInventorySwap(mc.player);
////    }
////
////    private void handleSwapLogic(LocalPlayer player) {
////        ItemStack offhand = player.getInventory().getItem(40);
////        int slot = -1;
////
////        if (mode.is("Totem")) {
////            slot = findItemOnly(player, true);
////        } else if (mode.is("Sphere")) {
////            slot = findItemOnly(player, false);
////        } else if (mode.is("Toggle")) {
////            boolean wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
////            slot = findItemOnly(player, wantTotem);
////            if (slot == -1) slot = findItemOnly(player, !wantTotem);
////        }
////
////        if (slot == -1) {
////            resetSwap();
////            return;
////        }
////
////        if (slot >= 36) {
////            fastHotbarSwap(player, slot);
////            lastSwapTime = System.currentTimeMillis();
////            return;
////        }
////
////        targetSlot = slot;
////        mc.setScreen(swapMode.is("Без открытия") ? new GhostInventory(player) : new InventoryScreen(player));
////        currentStep = 1;
////    }
////
////    private void processInventorySwap(LocalPlayer player) {
////        if (currentStep == 1) {
////            sendOffhandSwapClick((short) targetSlot);
////
////            player.closeContainer();
////            mc.setScreen(null);
////
////            if (swapMode.is("Без открытия")) {
////                mc.mouseHandler.grabMouse();
////            }
////
////            lastSwapTime = System.currentTimeMillis();
////            resetSwap();
////        }
////    }
////
////    private void sendOffhandSwapClick(int slot) {
////        if (mc.player == null || mc.gameMode == null) return;
////
////        mc.gameMode.handleInventoryMouseClick(0, slot, 40, ClickType.SWAP, mc.player);
////    }
////
////    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
////        for (int i = 0; i < 45; i++) {
////            ItemStack stack = player.getInventory().getItem(i);
////            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
////            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
////        }
////        return -1;
////    }
////
////    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
////        if (containerSlot < 36 || containerSlot > 44) return;
////        int hotbarSlot = containerSlot - 36;
////        int oldSlot = player.getInventory().getSelectedSlot();
////
////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(hotbarSlot));
////        player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(oldSlot));
////    }
////
////    private boolean isSphere(ItemStack stack) {
////        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
////    }
////
////    private void resetSwap() {
////        currentStep = 0;
////        targetSlot = -1;
////    }
////
////    public static class GhostInventory extends InventoryScreen {
////        public GhostInventory(Player player) { super(player); }
////        @Override public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
////        @Override public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
////        @Override public boolean isPauseScreen() { return false; }
////        @Override public boolean shouldCloseOnEsc() { return false; }
////    }
////}
////
////
//////package dev.lookstar.client.module.impl.pvp;
//////
//////import dev.lookstar.client.event.SubscribeEvent;
//////import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//////import dev.lookstar.client.module.api.ClientModule;
//////import dev.lookstar.client.module.api.ModuleCategory;
//////import dev.lookstar.client.module.api.ModuleMetadata;
//////import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
//////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
//////import dev.lookstar.client.module.setting.impl.ModeSetting;
//////import dev.lookstar.client.util.inventory.InventoryActions;
//////import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
//////import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
//////import net.minecraft.client.gui.GuiGraphics;
//////import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//////import net.minecraft.client.player.LocalPlayer;
//////import net.minecraft.core.BlockPos;
//////import net.minecraft.core.Direction;
//////import net.minecraft.network.HashedStack;
//////import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
//////import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
//////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
//////import net.minecraft.world.entity.player.Player;
//////import net.minecraft.world.inventory.ClickType;
//////import net.minecraft.world.item.ItemStack;
//////import net.minecraft.world.item.Items;
//////import org.jspecify.annotations.NonNull;
//////import org.lwjgl.glfw.GLFW;
//////
//////@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
//////public class ItemSwapModule extends ClientModule {
//////
//////    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
//////    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
//////    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
//////
//////    private long lastSwapTime = 0L;
//////    private long lastClickTime = 0L;
//////    private int currentStep = 0;
//////    private int targetSlot = -1;
//////    private boolean isPressed = false;
//////
//////    public ItemSwapModule() {
//////        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "gulpvp");
//////        addSettings(swapBind, mode, swapMode);
//////    }
//////
//////    @SubscribeEvent
//////    public void onUpdate(LocalPlayerTickEvent event) {
//////        if (!this.isState()) return;
//////        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
//////
//////        if (swapMode.is("Без открытия") && currentStep != 0) {
//////            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
//////        }
//////
//////        if (currentStep == 0) {
//////            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
//////            if (keyDown && !isPressed) {
//////                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
//////                    handleSwapLogic(mc.player);
//////                }
//////                isPressed = true;
//////            } else if (!keyDown) {
//////                isPressed = false;
//////            }
//////            return;
//////        }
//////
//////        processInventorySwap(mc.player);
//////    }
//////
//////    private void handleSwapLogic(LocalPlayer player) {
//////        ItemStack offhand = player.getInventory().getItem(40);
//////        int slot = -1;
//////
//////        if (mode.is("Totem")) {
//////            slot = findItemOnly(player, true);
//////        } else if (mode.is("Sphere")) {
//////            slot = findItemOnly(player, false);
//////        } else if (mode.is("Toggle")) {
//////            boolean wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
//////            slot = findItemOnly(player, wantTotem);
//////            if (slot == -1) slot = findItemOnly(player, !wantTotem);
//////        }
//////
//////        if (slot == -1) {
//////            resetSwap();
//////            return;
//////        }
//////
//////        if (slot >= 36) {
//////            fastHotbarSwap(player, slot);
//////            lastSwapTime = System.currentTimeMillis();
//////            return;
//////        }
//////
//////        targetSlot = slot;
//////        mc.setScreen(swapMode.is("Без открытия") ? new GhostInventory(player) : new InventoryScreen(player));
//////        currentStep = 1;
//////        lastClickTime = System.currentTimeMillis();
//////    }
//////
//////    private void processInventorySwap(LocalPlayer player) {
//////        long delay = 5; // Задержка в мс
//////        if (System.currentTimeMillis() - lastClickTime < delay) return;
//////
//////        switch (currentStep) {
//////            case 1 -> {
//////                // Берем предмет
//////                InventoryActions.click(targetSlot, 0, ClickType.PICKUP);
//////                currentStep = 2;
//////                lastClickTime = System.currentTimeMillis();
//////            }
//////            case 2 -> {
//////                // Кликаем в офхенд
//////                InventoryActions.click(45, 0, ClickType.PICKUP);
//////                currentStep = 3;
//////                lastClickTime = System.currentTimeMillis();
//////            }
//////            case 3 -> {
//////                // Кладем обратно (если в офхенде что-то было)
//////                InventoryActions.click(targetSlot, 0, ClickType.PICKUP);
//////
//////                // Завершение
//////                player.closeContainer();
//////                mc.setScreen(null);
//////                if (swapMode.is("Без открытия")) mc.mouseHandler.grabMouse();
//////
//////                lastSwapTime = System.currentTimeMillis();
//////                resetSwap();
//////            }
//////        }
//////    }
//////
//////    private void clickSlot(short slot) {
//////        if (mc.player == null) return;
//////        HashedStack carried = HashedStack.EMPTY;
//////        Int2ObjectMap<HashedStack> changes = new Int2ObjectOpenHashMap<>();
//////        changes.put(slot, HashedStack.EMPTY);
//////        mc.player.connection.send(new ServerboundContainerClickPacket(0, mc.player.containerMenu.getStateId(), slot, (byte) 0, ClickType.PICKUP, changes, carried));
//////    }
//////
//////    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
//////        for (int i = 0; i < 45; i++) {
//////            ItemStack stack = player.getInventory().getItem(i);
//////            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
//////            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
//////        }
//////        return -1;
//////    }
//////
//////    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
//////        int hotbarSlot = containerSlot - 36;
//////        int oldSlot = player.getInventory().getSelectedSlot();
//////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(hotbarSlot));
//////        player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
//////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(oldSlot));
//////    }
//////
//////    private boolean isSphere(ItemStack stack) {
//////        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
//////    }
//////
//////    private void resetSwap() {
//////        currentStep = 0;
//////        targetSlot = -1;
//////    }
//////
//////    public static class GhostInventory extends InventoryScreen {
//////        public GhostInventory(Player player) { super(player); }
//////        @Override public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
//////        @Override public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
//////        @Override public boolean isPauseScreen() { return false; }
//////        @Override public boolean shouldCloseOnEsc() { return false; }
//////    }
//////}
//////
////////package dev.lookstar.client.module.impl.pvp;
////////
////////import dev.lookstar.client.event.SubscribeEvent;
////////import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
////////import dev.lookstar.client.module.api.ClientModule;
////////import dev.lookstar.client.module.api.ModuleCategory;
////////import dev.lookstar.client.module.api.ModuleMetadata;
////////import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
////////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
////////import dev.lookstar.client.module.setting.impl.ModeSetting;
////////import dev.lookstar.client.util.inventory.InventoryActions;
////////import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
////////import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
////////import net.minecraft.client.gui.GuiGraphics;
////////import net.minecraft.client.gui.screens.inventory.InventoryScreen;
////////import net.minecraft.client.player.LocalPlayer;
////////import net.minecraft.core.BlockPos;
////////import net.minecraft.core.Direction;
////////import net.minecraft.network.HashedStack;
////////import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
////////import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
////////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
////////import net.minecraft.world.entity.player.Player;
////////import net.minecraft.world.inventory.ClickType;
////////import net.minecraft.world.item.ItemStack;
////////import net.minecraft.world.item.Items;
////////import org.jspecify.annotations.NonNull;
////////import org.lwjgl.glfw.GLFW;
////////
////////@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
////////public class ItemSwapModule extends ClientModule {
////////
////////    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
////////    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
////////    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
////////
////////    private long lastSwapTime = 0L;
////////    private int currentStep = 0;
////////    private int targetSlot = -1;
////////    private boolean isPressed = false;
////////
////////    public ItemSwapModule() {
////////        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime" , "gulpvp");
////////        addSettings(swapBind, mode, swapMode);
////////    }
////////
////////    @SubscribeEvent
////////    public void onUpdate(LocalPlayerTickEvent event) {
////////        if (!this.isState()) return;
////////        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
////////
////////        if (swapMode.is("Без открытия") && currentStep != 0) {
////////            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
////////        }
////////
////////        if (currentStep == 0) {
////////            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
////////            if (keyDown && !isPressed) {
////////                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
////////                    handleSwapLogic(mc.player);
////////                }
////////                isPressed = true;
////////            } else if (!keyDown) {
////////                isPressed = false;
////////            }
////////            return;
////////        }
////////
////////        processInventorySwap(mc.player);
////////    }
////////
////////    private void handleSwapLogic(LocalPlayer player) {
////////        ItemStack offhand = player.getInventory().getItem(40);
////////        int slot = -1;
////////
////////        if (mode.is("Totem")) {
////////            slot = findItemOnly(player, true);
////////        } else if (mode.is("Sphere")) {
////////            slot = findItemOnly(player, false);
////////        } else if (mode.is("Toggle")) {
////////            boolean wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
////////            slot = findItemOnly(player, wantTotem);
////////            if (slot == -1) {
////////                slot = findItemOnly(player, !wantTotem);
////////            }
////////        }
////////
////////        // Если слот равен -1, значит предмет не найден.
////////        // Мы просто выходим, не открывая GUI и не начиная процесс свапа.
////////        if (slot == -1) {
////////            resetSwap();
////////            return;
////////        }
////////
////////        if (slot >= 36) {
////////            fastHotbarSwap(player, slot);
////////            lastSwapTime = System.currentTimeMillis();
////////            return;
////////        }
////////
////////        targetSlot = slot;
////////
////////        mc.setScreen(swapMode.is("Без открытия") ? new GhostInventory(player) : new InventoryScreen(player));
////////
////////        currentStep = 1;
////////    }
////////
////////    private void processInventorySwap(LocalPlayer player) {
////////        if (currentStep == 1) {
////////            clickSlot((short) targetSlot);
////////            clickSlot((short) 45);
////////            clickSlot((short) targetSlot);
////////
////////            player.closeContainer();
////////            mc.setScreen(null);
////////
////////            if (swapMode.is("Без открытия")) {
////////                mc.mouseHandler.grabMouse();
////////            }
////////
////////            lastSwapTime = System.currentTimeMillis();
////////            resetSwap();
////////        }
////////    }
////////
////////    private void clickSlot(short slot) {
////////        if (mc.player == null) return;
////////        HashedStack carried = HashedStack.EMPTY;
////////        Int2ObjectMap<HashedStack> changes = new Int2ObjectOpenHashMap<>();
////////        changes.put(slot, HashedStack.EMPTY);
////////
////////        mc.player.connection.send(new ServerboundContainerClickPacket(0, mc.player.containerMenu.getStateId(), slot, (byte) 0, ClickType.PICKUP, changes, carried));
////////    }
////////
////////    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
////////        for (int i = 0; i < 45; i++) {
////////            ItemStack stack = player.getInventory().getItem(i);
////////            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
////////            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
////////        }
////////        return -1;
////////    }
////////
////////    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
////////        if (containerSlot < 36 || containerSlot > 44) return;
////////        int hotbarSlot = containerSlot - 36;
////////        int oldSlot = player.getInventory().getSelectedSlot();
////////
////////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(hotbarSlot));
////////        player.connection.send(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
////////        if (hotbarSlot != oldSlot) player.connection.send(new ServerboundSetCarriedItemPacket(oldSlot));
////////    }
////////
////////    private boolean isSphere(ItemStack stack) {
////////        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
////////    }
////////
////////    private void resetSwap() {
////////        currentStep = 0;
////////        targetSlot = -1;
////////    }
////////
////////    public static class GhostInventory extends InventoryScreen {
////////        public GhostInventory(Player player) { super(player); }
////////
////////        @Override public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
////////        @Override public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {}
////////        @Override public boolean isPauseScreen() { return false; }
////////        @Override public boolean shouldCloseOnEsc() { return false; }
////////    }
////////}
////////
//////////package dev.lookstar.client.module.impl.pvp;
//////////
//////////import dev.lookstar.client.event.SubscribeEvent;
//////////import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//////////import dev.lookstar.client.module.api.ClientModule;
//////////import dev.lookstar.client.module.api.ModuleCategory;
//////////import dev.lookstar.client.module.api.ModuleMetadata;
//////////import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
//////////import dev.lookstar.client.module.setting.impl.KeyBindSetting;
//////////import dev.lookstar.client.module.setting.impl.ModeSetting;
//////////import dev.lookstar.client.util.inventory.InventoryActions;
//////////import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
//////////import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
//////////import net.minecraft.client.gui.GuiGraphics;
//////////import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//////////import net.minecraft.client.player.LocalPlayer;
//////////import net.minecraft.core.BlockPos;
//////////import net.minecraft.core.Direction;
//////////import net.minecraft.network.HashedStack;
//////////import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
//////////import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
//////////import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
//////////import net.minecraft.world.entity.player.Player;
//////////import net.minecraft.world.inventory.ClickType;
//////////import net.minecraft.world.item.ItemStack;
//////////import net.minecraft.world.item.Items;
//////////import org.jspecify.annotations.NonNull;
//////////import org.lwjgl.glfw.GLFW;
//////////
//////////@ModuleMetadata(name = "ItemSwap", description = "Быстро меняет предмет в левой руке на тотем или сферу", category = ModuleCategory.PVP)
//////////public class ItemSwapModule extends ClientModule {
//////////
//////////    private final KeyBindSetting swapBind = new KeyBindSetting("Бинд", GLFW.GLFW_KEY_G);
//////////    private final ModeSetting mode = new ModeSetting("Предмет", "Totem", "Totem", "Sphere", "Toggle");
//////////    private final ModeSetting swapMode = new ModeSetting("Тип свапа", "С открытием", "С открытием", "Без открытия");
//////////
//////////    private long lastSwapTime = 0L;
//////////    private int currentStep = 0;
//////////    private int targetSlot = -1;
//////////    private boolean isPressed = false;
//////////
//////////    public ItemSwapModule() {
//////////        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime");
//////////        addSettings(swapBind, mode, swapMode);
//////////    }
//////////
//////////    @SubscribeEvent
//////////    public void onUpdate(LocalPlayerTickEvent event) {
//////////        if (!this.isState()) return;
//////////        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE || mc.player == null) return;
//////////        if (swapMode.is("Без открытия") && currentStep != 0) {
//////////            GLFW.glfwSetInputMode(mc.getWindow().handle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_DISABLED);
//////////        }
//////////
//////////        if (currentStep == 0) {
//////////            boolean keyDown = mc.screen == null && swapBind.isPressed(mc.getWindow().handle());
//////////            if (keyDown && !isPressed) {
//////////                if (System.currentTimeMillis() - lastSwapTime >= 200L) {
//////////                    handleSwapLogic(mc.player);
//////////                }
//////////                isPressed = true;
//////////            } else if (!keyDown) {
//////////                isPressed = false;
//////////            }
//////////            return;
//////////        }
//////////
//////////        processInventorySwap(mc.player);
//////////    }
//////////
//////////    private void handleSwapLogic(LocalPlayer player) {
//////////        ItemStack offhand = player.getInventory().getItem(40);
//////////
//////////        int slot = -1;
//////////
//////////        if (mode.is("Totem")) {
//////////            slot = findItemOnly(player, true);
//////////        } else if (mode.is("Sphere")) {
//////////            slot = findItemOnly(player, false);
//////////        } else if (mode.is("Toggle")) {
//////////
//////////            boolean wantTotem = !offhand.is(Items.TOTEM_OF_UNDYING);
//////////
//////////            slot = findItemOnly(player, wantTotem);
//////////
//////////            if (slot == -1) {
//////////                slot = findItemOnly(player, !wantTotem);
//////////            }
//////////        }
//////////
//////////        if (slot == -1) {
//////////            resetSwap();
//////////            return;
//////////        }
//////////
//////////        if (slot < 0 || slot > 44) {
//////////            resetSwap();
//////////            return;
//////////        }
//////////
//////////        if (slot >= 36) {
//////////            fastHotbarSwap(player, slot);
//////////            lastSwapTime = System.currentTimeMillis();
//////////            return;
//////////        }
//////////
//////////        targetSlot = slot;
//////////
//////////        mc.setScreen(
//////////                swapMode.is("Без открытия")
//////////                        ? new GhostInventory(player)
//////////                        : new InventoryScreen(player)
//////////        );
//////////
//////////        currentStep = 1;
//////////    }
//////////
//////////    private void processInventorySwap(LocalPlayer player) {
//////////
//////////        if (currentStep == 1) {
//////////            clickSlot((short) targetSlot);
//////////            clickSlot((short) 45);
//////////            clickSlot((short) targetSlot);
//////////
//////////            player.closeContainer();
//////////            mc.setScreen(null);
//////////
//////////            if (swapMode.is("Без открытия")) {
//////////                mc.mouseHandler.grabMouse();
//////////            }
//////////
//////////            lastSwapTime = System.currentTimeMillis();
//////////            resetSwap();
//////////        }
//////////    }
//////////
//////////    private void clickSlot(short slot) {
//////////        if (mc.player == null) return;
//////////        HashedStack carried = HashedStack.EMPTY;
//////////        Int2ObjectMap<HashedStack> changes = new Int2ObjectOpenHashMap<>();
//////////        changes.put(slot, HashedStack.EMPTY);
//////////
//////////        mc.player.connection.send(new ServerboundContainerClickPacket(
//////////                0, mc.player.containerMenu.getStateId(), slot, (byte) 0, ClickType.PICKUP, changes, carried
//////////        ));
//////////    }
//////////
//////////    private int findItemOnly(LocalPlayer player, boolean wantTotem) {
//////////        for (int i = 0; i < 45; i++) {
//////////            ItemStack stack = player.getInventory().getItem(i);
//////////            if (wantTotem && stack.is(Items.TOTEM_OF_UNDYING)) return InventoryActions.toContainerSlot(i);
//////////            if (!wantTotem && isSphere(stack)) return InventoryActions.toContainerSlot(i);
//////////        }
//////////        return -1;
//////////    }
//////////
//////////    private void fastHotbarSwap(LocalPlayer player, int containerSlot) {
//////////
//////////        if (containerSlot < 36 || containerSlot > 44) {
//////////            return;
//////////        }
//////////
//////////        int hotbarSlot = containerSlot - 36;
//////////
//////////        int oldSlot = player.getInventory().getSelectedSlot();
//////////
//////////        if (hotbarSlot != oldSlot) {
//////////            player.connection.send(
//////////                    new ServerboundSetCarriedItemPacket(hotbarSlot)
//////////            );
//////////        }
//////////
//////////        player.connection.send(
//////////                new ServerboundPlayerActionPacket(
//////////                        ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
//////////                        BlockPos.ZERO,
//////////                        Direction.DOWN
//////////                )
//////////        );
//////////
//////////        if (hotbarSlot != oldSlot) {
//////////            player.connection.send(
//////////                    new ServerboundSetCarriedItemPacket(oldSlot)
//////////            );
//////////        }
//////////    }
//////////
//////////    private boolean isSphere(ItemStack stack) {
//////////        return !stack.isEmpty() && stack.is(Items.PLAYER_HEAD);
//////////    }
//////////
//////////    private void resetSwap() {
//////////        currentStep = 0;
//////////        targetSlot = -1;
//////////    }
//////////
//////////    public static class GhostInventory extends InventoryScreen {
//////////        public GhostInventory(Player player) {
//////////            super(player);
//////////        }
//////////
//////////        @Override
//////////        public void render(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
//////////        }
//////////
//////////        @Override
//////////        public void renderBackground(@NonNull GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
//////////        }
//////////
//////////        @Override
//////////        public boolean isPauseScreen() {
//////////            return false;
//////////        }
//////////
//////////        @Override
//////////        public boolean shouldCloseOnEsc() {
//////////            return false;
//////////        }
//////////    }
//////////}
