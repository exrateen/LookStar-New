package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.QuitWorldEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.service.CombatStateService;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.lang.TranslationManager;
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
        if (!isGuardedCommand(command) || shouldPrompt()) {
            return;
        }

        event.cancel();
        showConfirmation(() -> {
            if (mc.player != null) {
                mc.player.connection.sendCommand(command);
            }
        });
    }

    @SubscribeEvent
    public void onQuitWorld(QuitWorldEvent event) {
        if (shouldPrompt()) {
            return;
        }
        event.cancel();
        showConfirmation(() -> mc.disconnectFromWorld(event.getReason()));
    }

    public boolean shouldPrompt() {
        return !this.isState() || this.bypassGuard || !CombatStateService.INSTANCE.isInPvp();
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

    public void showConfirmation(Runnable confirmedAction) {

        ConfirmScreen confirmScreen = new ConfirmScreen(result -> {
            mc.setScreen(null);
            if (result) {
                this.bypassGuard = true;
                try {
                    confirmedAction.run();
                } finally {
                    this.bypassGuard = false;
                }
            }
        },
                Component.literal("§c§l" + TranslationManager.translatePresent("lookstar.module.antileave.warning", "ВНИМАНИЕ!") + " §r§7(AntiLeave)"),
                Component.literal(String.format(TranslationManager.translatePresent("lookstar.module.antileave.confirm",
                        "§fВы находитесь в §cрежиме боя§f.\n§7Использование команд или выход может привести к потере вещей.\n\n§fВы уверены?"))),
                Component.translatable("gui.yes"),
                Component.translatable("gui.no"));

        mc.setScreen(confirmScreen);
    }

    private String normalizeCommand(String message) {
        if (message == null) {
            return "";
        }

        String command = message.trim();

        if (command.startsWith("/")) {
            command = command.substring(1);
        }

        if (command.startsWith(ChatTextFormatter.COMMAND_PREFIX)) {
            command = command.substring(ChatTextFormatter.COMMAND_PREFIX.length());
        }

        return command.trim();
    }
}
