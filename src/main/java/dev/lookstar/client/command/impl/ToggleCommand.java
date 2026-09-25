package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.module.api.ClientModule;

@CommandInfo(name = "toggle", description = "Переключает состояние модуля", syntax = ".toggle <module>")
public class ToggleCommand extends Command {

    CommandParameter module = new CommandParameter("module",this).suggestions(() -> LookStarClient.getInstance().getModuleRegistry().getModules().stream().map(m -> m.getName().replace(" ", "")).toList());

    @Override
    public void execute(String[] args) {

        String moduleName = args[0];

        ClientModule module = LookStarClient.getInstance().getModuleRegistry().getModules().stream().filter(m -> m.getName().replace(" ", "").equalsIgnoreCase(moduleName)).findFirst().orElse(null);

        if (module != null) {
            module.toggle();


            sendMessage(String.format("Модуль %s теперь %s", module.getName(), module.isState() ? "§aВключён" : "§cВыключен"));
        } else {
            error("Модуль не найден.");
        }
    }
}