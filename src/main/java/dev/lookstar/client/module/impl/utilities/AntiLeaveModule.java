package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.service.CombatStateService;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

@ModuleMetadata(name = "AntiLeave", description = "Просит подтверждение выхода во время режима боя", category = ModuleCategory.UTILITIES)
public class AntiLeaveModule extends ClientModule {

    private static final List<String> GUARDED_COMMANDS = List.of("hub", "lobby", "an");
    private boolean bypassGuard = false;

    @SubscribeEvent
    public void onChatSend(ChatSendEvent event) {
        if (!event.isCmd()) {
            return;
        }

        String command = normalizeCommand(event.getMessage());
        if (!isGuardedCommand(command) || !shouldPrompt()) {
            return;
        }
        showConfirmation(mc, () -> {
            if (mc.player != null) {
                mc.player.connection.sendCommand(command);
            }
        });
        event.cancel();
    }

    public boolean shouldPrompt() {
        if (!this.isState() || this.bypassGuard) {
            return false;
        }
        return CombatStateService.INSTANCE.isInPvp();
    }

    public boolean isGuardedCommand(String message) {
        if (message == null || message.isEmpty()) return false;

        String command = message.trim().toLowerCase(Locale.ROOT);
        if (command.startsWith("/")) command = command.substring(1);
        if (command.startsWith(ChatTextFormatter.COMMAND_PREFIX))
            command = command.substring(ChatTextFormatter.COMMAND_PREFIX.length());

        String firstWord = command.split(" ")[0];
        return GUARDED_COMMANDS.contains(firstWord);
    }

    public void showConfirmation(Minecraft client, Runnable confirmedAction) {
        if (client == null) return;

        ConfirmScreen confirmScreen = new ConfirmScreen(result -> {
            if (result) {
                this.bypassGuard = true;
                confirmedAction.run();
                this.bypassGuard = false;
            } else {
                client.setScreen(null);
            }
        },
                Component.literal("§c§lВНИМАНИЕ! §r§7(CombatLeaveGuardModule)"),
                Component.literal("§fВы находитесь в §cрежиме боя§f.\n§7Использование команд или выход может привести к потере вещей.\n\n§fВы уверены?"),
                Component.translatable("gui.yes"),
                Component.translatable("gui.no"));

        client.setScreen(confirmScreen);
    }

    private String normalizeCommand(String message) {
        if (message == null) {
            return "";
        }

        String command = message.trim();
        if (command.startsWith(ChatTextFormatter.COMMAND_PREFIX)) {
            command = command.substring(ChatTextFormatter.COMMAND_PREFIX.length());
        }
        if (command.startsWith("/")) {
            command = command.substring(1);
        }

        return command;
    }
}
