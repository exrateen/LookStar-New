package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.config.ConfigManager;

import java.util.List;

 
@CommandInfo(name = "config", description = "Управление конфигурациями клиента", syntax = ".config <save | load | list | open> [name]")
public class ConfigCommand extends Command {
    CommandParameter save = new CommandParameter("save",this);
    CommandParameter load = new CommandParameter("load",this).suggestions(() -> LookStarClient.getInstance().getConfigManager().getAvailableConfigs());
    CommandParameter list = new CommandParameter("list",this);
    CommandParameter open = new CommandParameter("open",this);


    @Override
    public void execute(String[] args) {

        ConfigManager configManager = LookStarClient.getInstance().getConfigManager();
        String action = args[0].toLowerCase();

        switch (action) {
            case "save" -> {
                if (args.length < 2) {
                    error("Укажите название для сохранения!");
                    return;
                }
                String name = args[1];
                configManager.saveConfig(name);
                sendMessage("Конфиг §f" + name + " §7успешно §aсохранен§7.");
            }
            case "load" -> {
                if (args.length < 2) {
                    error("Укажите название конфига!");
                    return;
                }
                String name = args[1];
                if (!configManager.getAvailableConfigs().contains(name)) {
                    error("Конфиг '" + name + "' не найден!");
                    return;
                }
                configManager.loadConfig(name);
                sendMessage("Конфиг §f" + name + " §7успешно §bзагружен§7.");
            }
            case "list" -> {
                List<String> configs = configManager.getAvailableConfigs();
                if (configs.isEmpty()) {
                    sendMessage("§cСписок конфигов пуст.");
                } else {
                    sendMessage("Доступные конфиги: §f" + String.join(", ", configs));
                }
            }
            case "open" -> {
                configManager.openConfigFolder();
                sendMessage("§7Папка с конфигами §eоткрыта§7.");
            }
            default -> error("Неизвестное действие. Использование: " + getSyntax());
        }
    }
}
