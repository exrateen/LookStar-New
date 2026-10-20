package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.util.lang.TranslationManager;

import java.util.List;
import java.util.Objects;

@CommandInfo(name = "friend", description = "Управление друзьями", syntax = ".friend add <name> | .friend del <name> | .friend list")
public class FriendCommand extends Command {

    CommandParameter add = new CommandParameter("add",this).suggestions(() -> {
                if (mc.player == null || mc.getConnection() == null) {
                    return List.of();
                }

                String self = selfName();

                return mc.getConnection().getOnlinePlayers().stream()
                        .map(info -> info.getProfile().name())
                        .filter(Objects::nonNull)
                        .map(String::toLowerCase)
                        .filter(name -> !name.equals(self))
                        .toList();
            });

    CommandParameter del = new CommandParameter("del",this).suggestions(() -> LookStarClient.getInstance().getFriendManager().getFriends().stream().toList());
    CommandParameter list = new CommandParameter("list",this);

    private String selfName() {
        try {
            return mc.getUser().getName().toLowerCase();
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public void execute(String[] args) {

        var fm = LookStarClient.getInstance().getFriendManager();

        switch (args[0].toLowerCase()) {

            case "add" -> {
                if (args.length < 2) {
                    error(TranslationManager.format("lookstar.cmd.usage", ".friend add <name>"));
                    return;
                }

                String name = args[1].trim();
                String self = selfName();

                if (self != null && name.equalsIgnoreCase(self)) {
                    error(TranslationManager.translatePresent("lookstar.cmd.friend.self", "§cТы не можешь добавить себя в друзья!"));
                    return;
                }

                if (fm.isFriend(name)) {
                    error(TranslationManager.format("lookstar.cmd.friend.already", name));
                    return;
                }

                fm.addFriend(name);
                sendMessage(TranslationManager.format("lookstar.cmd.friend.added", name));
            }

            case "del" -> {
                if (args.length < 2) {
                    error(TranslationManager.format("lookstar.cmd.usage", ".friend del <name>"));
                    return;
                }

                String name = args[1].trim();

                if (!fm.removeFriend(name)) {
                    error(TranslationManager.format("lookstar.cmd.friend.not_found", name));
                    return;
                }

                sendMessage(TranslationManager.format("lookstar.cmd.friend.removed", name));
            }

            case "list" -> {
                sendMessage(TranslationManager.translatePresent("lookstar.cmd.friend.list_header", "§bДрузья:"));

                if (fm.getFriends().isEmpty()) {
                    sendMessage(TranslationManager.translatePresent("lookstar.cmd.friend.list_empty", "§7(пусто)"));
                    return;
                }

                for (String name : fm.getFriends()) {
                    sendMessage(TranslationManager.format("lookstar.cmd.friend.list_item", name));
                }
            }

            default -> error(getSyntax());
        }
    }
}