package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.util.lang.TranslationManager;

@CommandInfo(name = "toggle", description = "Переключает состояние модуля", syntax = ".toggle <module>")
public class ToggleCommand extends Command {

    CommandParameter module = new CommandParameter("module",this).suggestions(() -> LookStarClient.getInstance().getModuleRegistry().getModules().stream().map(m -> m.getName().replace(" ", "")).toList());

    @Override
    public void execute(String[] args) {

        String moduleName = args[0];

        ClientModule module = LookStarClient.getInstance().getModuleRegistry().getModules().stream().filter(m -> m.getName().replace(" ", "").equalsIgnoreCase(moduleName)).findFirst().orElse(null);

        if (module != null) {
            module.toggle();


            sendMessage(TranslationManager.format("lookstar.cmd.toggle.state", module.getName(),
                    module.isState()
                            ? TranslationManager.translatePresent("lookstar.cmd.toggle.on", "§aВключён")
                            : TranslationManager.translatePresent("lookstar.cmd.toggle.off", "§cВыключен")));
        } else {
            error(TranslationManager.translatePresent("lookstar.cmd.toggle.not_found", "Модуль не найден."));
        }
    }
}