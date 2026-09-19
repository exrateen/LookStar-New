package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.irc.IrcManager;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;

@ModuleMetadata(
        name = "IRC",
        description = "Отображение IRC чата разработчиков",
        category = ModuleCategory.CLIENT
)
public class IrcModule extends ClientModule {


    @Override
    public void onEnable() {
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

        manager.sendChannelMessage(text);
        manager.printChat(manager.getNick(), text);
        if (!manager.isJoined()) {
            manager.printSystem("IRC ещё не подключён — сообщение отправится автоматически после подключения.");
        }
    }
}