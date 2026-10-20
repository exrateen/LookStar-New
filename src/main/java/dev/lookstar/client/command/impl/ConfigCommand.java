package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.config.ConfigManager;
import dev.lookstar.client.util.lang.TranslationManager;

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
                    error(TranslationManager.translatePresent("lookstar.cmd.config.save_name_needed", "Укажите название для сохранения!"));
                    return;
                }
                String name = args[1];
                configManager.saveConfig(name);
                sendMessage(TranslationManager.format("lookstar.cmd.config.saved", name));
            }
            case "load" -> {
                if (args.length < 2) {
                    error(TranslationManager.translatePresent("lookstar.cmd.config.load_name_needed", "Укажите название конфига!"));
                    return;
                }
                String name = args[1];
                if (!configManager.getAvailableConfigs().contains(name)) {
                    error(TranslationManager.format("lookstar.cmd.config.not_found", name));
                    return;
                }
                configManager.loadConfig(name);
                sendMessage(TranslationManager.format("lookstar.cmd.config.loaded", name));
            }
            case "list" -> {
                List<String> configs = configManager.getAvailableConfigs();
                if (configs.isEmpty()) {
                    sendMessage(TranslationManager.translatePresent("lookstar.cmd.config.list_empty", "§cСписок конфигов пуст."));
                } else {
                    sendMessage(TranslationManager.format("lookstar.cmd.config.list", String.join(", ", configs)));
                }
            }
            case "open" -> {
                configManager.openConfigFolder();
                sendMessage(TranslationManager.translatePresent("lookstar.cmd.config.opened", "§7Папка с конфигами §eоткрыта§7."));
            }
            default -> error(TranslationManager.format("lookstar.cmd.config.unknown_action", getSyntax()));
        }
    }
}
