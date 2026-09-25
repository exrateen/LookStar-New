package dev.lookstar.client.command;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.runtime.AnnotatedComponentLoader;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

public class CommandRegistry {
    private static final String COMMAND_PACKAGE = "dev.lookstar.client.command.impl";
    private final List<Command> commands;

    public CommandRegistry() {
        commands = AnnotatedComponentLoader.loadAnnotatedInstances(LookStarClient.MOD_ID, COMMAND_PACKAGE, CommandInfo.class, Command.class, Comparator.comparing(Command::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(command -> command.getClass().getName()), Command::getName, "commands");
        LookStarClient.LOGGER.info("Auto-discovered {} LookStar commands", commands.size());
    }

    public Command getCommandByName(String name) {
        return commands.stream().filter(c -> c.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public boolean handleCommand(String message) {
        if (!message.startsWith(ChatTextFormatter.COMMAND_PREFIX)) return false;
        String input = message.substring(ChatTextFormatter.COMMAND_PREFIX.length());
        if (input.isEmpty()) return false;
        String[] split = input.split(" ");
        String commandName = split[0];
        String[] args = Arrays.copyOfRange(split, 1, split.length);
        Command command = getCommandByName(commandName);
        if (command != null) {
            try {
                command.executeCommand(args);
            } catch (Exception e) {
                command.error("Использование: " + command.getSyntax());
            }
            return true;
        }
//        if (command != null) {
//            try {
//                command.execute(args);
//            } catch (Exception e) {
//                command.error("Использование: " + command.getSyntax());
//            }
//            return true;
//        }
        return false;
    }

    public List<String> getCommandSuggestions() {
        return commands.stream().map(cmd -> ChatTextFormatter.COMMAND_PREFIX + cmd.getName()).toList();
    }

    public List<Command> getCommands() {
        return this.commands;
    }
}
