package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ConnectionPacketEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.hud.notifications.NotificationType;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

import java.util.Locale;

@ModuleMetadata(name = "RWJoiner", description = "Автоматически заходит на выбранный гриф", category = ModuleCategory.UTILITIES)
public class RWJoinerModule extends ClientModule {

    private static final String SUCCESS_MESSAGE = "Вход на гриф #%s: успешно";
    private static final String FAILURE_MESSAGE = "Вход на гриф #%s: неудачно";

    private static String localizedMessage(String key, String fallback) {
        return TranslationManager.translatePresent(key, fallback);
    }

    public final NumberSetting serverNumberSetting = new NumberSetting("Номер грифа", 1, 1, 70);
    private int targetServerNumber;
    private int currentPage;
    private boolean serverSelectScreenOpen;
    private int actionCooldownTicks;

    public RWJoinerModule() {
        this.restriction = ModuleVisibilityRule.Group.REALLY_WORLD.rule();
        addSettings(serverNumberSetting);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (mc.player == null || mc.gameMode == null) return;

        targetServerNumber = (int) serverNumberSetting.getValue();
        currentPage = 0;
        serverSelectScreenOpen = false;
        actionCooldownTicks = 0;

        if (!useCompass()) {
            addChatMessage(ChatFormatting.RED, "RWJoiner: компас должен быть в хотбаре");
            onDisable();
        }
    }

    @Override
    public void onDisable() {
        serverSelectScreenOpen = false;
        actionCooldownTicks = 0;
        currentPage = 0;
        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (!this.isState() || mc.player == null) return;
        navigateServerGui();
    }

    @SubscribeEvent
    public void onPacketReceive(ConnectionPacketEvent event) {
        if (!this.isState() || mc.player == null) return;
        if (event.getType() != ConnectionPacketEvent.Type.RECEIVE) return;

        if (event.getPacket() instanceof ClientboundSystemChatPacket packet) {
            handleJoinResultMessage(event, packet.content().getString());
        } else if (event.getPacket() instanceof ClientboundLoginPacket) {
            addChatMessage(ChatFormatting.GREEN, SUCCESS_MESSAGE, targetServerNumber);
            onDisable();
        } else if (event.getPacket() instanceof ClientboundOpenScreenPacket packet) {
            String title = packet.getTitle().getString().toLowerCase(Locale.ROOT);
            if (title.contains("выбор сервера")) {
                serverSelectScreenOpen = true;
                currentPage = 0;
                actionCooldownTicks = 2;
            }
        }
    }

    private void handleJoinResultMessage(ConnectionPacketEvent event, String message) {
        String lower = message.toLowerCase(Locale.ROOT);
        if (lower.contains("подождите несколько секунд")) {
            event.cancel();
            return;
        }
        if (lower.contains("сервер переполнен")) {
            event.cancel();
            addChatMessage(ChatFormatting.RED, localizedMessage("lookstar.module.rwjoiner.join_fail", FAILURE_MESSAGE), targetServerNumber);
            LookStarClient.getInstance().getNotificationManager().post("RWJoiner",
                    String.format(localizedMessage("lookstar.module.rwjoiner.join_fail", FAILURE_MESSAGE), targetServerNumber), NotificationType.ERROR);
            onDisable();
            return;
        }
        if (lower.contains("вы успешно") || lower.contains("успешно подключены")) {
            addChatMessage(ChatFormatting.GREEN, localizedMessage("lookstar.module.rwjoiner.join_success", SUCCESS_MESSAGE), targetServerNumber);
            LookStarClient.getInstance().getNotificationManager().post("RWJoiner",
                    String.format(localizedMessage("lookstar.module.rwjoiner.join_success", SUCCESS_MESSAGE), targetServerNumber), NotificationType.ENABLE);
            onDisable();
        }
    }

    private void addChatMessage(ChatFormatting color, String format, Object... args) {
        MutableComponent msg = Component.literal(String.format(format, args)).withStyle(color);
        mc.gui.getChat().addMessage(msg);
    }

    private int findCompassHotbarSlot() {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getItem(i).is(Items.COMPASS)) {
                return i;
            }
        }
        return -1;
    }

    private boolean useCompass() {
        if (mc.player == null || mc.gameMode == null) return false;
        int slot = findCompassHotbarSlot();
        if (slot == -1) return false;
        mc.player.getInventory().setSelectedSlot(slot);
        mc.player.connection.send(new ServerboundSetCarriedItemPacket(slot));
        mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        return true;
    }

    private boolean clickSlot(int slotIndex) {
        if (mc.player == null || mc.gameMode == null) return false;
        if (slotIndex < 0 || slotIndex >= mc.player.containerMenu.slots.size()) return false;
        mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slotIndex, 0, ClickType.PICKUP, mc.player);
        return true;
    }

    private boolean navigateToPage() {
        int targetPage = (targetServerNumber - 1) / 32;
        if (currentPage < targetPage) {
            if (clickSlot(44)) {
                currentPage++;
                actionCooldownTicks = 4;
            }
            return true;
        }
        if (currentPage > targetPage) {
            if (clickSlot(45)) {
                currentPage--;
                actionCooldownTicks = 4;
            }
            return true;
        }
        return false;
    }

    private void clickTargetServer() {
        if (mc.player == null) return;
        String searchName = ("ГРИФ #" + targetServerNumber).toUpperCase(Locale.ROOT);
        for (int i = 0; i < mc.player.containerMenu.slots.size(); i++) {
            Slot slot = mc.player.containerMenu.getSlot(i);
            if (slot.hasItem()) {
                String name = slot.getItem().getHoverName().getString().toUpperCase(Locale.ROOT);
                if (name.contains(searchName)) {
                    if (clickSlot(i)) {
                        actionCooldownTicks = 4;
                    }
                    return;
                }
            }
        }
    }

    private void navigateServerGui() {
        if (mc.player == null) return;
        if (actionCooldownTicks > 0) {
            actionCooldownTicks--;
            return;
        }
        if (serverSelectScreenOpen) {
            if (clickSlot(21)) {
                serverSelectScreenOpen = false;
                currentPage = 0;
                actionCooldownTicks = 4;
            }
            return;
        }
        if (navigateToPage()) return;
        clickTargetServer();
    }
}
