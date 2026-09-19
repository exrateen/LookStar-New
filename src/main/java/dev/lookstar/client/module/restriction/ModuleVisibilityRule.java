package dev.lookstar.client.module.restriction;

import dev.lookstar.client.util.server.ServerMatcher;

import java.util.Arrays;
import java.util.List;

 
public class ModuleVisibilityRule {
    private final List<String> servers;
    private final boolean global;

    public ModuleVisibilityRule() {
        this.global = true;
        this.servers = null;
    }

    public ModuleVisibilityRule(String... servers) {
        this.global = false;
        this.servers = Arrays.asList(servers);
    }

    public boolean isVisible() {
        if (global) return false;

        String currentIp = ServerMatcher.getCurrentServerIP();
        if (currentIp.equalsIgnoreCase("Singleplayer")) return false;

        boolean isForbidden = servers.stream()
                .filter(s -> s.startsWith("!"))
                .anyMatch(s -> currentIp.contains(s.substring(1)));

        if (isForbidden) return true;

        boolean hasWhitelist = servers.stream().anyMatch(s -> !s.startsWith("!"));
        if (!hasWhitelist) return false;

        return servers.stream()
                .filter(s -> !s.startsWith("!"))
                .noneMatch(currentIp::contains);
    }
}
