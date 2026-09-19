package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.module.api.ClientModule;

import java.util.List;
import java.util.stream.Collectors;

 
@CommandInfo(name = "toggle", description = "Переключает состояние модуля", syntax = ".toggle <module>")
public class ToggleCommand extends Command {

    @Override
    public void execute(String[] args) {
        if (args.length < 1) {
            error("Использование: " + getSyntax());
            return;
        }

        String moduleName = args[0];

        ClientModule module = LookStarClient.getInstance().getModuleRegistry().getModules().stream()
                .filter(m -> m.getName().replace(" ", "").equalsIgnoreCase(moduleName))
                .findFirst()
                .orElse(null);

        if (module != null) {
            module.toggle();
            sendMessage("Модуль " + module.getName() + " теперь " + (module.isState() ? "§aВключён" : "§cВыключен"));
        } else {
            error("Модуль не найден.");
        }
    }

    @Override
    public List<String> getSuggestions(String[] args) {
        if (args.length <= 1) {
            return LookStarClient.getInstance().getModuleRegistry().getModules().stream()
                    .map(m -> m.getName().replace(" ", ""))
                    .collect(Collectors.toList());
        }
        return List.of();
    }
}
