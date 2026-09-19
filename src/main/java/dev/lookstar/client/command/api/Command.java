package dev.lookstar.client.command.api;

import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Objects;

public abstract class Command {
    protected static final Minecraft mc = Minecraft.getInstance();
    private final String name;
    private final String desc;
    private final String syntax;

    protected Command() {
        CommandInfo info = this.getClass().getAnnotation(CommandInfo.class);
        Objects.requireNonNull(info, "CommandInfo annotation is missing on " + this.getClass().getSimpleName());
        this.name = info.name();
        this.desc = info.description();
        this.syntax = info.syntax();
    }

    public abstract void execute(String[] args);

    public void error(String message) {
        sendMessage("§c" + message);
    }

    public void sendMessage(String message) {
        mc.gui.getChat().addMessage(ChatTextFormatter.getClientPrefix().append(Component.literal(message)));
    }

    public List<String> getSuggestions(String[] args) {
        return List.of();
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
