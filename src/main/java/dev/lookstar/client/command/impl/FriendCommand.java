package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;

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

    private String normalize(String name) {
        return name == null ? null : name.toLowerCase().trim();
    }

    @Override
    public void execute(String[] args) {

        var fm = LookStarClient.getInstance().getFriendManager();

        switch (args[0].toLowerCase()) {

            case "add" -> {
                if (args.length < 2) {
                    error("Использование: .friend add <name>");
                    return;
                }

                String name = normalize(args[1]);
                String self = selfName();

                if (self != null && self.equals(name)) {
                    error("§cТы не можешь добавить себя в друзья!");
                    return;
                }

                if (fm.getFriends().stream()
                        .anyMatch(friend -> friend.equalsIgnoreCase(name))) {
                    error("§e" + name + " §7уже находится в списке друзей!");
                    return;
                }

                fm.addFriend(name);
                sendMessage("Добавлен в друзья: §b" + name);
            }

            case "del" -> {
                if (args.length < 2) {
                    error("Использование: .friend del <name>");
                    return;
                }

                String name = normalize(args[1]);

                if (!fm.removeFriend(name)) {
                    error("§cНик §f" + name + " §cне найден в списке друзей!");
                    return;
                }

                sendMessage("Удалён из друзей: §c" + name);
            }

            case "list" -> {
                sendMessage("§bДрузья:");

                if (fm.getFriends().isEmpty()) {
                    sendMessage("§7(пусто)");
                    return;
                }

                for (String name : fm.getFriends()) {
                    sendMessage("§7- §f" + name);
                }
            }

            default -> error(getSyntax());
        }
    }
}