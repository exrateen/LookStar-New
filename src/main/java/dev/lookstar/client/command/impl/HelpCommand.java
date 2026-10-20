package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.lang.TranslationManager;

 
@CommandInfo(name = "help", description = "Выводит список всех доступных команд", syntax = ",help")
public class HelpCommand extends Command {

    @Override
    protected boolean allowEmptyArgs() {
        return true;
    }

    @Override
    public void execute(String[] args) {

        sendMessage(TranslationManager.translatePresent("lookstar.cmd.help.header", "§7--- §fСписок команд §7---"));

        for (Command cmd : LookStarClient.getInstance().getCommandRegistry().getCommands()) {
            String message = "§b" + ChatTextFormatter.COMMAND_PREFIX + cmd.getName() + " §7- " + cmd.getDesc();
            sendMessage(message);
        }
    }
}