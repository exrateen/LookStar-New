package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.irc.IrcManager;
import dev.lookstar.client.module.impl.client.IrcModule;
import dev.lookstar.client.service.ClientUserProfile;
import dev.lookstar.client.util.lang.TranslationManager;

@CommandInfo(name = "irc", description = "IRC управление", syntax = ",irc <message> | ,irc status | ,irc reconnect")
public class IRCCommand extends Command {

    CommandParameter status = new CommandParameter("status",this);
    CommandParameter reconnect = new CommandParameter("reconnect",this);

    private IrcModule ircModule() {
        return LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
    }

    private IrcManager ircManager() {
        return LookStarClient.getInstance().getIrcManager();
    }

    @Override
    public void execute(String[] args) {

        IrcModule module = ircModule();
        IrcManager manager = ircManager();

        if (module == null || manager == null) {
            error(TranslationManager.translatePresent("lookstar.cmd.irc.not_found", "IRC компоненты не найдены"));
            return;
        }

        switch (args[0].toLowerCase()) {

            case "status" -> {
                sendMessage(TranslationManager.translatePresent("lookstar.cmd.irc.status_header", "§bLookStar IRC статус:"));
                sendMessage(String.format("§7User: §f%s", ClientUserProfile.getUsername()));
                sendMessage(String.format("§7Role: §f%s", ClientUserProfile.getUserRole()));
                sendMessage(String.format("§7Module Enabled: §f%s", module.isState()));
                sendMessage(String.format("§7Service Connected: §f%s", manager.isJoined()));
            }

            case "reconnect" -> {
                sendMessage(TranslationManager.translatePresent("lookstar.cmd.irc.reconnect", "§eПереподключение фонового IRC сервиса..."));
                manager.stop();
                manager.start();
            }

            default -> {
                String text = String.join(" ", args);

                long cdMs = (long) (module.cd.getValue() * 1000L);
                long wait = manager.sendChannelMessageWithCooldown(text, cdMs);

                if (wait > 0) {
                    long secs = Math.max(1L, (wait + 999L) / 1000L);
                    sendMessage(TranslationManager.format("lookstar.cmd.irc.cooldown", secs));
                    return;
                }

                sendMessage(String.format("§7[IRC] %s: %s", ClientUserProfile.getUsername(), text));

                if (!manager.isJoined()) {
                    sendMessage(TranslationManager.translatePresent("lookstar.cmd.irc.not_joined", "§eIRC ещё не подключён — сообщение отправится автоматически после подключения."));
                }
            }
        }
    }
}