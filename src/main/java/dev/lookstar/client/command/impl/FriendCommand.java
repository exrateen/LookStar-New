package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import net.minecraft.client.Minecraft;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandInfo(
        name = "friend",
        description = "Управление друзьями",
        syntax = ".friend add <name> | .friend del <name> | .friend list"
)
public class FriendCommand extends Command {

    private final Minecraft mc = Minecraft.getInstance();

    // ✅ FIX: NameProtect-safe username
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

        if (args.length == 0) {
            error(getSyntax());
            return;
        }

        var fm = LookStarClient.getInstance().getFriendManager();

        switch (args[0].toLowerCase()) {

            case "add" -> {
                if (args.length < 2) {
                    error("Использование: .friend add <name>");
                    return;
                }

                String name = normalize(args[1]);
                String self = selfName();

                // ❌ защита от себя (NameProtect safe)
                if (self != null && self.equals(name)) {
                    error("§cТы не можешь добавить себя в друзья!");
                    return;
                }

                fm.addFriend(name);
                sendMessage("Добавлен в друзья: §b" + name);
            }

            case "del", "remove" -> {
                if (args.length < 2) {
                    error("Использование: .friend del <name>");
                    return;
                }

                String name = normalize(args[1]);

                boolean removed = fm.removeFriend(name);

                if (!removed) {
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

                for (String f : fm.getFriends()) {
                    sendMessage("§7- §f" + f);
                }
            }

            default -> error(getSyntax());
        }
    }

    @Override
    public List<String> getSuggestions(String[] args) {

        // /friend <action>
        if (args.length == 1) {
            return Stream.of("add", "del", "list")
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }

        // ADD → players list
        if (args.length == 2 && args[0].equalsIgnoreCase("add")) {

            if (mc.player == null || mc.getConnection() == null) {
                return List.of();
            }

            String self = selfName();

            return mc.getConnection().getOnlinePlayers().stream()
                    .map(info -> info.getProfile().name())
                    .filter(Objects::nonNull)
                    .map(String::toLowerCase)
                    .filter(name -> !name.equals(self)) // ❌ no self
                    .filter(name -> name.startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        // DEL → friends list
        if (args.length == 2 && (args[0].equalsIgnoreCase("del") || args[0].equalsIgnoreCase("remove"))) {

            return LookStarClient.getInstance()
                    .getFriendManager()
                    .getFriends()
                    .stream()
                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                    .collect(Collectors.toList());
        }

        return List.of();
    }
}

//package dev.lookstar.client.command.impl;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.command.api.Command;
//import dev.lookstar.client.command.api.CommandInfo;
//import net.minecraft.client.Minecraft;
//
//import java.util.List;
//import java.util.Objects;
//import java.util.stream.Collectors;
//import java.util.stream.Stream;
//
//@CommandInfo(
//        name = "friend",
//        description = "Управление друзьями",
//        syntax = ".friend add <name> | .friend del <name> | .friend list"
//)
//public class FriendCommand extends Command {
//
//    private String selfName() {
//        return mc.getUser().getName().toLowerCase();
//    }
//
//    private String normalize(String name) {
//        return name == null ? null : name.toLowerCase().trim();
//    }
//
//    @Override
//    public void execute(String[] args) {
//
//        if (args.length == 0) {
//            error(getSyntax());
//            return;
//        }
//
//        var fm = LookStarClient.getInstance().getFriendManager();
//
//        switch (args[0].toLowerCase()) {
//
//            case "add" -> {
//                if (args.length < 2) {
//                    error("Использование: .friend add <name>");
//                    return;
//                }
//
//                String name = normalize(args[1]);
//                String self = selfName();
//
//                // ❌ защита от себя
//                if (self != null && self.equals(name)) {
//                    error("§cТы не можешь добавить себя в друзья!");
//                    return;
//                }
//
//                fm.addFriend(name);
//                sendMessage("Добавлен в друзья: §b" + name);
//            }
//
//            case "del", "remove" -> {
//                if (args.length < 2) {
//                    error("Использование: .friend del <name>");
//                    return;
//                }
//
//                String name = normalize(args[1]);
//
//                boolean removed = fm.removeFriend(name);
//
//                if (!removed) {
//                    error("§cНик §f" + name + " §cне найден в списке друзей!");
//                    return;
//                }
//
//                sendMessage("Удалён из друзей: §c" + name);
//            }
//
//            case "list" -> {
//                sendMessage("§bДрузья:");
//
//                if (fm.getFriends().isEmpty()) {
//                    sendMessage("§7(пусто)");
//                    return;
//                }
//
//                for (String f : fm.getFriends()) {
//                    sendMessage("§7- §f" + f);
//                }
//            }
//
//            default -> error(getSyntax());
//        }
//    }
//
//    @Override
//    public List<String> getSuggestions(String[] args) {
//
//        if (args.length == 1) {
//            return Stream.of("add", "del", "list")
//                    .filter(s -> s.startsWith(args[0].toLowerCase()))
//                    .collect(Collectors.toList());
//        }
//
//        // ADD → все игроки
//        if (args.length == 2 && args[0].equalsIgnoreCase("add")) {
//
//            if (mc.player == null || mc.getConnection() == null) {
//                return List.of();
//            }
//
//            String self = selfName();
//
//            return mc.getConnection().getOnlinePlayers().stream()
//                    .map(info -> info.getProfile().name())
//                    .filter(Objects::nonNull)
//                    .map(String::toLowerCase)
//                    .filter(name -> !name.equals(self)) // ❌ не показываем себя
//                    .filter(name -> name.startsWith(args[1].toLowerCase()))
//                    .collect(Collectors.toList());
//        }
//
//        // DEL → только друзья
//        if (args.length == 2 && (args[0].equalsIgnoreCase("del") || args[0].equalsIgnoreCase("remove"))) {
//
//            return LookStarClient.getInstance()
//                    .getFriendManager()
//                    .getFriends()
//                    .stream()
//                    .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
//                    .collect(Collectors.toList());
//        }
//
//        return List.of();
//    }
//
//}