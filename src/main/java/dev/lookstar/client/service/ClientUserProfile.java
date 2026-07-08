package dev.lookstar.client.service;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.impl.utilities.StreamerModeModule;
import net.minecraft.client.Minecraft;

import java.util.Locale;
import java.util.Set;


public final class ClientUserProfile {
    private static final Minecraft mc = Minecraft.getInstance();

    private static final Set<String> DEVELOPERS = Set.of(
            "exrateen",
            "sequwi"
    );

    private static final Set<String> TESTERS = Set.of(
            "medury1337",
            "_ston_island_",
            "xdeadforkloun99",
            "bez_kakashak",
            "dinar5let"
    );


    private static final Set<String> FRIENDS = Set.of(
            "karlova",
            "nxt8kabaner",
            "nestych",
            "troll52",
            "paychek"
    );

    private static final String UNKNOWN_USER = "Unknown";
    private static final String DEVELOPER_ROLE = "Developer";
    private static final String TESTER_ROLE = "Tester";
    private static final String FRIEND_ROLE = "Friend";
    private static final String USER_ROLE = "User";
    private static final String BUILD_DATE = "01.07.2026";
//    private static final String BUILD_DATE = "01.07.2026";
    private static final String CLIENT_NAME = "LookStar Visuals";

    private ClientUserProfile() {
    }

    public static String getUsername() {
        String realName = mc.getUser().getName();

        StreamerModeModule mask = LookStarClient.getInstance().getModuleRegistry().getModule(StreamerModeModule.class);
        if (mask != null && mask.isState()) {
            return mask.replacement.getText();
        }

        if (realName.isBlank()) {
            return UNKNOWN_USER;
        }

        return realName;
    }

    private static String getRealSessionName() {
        String name = mc.getUser().getName();
        return name.isBlank() ? UNKNOWN_USER : name.toLowerCase(Locale.ROOT);
    }

    public static String getUserRole() {
        if (isDeveloper()) {
            return DEVELOPER_ROLE;
        } else if (isTester()) {
            return TESTER_ROLE;
        } else if (isFriend()) {
            return FRIEND_ROLE;
        } else {
            return USER_ROLE;
        }
    }

    public static boolean isDeveloper() {
        String sessionName = getRealSessionName();
        if (UNKNOWN_USER.equals(sessionName)) {
            return false;
        }
        return DEVELOPERS.contains(sessionName);
    }

    public static boolean isTester() {
        String sessionName = getRealSessionName();
        if (UNKNOWN_USER.equals(sessionName)) {
            return false;
        }
        return TESTERS.contains(sessionName);
    }

    public static boolean isFriend() {
        String sessionName = getRealSessionName();
        if (UNKNOWN_USER.equals(sessionName)) {
            return false;
        }
        return FRIENDS.contains(sessionName);
    }

    public static String getUserRoleFor(String name) {
        String lower = name.toLowerCase(Locale.ROOT);

        if (DEVELOPERS.contains(lower)) return DEVELOPER_ROLE;
        if (TESTERS.contains(lower)) return TESTER_ROLE;
        if (FRIENDS.contains(lower)) return FRIEND_ROLE;

        return USER_ROLE;
    }

    public static String getBuildDate() {
        return BUILD_DATE;
    }

    public static String getClientName() {
        return CLIENT_NAME;
    }
}
