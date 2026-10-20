package dev.lookstar.client.command.api;

import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public abstract class Command {

    protected static final Minecraft mc = Minecraft.getInstance();

    private final String name;
    private final String desc;
    private final String syntax;

    private final List<CommandParameter> parameters = new ArrayList<>();

    protected Command() {
        CommandInfo info = this.getClass().getAnnotation(CommandInfo.class);
        Objects.requireNonNull(info, "CommandInfo annotation is missing on " + this.getClass().getSimpleName());

        this.name = info.name();
        this.desc = info.description();
        this.syntax = info.syntax();
    }

    public void executeCommand(String[] args) {
        if (args.length == 0 && !allowEmptyArgs()) {
            error(TranslationManager.format("lookstar.cmd.usage", getSyntax()));
            return;
        }

        execute(args);
    }

    protected boolean allowEmptyArgs() {
        return false;
    }

    public abstract void execute(String[] args);

    public void registerParameter(CommandParameter parameter) {
        if (!parameters.contains(parameter)) {
            parameters.add(parameter);
        }
    }


    public List<CommandParameter> getParameters() {
        return parameters;
    }

    public List<String> getSuggestions(String[] args) {

        if (args.length == 0) {
            return List.of();
        }

        if (args.length == 1) {

            String input = args[0].toLowerCase();

            return parameters.stream()
                    .map(CommandParameter::getName)
                    .filter(parameter -> parameter.toLowerCase().startsWith(input))
                    .collect(Collectors.toList());
        }

        CommandParameter parameter = parameters.stream()
                .filter(p -> p.getName().equalsIgnoreCase(args[0]))
                .findFirst()
                .orElse(null);

        if (parameter == null) {
            return List.of();
        }

        List<String> suggestions = parameter.getSuggestions();

        if (suggestions.isEmpty()) {
            return List.of();
        }

        String input = args[args.length - 1].toLowerCase();

        return suggestions.stream()
                .filter(Objects::nonNull)
                .filter(value -> value.toLowerCase().startsWith(input))
                .collect(Collectors.toList());
    }

    public void error(String message) {
        sendMessage("§c" + message);
    }

    public void sendMessage(String message) {
        mc.gui.getChat().addMessage(
                ChatTextFormatter.getClientPrefix()
                        .append(Component.literal(message))
        );
    }

    public String getName() {
        return this.name;
    }

    public String getDesc() {
        return this.desc;
    }

    public String getSyntax() {
        return this.syntax;
    }
}
