package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.util.chat.ChatTextFormatter;

 
@CommandInfo(name = "help", description = "Выводит список всех доступных команд", syntax = ".help")
public class HelpCommand extends Command {

    @Override
    public void execute(String[] args) {

        sendMessage("§7--- §fСписок команд §7---");


        for (Command cmd : LookStarClient.getInstance().getCommandRegistry().getCommands()) {
            String message = "§b" + getPrefix() + cmd.getName() + " §7- " + cmd.getDesc();
            sendMessage(message);
        }
    }


    private String getPrefix() {
        return ChatTextFormatter.COMMAND_PREFIX;
    }
}