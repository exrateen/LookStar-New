package dev.lookstar.client.util.server.hollyworld;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.hud.notifications.NotificationType;
import dev.lookstar.client.util.server.ServerMatcher;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class HollyWorldConnect {

    private static final Minecraft mc = Minecraft.getInstance();
    private static final ExecutorService executor = Executors.newSingleThreadExecutor();

    private static final long HUB_WAIT_MS = 200L;
    private static final long MENU_WAIT_MS = 200L;
    private static final long CLICK_DELAY_MS = 200L;
    private static final long SLOT_WAIT_MS = 100L;

    private HollyWorldConnect() {}

    public static void join(String serverId) {
        if (mc.player == null || mc.gameMode == null) {
            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Игрок или взаимодействие недоступны", NotificationType.ERROR);
            return;
        }

        String currentIp = ServerMatcher.getCurrentServerIP();
        boolean isHollyWorld = currentIp.toLowerCase().contains("holyworld") || currentIp.toLowerCase().contains("holly");

        if (!isHollyWorld) {
            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Эта функция доступна только на сервере HollyWorld!", NotificationType.ERROR);
            return;
        }

        String num = digits(serverId);
        if (num.isEmpty()) {
            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Не удалось определить номер анархии: " + serverId, NotificationType.ERROR);
            return;
        }

        int anarchyNumber;
        try {
            anarchyNumber = Integer.parseInt(num);
        } catch (NumberFormatException e) {
            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Неверный номер анархии: " + num, NotificationType.ERROR);
            return;
        }

        boolean is120 = serverId != null && serverId.toUpperCase().contains("NEW");

        executor.execute(() -> {
            try {
                waitForWorld();

                mc.execute(() -> mc.setScreen(null));
                sleep(CLICK_DELAY_MS);

                sendCommand("hub");
                sleep(HUB_WAIT_MS);

                waitForWorld();

                sendCommand("menu");
                sleep(MENU_WAIT_MS);

                if (is120) {
                    join120(anarchyNumber);
                } else {
                    join116(anarchyNumber);
                }

                LookStarClient.getInstance().getNotificationManager().post("HollyWorld", "Подключение к Анархия-" + anarchyNumber, NotificationType.INFO);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Сбой автоперехода: " + e.getClass().getSimpleName(), NotificationType.ERROR
                );
            }
        });
    }


    private static void waitForWorld() throws InterruptedException {
        while (mc.level == null) {
            sleep(100L);
        }
    }
//    public static void join(String serverId) {
//        if (mc.player == null || mc.gameMode == null) {
//            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Игрок или взаимодействие недоступны", NotificationType.ERROR);
//            return;
//        }
//
//        String currentIp = ServerMatcher.getCurrentServerIP();
//        boolean isHollyWorld = currentIp.toLowerCase().contains("holyworld") || currentIp.toLowerCase().contains("holly");
//
//        if (!isHollyWorld) {
//            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Эта функция доступна только на сервере HollyWorld!", NotificationType.ERROR);
//            return;
//        }
//
//        String num = digits(serverId);
//        if (num.isEmpty()) {
//            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Не удалось определить номер анархии: " + serverId, NotificationType.ERROR);
//            return;
//        }
//
//        int anarchyNumber;
//        try {
//            anarchyNumber = Integer.parseInt(num);
//        } catch (NumberFormatException e) {
//            LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Неверный номер анархии: " + num, NotificationType.ERROR);
//            return;
//        }
//
//        boolean is120 = serverId != null && serverId.toUpperCase().contains("NEW");
//
//        executor.execute(() -> {
//            try {
//                mc.setScreen(null);
//                sleep(CLICK_DELAY_MS);
//
//                sendCommand("hub");
//                sleep(HUB_WAIT_MS);
//
//                sendCommand("menu");
//                sleep(MENU_WAIT_MS);
//
//                if (is120) {
//                    join120(anarchyNumber);
//                } else {
//                    join116(anarchyNumber);
//                }
//
//                LookStarClient.getInstance().getNotificationManager().post("HollyWorld", "Подключение к Анархия-" + anarchyNumber, NotificationType.INFO);
//            } catch (InterruptedException e) {
//                Thread.currentThread().interrupt();
//            } catch (Exception e) {
//                LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Сбой автоперехода: " + e.getClass().getSimpleName(), NotificationType.ERROR);
//            }
//        });
//    }

    private static void join120(int anarchyNumber) throws InterruptedException {
        clickSlot(10);
        sleep(SLOT_WAIT_MS);
        findAndClickHead(anarchyNumber);
    }

    private static void join116(int anarchyNumber) throws InterruptedException {
        clickSlot(12);
        sleep(SLOT_WAIT_MS);

        int armorStandCount = getArmorStandCount(anarchyNumber);
        findAndClickArmorStand(armorStandCount);
        sleep(SLOT_WAIT_MS);

        findAndClickHead(anarchyNumber);
    }

    private static int getArmorStandCount(int number) {
        if (number <= 12) return 1;
        if (number <= 26) return 2;
        if (number <= 39) return 3;
        return 16;
    }

    private static void findAndClickArmorStand(int count) throws InterruptedException {
        for (int attempt = 0; attempt < 5; attempt++) {
            sleep(SLOT_WAIT_MS);

            int slot = findArmorStandSlot(count);
            if (slot >= 0) {
                clickSlot(slot);
                return;
            }
        }

        LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Армор-стенд (режим " + count + ") не найден в меню", NotificationType.ERROR);
    }

    private static int findArmorStandSlot(int count) {
        if (mc.player == null) return -1;
        AbstractContainerMenu menu = mc.player.containerMenu;

        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            if (stack.getItem() != Items.ARMOR_STAND) continue;
            if (stack.getCount() == count) {
                return slot.getContainerSlot();
            }
        }

        return -1;
    }

    private static void findAndClickHead(int anarchyNumber) throws InterruptedException {
        for (int attempt = 0; attempt < 5; attempt++) {
            sleep(SLOT_WAIT_MS);

            int slot = findHeadSlot(anarchyNumber);
            if (slot >= 0) {
                clickSlot(slot);
                return;
            }
        }

        LookStarClient.getInstance().getNotificationManager().post("Ошибка", "Голова Анархия-" + anarchyNumber + " не найдена в меню", NotificationType.ERROR);
    }

    private static int findHeadSlot(int anarchyNumber) {
        if (mc.player == null) return -1;
        AbstractContainerMenu menu = mc.player.containerMenu;

        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            if (stack.getItem() != Items.PLAYER_HEAD) continue;
            if (stack.getCount() == anarchyNumber) {
                return slot.getContainerSlot();
            }
        }

        return -1;
    }

    private static void sendCommand(String command) {
        mc.execute(() -> {
            if (mc.player == null || mc.getConnection() == null) return;
            String cmd = command == null ? "" : command.trim();
            if (cmd.startsWith("/")) cmd = cmd.substring(1);
            if (cmd.isEmpty()) return;
            mc.getConnection().sendCommand(cmd);
        });
    }

    private static void clickSlot(int slot) {
        mc.execute(() -> {
            if (mc.gameMode == null || mc.player == null) return;
            AbstractContainerMenu menu = mc.player.containerMenu;
            if (mc.screen == null) return;

            mc.gameMode.handleInventoryMouseClick(menu.containerId, slot, 0, ClickType.PICKUP, mc.player);
        });
    }

    private static String digits(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) b.append(c);
        }
        return b.toString();
    }

    private static void sleep(long ms) throws InterruptedException {
        Thread.sleep(ms);
    }

    public static void shutdown() {
        executor.shutdown();
    }
}
