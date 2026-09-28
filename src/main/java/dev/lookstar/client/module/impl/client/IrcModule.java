package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.irc.IrcManager;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;

@ModuleMetadata(name = "IRC", description = "Отображение IRC чата разработчиков", category = ModuleCategory.CLIENT)
public class IrcModule extends ClientModule {

    public final NumberSetting cd = new NumberSetting("Кд отправки (сек)", 0.1, 1.5, 10.0);

    public IrcModule() {
        addSettings(cd);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        IrcManager manager = LookStarClient.getInstance().getIrcManager();
        if (manager.isJoined()) {
            manager.printSystem("Отображение IRC чата включено.");
        } else {
            manager.printSystem("IRC чат активен, ожидание фонового подключения к серверу...");
        }
    }

    @Override
    public void onDisable() {
        LookStarClient.getInstance().getIrcManager().printSystem("Отображение IRC чата выключено.");
        super.onDisable();
    }

    @SubscribeEvent
    public void onChat(ChatSendEvent e) {
        String msg = e.getMessage();
        if (msg == null || !msg.startsWith(".irc ")) return;

        e.cancel();

        IrcManager manager = LookStarClient.getInstance().getIrcManager();
        if (manager == null) return;

        String text = msg.substring(5).trim();
        if (text.isEmpty()) return;

        long wait = manager.sendChannelMessageWithCooldown(text, (long) (cd.getValue() * 1000L));
        if (wait > 0) {
            long secs = Math.max(1L, (wait + 999L) / 1000L);
            manager.printSystem("IRC: слишком часто, подожди ещё " + secs + " сек.");
            return;
        }

        manager.printChat(manager.getNick(), text);
        if (!manager.isJoined()) {
            manager.printSystem("IRC ещё не подключён — сообщение отправится автоматически после подключения.");
        }
    }
}