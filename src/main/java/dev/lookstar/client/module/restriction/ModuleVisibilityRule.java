package dev.lookstar.client.module.restriction;

import dev.lookstar.client.util.server.ServerMatcher;

import java.util.Arrays;
import java.util.List;

public class ModuleVisibilityRule {

    public enum Group {
        MAIN("funtime", "space-times", "skytime", "gulpvp","funmoon","funtrainer","funsky","spookytime"),
        MAIN_FUNSKY("funtime", "space-times", "skytime", "funsky","funtrainer", "gulpvp","funmoon"),
        MAIN_NO_SPACE_TIMES("funtime", "skytime", "gulpvp","funmoon","funtrainer","funsky","spookytime"),
        SHIFT_TAP("space-times", "funtime", "skytime", "funsky","funtrainer","raidcube", "gulpvp","funmoon","funsky","spookytime"),

        TRAJECTORY("space-times", "funtime","funsky","funtrainer","funmoon","fillcube","spookytime"),
        CORE_FUN("funtime", "funsky", "holytime", "space-times", "spookytime", "fillcube", "skytime"),
        ORE_FUN("oremine", "funtime","fillcube", "funsky","holytime", "skytime", "space-times", "spookytime"),
        REALLY_WORLD("reallyworld"),
        HOLY_WORLD("holyworld"),
        BLOCK_ARESMINE("!aresmine"),
        BLOCK_ASTRUM_ATLANTIS("!astrummc", "!astrums", "!atlantis");

        private static final String[] COMMON = {"singleplayer", "Unknown", "thunderhack", "mioclient"};

        private final String[] servers;

        Group(String... servers) {
            this.servers = servers;
        }
        public String[] servers() {
            return servers.clone();
        }

        public ModuleVisibilityRule rule() {
            if (servers.length > 0 && servers[0].startsWith("!")) {
                return new ModuleVisibilityRule(servers());
            }
            String[] all = new String[COMMON.length + servers.length];
            System.arraycopy(COMMON, 0, all, 0, COMMON.length);
            System.arraycopy(servers, 0, all, COMMON.length, servers.length);
            return new ModuleVisibilityRule(all);
        }
    }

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