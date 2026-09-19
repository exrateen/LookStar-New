package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.util.chat.ChatTextFormatter;

import java.util.HashMap;
import java.util.Map;

@ModuleMetadata(name = "CommandFix", description = "Заменяет русские символы на английские в командах", category = ModuleCategory.UTILITIES)
public class CommandFixModule extends ClientModule {

    private static final Map<Character, Character> CYRILLIC_TO_LATIN = new HashMap<>();

    static {
        CYRILLIC_TO_LATIN.put('й', 'q');
        CYRILLIC_TO_LATIN.put('ц', 'w');
        CYRILLIC_TO_LATIN.put('у', 'e');
        CYRILLIC_TO_LATIN.put('к', 'r');
        CYRILLIC_TO_LATIN.put('е', 't');
        CYRILLIC_TO_LATIN.put('н', 'y');
        CYRILLIC_TO_LATIN.put('г', 'u');
        CYRILLIC_TO_LATIN.put('ш', 'i');
        CYRILLIC_TO_LATIN.put('щ', 'o');
        CYRILLIC_TO_LATIN.put('з', 'p');
        CYRILLIC_TO_LATIN.put('ф', 'a');
        CYRILLIC_TO_LATIN.put('ы', 's');
        CYRILLIC_TO_LATIN.put('в', 'd');
        CYRILLIC_TO_LATIN.put('а', 'f');
        CYRILLIC_TO_LATIN.put('п', 'g');
        CYRILLIC_TO_LATIN.put('р', 'h');
        CYRILLIC_TO_LATIN.put('о', 'j');
        CYRILLIC_TO_LATIN.put('л', 'k');
        CYRILLIC_TO_LATIN.put('д', 'l');
        CYRILLIC_TO_LATIN.put('я', 'z');
        CYRILLIC_TO_LATIN.put('ч', 'x');
        CYRILLIC_TO_LATIN.put('с', 'c');
        CYRILLIC_TO_LATIN.put('м', 'v');
        CYRILLIC_TO_LATIN.put('и', 'b');
        CYRILLIC_TO_LATIN.put('т', 'n');
        CYRILLIC_TO_LATIN.put('ь', 'm');
        CYRILLIC_TO_LATIN.put(',', ',');
        CYRILLIC_TO_LATIN.put('.', '.');
        CYRILLIC_TO_LATIN.put('Й', 'Q');
        CYRILLIC_TO_LATIN.put('Ц', 'W');
        CYRILLIC_TO_LATIN.put('У', 'E');
        CYRILLIC_TO_LATIN.put('К', 'R');
        CYRILLIC_TO_LATIN.put('Е', 'T');
        CYRILLIC_TO_LATIN.put('Н', 'Y');
        CYRILLIC_TO_LATIN.put('Г', 'U');
        CYRILLIC_TO_LATIN.put('Ш', 'I');
        CYRILLIC_TO_LATIN.put('Щ', 'O');
        CYRILLIC_TO_LATIN.put('З', 'P');
        CYRILLIC_TO_LATIN.put('Ф', 'A');
        CYRILLIC_TO_LATIN.put('Ы', 'S');
        CYRILLIC_TO_LATIN.put('В', 'D');
        CYRILLIC_TO_LATIN.put('А', 'F');
        CYRILLIC_TO_LATIN.put('П', 'G');
        CYRILLIC_TO_LATIN.put('Р', 'H');
        CYRILLIC_TO_LATIN.put('О', 'J');
        CYRILLIC_TO_LATIN.put('Л', 'K');
        CYRILLIC_TO_LATIN.put('Д', 'L');
        CYRILLIC_TO_LATIN.put('Я', 'Z');
        CYRILLIC_TO_LATIN.put('Ч', 'X');
        CYRILLIC_TO_LATIN.put('С', 'C');
        CYRILLIC_TO_LATIN.put('М', 'V');
        CYRILLIC_TO_LATIN.put('И', 'B');
        CYRILLIC_TO_LATIN.put('Т', 'N');
        CYRILLIC_TO_LATIN.put('Ь', 'M');
    }

    private boolean fixing;
    private boolean clanMode;

    @SubscribeEvent
    public void onChatSend(ChatSendEvent event) {
        if (!this.isState() || fixing) return;
        if (mc.player == null) return;

        if (!event.isCmd()) return;

        String message = event.getMessage();

        String raw = message.startsWith(ChatTextFormatter.COMMAND_PREFIX)
            ? message.substring(ChatTextFormatter.COMMAND_PREFIX.length())
            : message;

        if (raw.startsWith("clan") && (raw.equals("clan") || raw.startsWith("clan "))) {
            clanMode = true;
            return;
        }

        if (clanMode) {
            if (!raw.startsWith("clan")) {
                clanMode = false;
            } else {
                return;
            }
        }

        if (raw.equals("msg") || raw.startsWith("msg ")) return;
        if (raw.equals("m") || raw.startsWith("m ")) return;
        if (raw.equals("r") || raw.startsWith("r ")) return;

        if (message.contains("search")) return;

        String fixed = fixCommand(message);
        if (!fixed.equals(message)) {
            fixing = true;
            event.cancel();
            String cmd = fixed.startsWith(ChatTextFormatter.COMMAND_PREFIX)
                ? fixed.substring(ChatTextFormatter.COMMAND_PREFIX.length())
                : fixed;
            mc.player.connection.sendCommand(cmd);
            fixing = false;
        }
    }

    private String fixCommand(String text) {
        StringBuilder sb = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            Character replacement = CYRILLIC_TO_LATIN.get(c);
            sb.append(replacement != null ? replacement : c);
        }
        return sb.toString();
    }
}
