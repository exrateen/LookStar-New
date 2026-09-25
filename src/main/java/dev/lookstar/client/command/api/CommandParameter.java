package dev.lookstar.client.command.api;

import java.util.List;
import java.util.function.Supplier;

/**
 * Автор exrateen
 * Дата создания: 23.09.2026, в 4:08
 */
public class CommandParameter {

    private final Command command;
    private final String name;

    private boolean noUsage;
    private Supplier<List<String>> suggestions;

    public CommandParameter(String name,Command command) {
        this.command = command;
        this.name = name;

        command.registerParameter(this);
    }

    public CommandParameter noUsage() {
        this.noUsage = true;
        return this;
    }

    public CommandParameter suggestions(Supplier<List<String>> suggestions) {
        this.suggestions = suggestions;
        return this;
    }

    public String getName() {
        return name;
    }

    public boolean isNoUsage() {
        return noUsage;
    }

    public List<String> getSuggestions() {
        if (suggestions == null) {
            return List.of();
        }

        List<String> result = suggestions.get();

        return result == null ? List.of() : result;
    }
}

