package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.StringSetting;

@ModuleMetadata(name = "MessageAppend", description = "Добавляет текст в конец сообщения", category = ModuleCategory.UTILITIES)
public class MessageAppendModule extends ClientModule {

    public final StringSetting suffix = new StringSetting("Текст", " | LookStar Client") {
        @Override
        public String getText() {
            return super.getText();
        }
    };

    private String skip;

    public MessageAppendModule() {
        addSettings(suffix);
    }

    @SubscribeEvent
    public void onChatSend(ChatSendEvent e) {
        if (e.isCmd()) return;
        if (mc.player == null) return;

        String message = e.getMessage();
        if (message.equals(skip)) return;

        String append = suffix.getText();
        if (append.isEmpty()) return;
        String processedMessage = message;
        if (!append.startsWith(" ") && !message.endsWith(" ")) {
            processedMessage = message + " ";
        }
        skip = processedMessage + append;
        mc.player.connection.sendChat(processedMessage + append);
        e.cancel();
    }
}