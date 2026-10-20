package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.StringSetting;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.awt.*;

@ModuleMetadata(name = "CoordSender", description = "Отправляет ваши координаты в чат по горячей клавише", category = ModuleCategory.PVP)
public class CoordSenderModule extends ClientModule {

    private static final long SEND_DELAY_MS = 1000L;

    private final StringSetting targetNick = new StringSetting("Target Nick", "LookStar");
    private final ModeSetting sendMode = new ModeSetting("Send To", "Private", "Private", "Global", "Clan Chat", "Clan Coords");
    private final KeyBindSetting sendKey = new KeyBindSetting("Send Key", GLFW.GLFW_KEY_X);

    private long lastSendTime = 0L;

    public CoordSenderModule() {
        addSettings(targetNick, sendMode, sendKey);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (!this.isState()) return;
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (mc.player == null) return;
        LocalPlayer player = mc.player;


        if (mc.screen == null && sendKey.isPressed(mc.getWindow().handle())) {
            if (System.currentTimeMillis() - lastSendTime >= SEND_DELAY_MS) {
                handleSending(player);
                lastSendTime = System.currentTimeMillis();
            }
        }
    }

    private void handleSending(LocalPlayer player) {
        Vec3 pos = player.position();
        int x = (int) pos.x;
        int y = (int) pos.y;
        int z = (int) pos.z;
        String coords = String.format("%d, %d, %d", x, y, z);
        String message = "help : " + coords;
        String nick = targetNick.getText();

        switch (sendMode.getCurrentMode()) {
            case "Private":
                if (nick == null || nick.isEmpty()) {
                    printError();
                    return;
                }
                player.connection.sendCommand("msg " + nick + " " + message);
                printSuccess("ЛС: " + nick);
                break;

            case "Global":
                player.connection.sendChat("!" + message);
                printSuccess("Глобальный чат");
                break;

            case "Clan Chat":
                player.connection.sendCommand("clan chat " + message);
                printSuccess("Клан чат");
                break;

            case "Clan Coords":
                player.connection.sendCommand("clan coords");
                printSuccess("Команду клана");
                break;
        }
    }

    private void printError() {
        mc.gui.getChat().addMessage(ChatTextFormatter.getClientPrefix().append(Component.literal(TranslationManager.translatePresent("lookstar.module.coordsender.error", "Ошибка: Ник не указан!")).withStyle(style -> style.withColor(Color.RED.getRGB()))));
    }

    private void printSuccess(String destination) {
        mc.gui.getChat().addMessage(ChatTextFormatter.getClientPrefix()
                .append(Component.literal(TranslationManager.translateSpaced("lookstar.module.coordsender.sent", "Отправлено в ")).withStyle(style -> style.withColor(Color.WHITE.getRGB())))
                .append(Component.literal(destination).withStyle(style -> style.withColor(new Color(0, 255, 255).getRGB()))));
    }
}