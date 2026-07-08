package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.irc.IrcManager;
import dev.lookstar.client.module.impl.client.IrcModule;
import dev.lookstar.client.service.ClientUserProfile;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@CommandInfo(
        name = "irc",
        description = "IRC управление",
        syntax = ".irc <message> | .irc status | .irc reconnect"
)
public class IRCCommand extends Command {

    private IrcModule ircModule() {
        return LookStarClient.getInstance()
                .getModuleRegistry()
                .getModule(IrcModule.class);
    }

    private IrcManager ircManager() {
        return LookStarClient.getInstance().getIrcManager();
    }

    @Override
    public void execute(String[] args) {
        if (args.length == 0) {
            error(getSyntax());
            return;
        }

        IrcModule module = ircModule();
        IrcManager manager = ircManager();

        if (module == null || manager == null) {
            error("IRC компоненты не найдены");
            return;
        }

        switch (args[0].toLowerCase()) {
            case "status" -> {
                sendMessage("§bLookStar IRC статус:");
                sendMessage("§7User: §f" + ClientUserProfile.getUsername());
                sendMessage("§7Role: §f" + ClientUserProfile.getUserRole());
                sendMessage("§7Module Enabled: §f" + module.isState());
                sendMessage("§7Service Connected: §f" + manager.isJoined());
            }
            case "reconnect" -> {
                sendMessage("§eПереподключение фонового IRC сервиса...");
                manager.stop();
                manager.start();
            }
            default -> {
                if (!manager.isJoined()) {
                    error("IRC сервис сейчас не подключен");
                    return;
                }

                String msg = String.join(" ", args);
                manager.sendRaw("PRIVMSG #lookstar-dev :" + msg);
                sendMessage("§7[IRC] " + ClientUserProfile.getUsername() + ": " + msg);
            }
        }
    }

    @Override
    public List<String> getSuggestions(String[] args) {
        if (args.length == 1) {
            return Stream.of("status", "reconnect")
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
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
//import dev.lookstar.client.module.impl.client.IrcModule;
//import dev.lookstar.client.service.ClientUserProfile;
//
//import java.util.List;
//import java.util.stream.Collectors;
//import java.util.stream.Stream;
//
//@CommandInfo(
//        name = "irc",
//        description = "IRC управление",
//        syntax = ".irc <message> | .irc status | .irc reconnect"
//)
//public class IRCCommand extends Command {
//
//    private IrcModule irc() {
//        return LookStarClient.getInstance()
//                .getModuleRegistry()
//                .getModule(IrcModule.class);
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
//        IrcModule irc = irc();
//
//        if (irc == null) {
//            error("IRC модуль не найден");
//            return;
//        }
//
//        switch (args[0].toLowerCase()) {
//
//            case "status" -> {
//                sendMessage("§bLookStar IRC статус:");
//                sendMessage("§7User: §f" + ClientUserProfile.getUsername());
//                sendMessage("§7Role: §f" + ClientUserProfile.getUserRole());
//                sendMessage("§7Enabled: §f" + irc.isState());
//                sendMessage("§7Connected: §f" + irc.isJoined());
//            }
//
//            case "reconnect" -> {
//                sendMessage("§eПереподключение IRC модуля...");
//                irc.onDisable();
//                irc.onEnable();
//            }
//
//            default -> {
//                if (!irc.isState()) {
//                    error("IRC выключен");
//                    return;
//                }
//
//                String msg = String.join(" ", args);
//                irc.sendRaw("PRIVMSG #lookstar-dev :" + msg);
//
//                sendMessage("§7[IRC] §8<" + ClientUserProfile.getUsername() + "> §f" + msg);
//            }
//        }
//    }
//
//    @Override
//    public List<String> getSuggestions(String[] args) {
//        if (args.length == 1) {
//            return Stream.of("status", "reconnect")
//                    .filter(s -> s.startsWith(args[0].toLowerCase()))
//                    .collect(Collectors.toList());
//        }
//        return List.of();
//    }
//}
//
////package dev.lookstar.client.command.impl;
////
////import dev.lookstar.client.LookStarClient;
////import dev.lookstar.client.command.api.Command;
////import dev.lookstar.client.command.api.CommandInfo;
////import dev.lookstar.client.module.impl.client.IrcModule;
////import dev.lookstar.client.service.ClientUserProfile;
////
////import java.util.List;
////import java.util.stream.Collectors;
////import java.util.stream.Stream;
////
////@CommandInfo(
////        name = "irc",
////        description = "IRC управление",
////        syntax = ".irc <message> | .irc status | .irc reconnect"
////)
////public class IRCCommand extends Command {
////
////    private IrcModule irc() {
////        return LookStarClient.getInstance()
////                .getModuleRegistry()
////                .getModule(IrcModule.class);
////    }
////
////    @Override
////    public void execute(String[] args) {
////
////        if (args.length == 0) {
////            error(getSyntax());
////            return;
////        }
////
////        IrcModule irc = irc();
////
////        if (irc == null) {
////            error("IRC модуль не найден");
////            return;
////        }
////
////        switch (args[0].toLowerCase()) {
////
////            case "status" -> {
////                sendMessage("§bLookStar IRC статус:");
////                sendMessage("User: " + ClientUserProfile.getUsername());
////                sendMessage("Role: " + ClientUserProfile.getUserRole());
////                sendMessage("Enabled: " + irc.isState());
////                sendMessage("Connected: " + irc.isJoined());
////            }
////
////            case "reconnect" -> {
////                sendMessage("§eПереподключение IRC...");
////                irc.onDisable();
////                irc.onEnable();
////            }
////
////            default -> {
////                if (!irc.isState()) {
////                    error("IRC выключен");
////                    return;
////                }
////
////                String msg = String.join(" ", args);
////
////                irc.sendRaw("PRIVMSG #lookstar-dev :" + msg);
////
////                sendMessage("§7[IRC] §f" + ClientUserProfile.getUsername() + ": " + msg);
////            }
////        }
////    }
////
////    @Override
////    public List<String> getSuggestions(String[] args) {
////        if (args.length == 1) {
////            return Stream.of("status", "reconnect")
////                    .filter(s -> s.startsWith(args[0].toLowerCase()))
////                    .collect(Collectors.toList());
////        }
////        return List.of();
////    }
////}
////
//////package dev.lookstar.client.command.impl;
//////
//////import dev.lookstar.client.LookStarClient;
//////import dev.lookstar.client.command.api.Command;
//////import dev.lookstar.client.command.api.CommandInfo;
//////import dev.lookstar.client.module.impl.client.IrcModule;
//////import dev.lookstar.client.service.ClientUserProfile;
//////
//////import java.util.List;
//////import java.util.stream.Collectors;
//////import java.util.stream.Stream;
//////
//////@CommandInfo(
//////        name = "irc",
//////        description = "IRC управление",
//////        syntax = ".irc <message> | .irc status | .irc reconnect"
//////)
//////public class IRCCommand extends Command {
//////
//////    private IrcModule irc() {
//////        return LookStarClient.getInstance()
//////                .getModuleRegistry()
//////                .getModule(IrcModule.class);
//////    }
//////
//////    @Override
//////    public void execute(String[] args) {
//////
//////        if (args.length == 0) {
//////            error(getSyntax());
//////            return;
//////        }
//////
//////        IrcModule irc = irc();
//////
//////        if (irc == null) {
//////            error("IRC модуль не найден");
//////            return;
//////        }
//////
//////        switch (args[0].toLowerCase()) {
//////
//////            case "status" -> {
//////                sendMessage("§bLookStar IRC статус:");
//////                sendMessage("User: " + ClientUserProfile.getUsername());
//////                sendMessage("Role: " + ClientUserProfile.getUserRole());
//////                sendMessage("Enabled: " + irc.isState());
//////                sendMessage("Connected: " + irc.isJoined());
//////            }
//////
//////            case "reconnect" -> {
//////                sendMessage("§eПереподключение IRC...");
//////                sendMessage("§7User: " + ClientUserProfile.getUsername());
//////
//////                irc.onDisable();
//////                irc.onEnable();
//////            }
//////
//////            default -> {
//////                if (!irc.isState()) {
//////                    error("IRC выключен");
//////                    return;
//////                }
//////
//////                String msg = String.join(" ", args);
//////
//////                irc.sendRaw("PRIVMSG #lookstar-dev :" + msg);
//////
//////                sendMessage("§7[IRC] §8<" +
//////                        ClientUserProfile.getUsername() +
//////                        "> §f" + msg);
//////            }
//////        }
//////    }
//////
//////    @Override
//////    public List<String> getSuggestions(String[] args) {
//////
//////        if (args.length == 1) {
//////            return Stream.of("status", "reconnect")
//////                    .filter(s -> s.startsWith(args[0].toLowerCase()))
//////                    .collect(Collectors.toList());
//////        }
//////
//////        return List.of();
//////    }
//////}