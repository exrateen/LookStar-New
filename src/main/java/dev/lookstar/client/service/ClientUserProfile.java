package dev.lookstar.client.service;

import dev.firstdark.rpc.models.User;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.impl.utilities.StreamerModeModule;
import net.minecraft.client.Minecraft;

import java.util.Locale;
import java.util.Set;

public final class ClientUserProfile {

    private static final Minecraft mc = Minecraft.getInstance();

    /*
     * ============================================================
     * DISCORD ID WHITELISTS
     * ============================================================
     *
     * СЮДА НУЖНО ПОСТАВИТЬ РЕАЛЬНЫЕ DISCORD USER ID.
     *
     * Discord ID — это не username и не global name.
     */

    private static final Set<String> DISCORD_DEVELOPERS = Set.of(
            "910558811348172820", // exrateen
            "883825659598766091", // ꜱᴘɪʀɪᴛᴠᴠᴍ
            "1212219426221457418"  // sequwi
    );

    private static final Set<String> DISCORD_TESTERS = Set.of(
            "1417424503964696586", // xdeadforkloun99
            "530677458689851412", // dinar5let - taazik_0
            "1285960602786988043", // medory - nedory
            "1174958671738974239" //  _ston_island_
    );

    private static final Set<String> DISCORD_FRIENDS = Set.of(
            "1220440629537144875", // karlova
            "1064640429888372836", // troll52
            "1461296065025413182", // nxt8kabaner
            "806919262462935060",  // nestych, ImZuD
            "1440800503058399375", // paychek
            "1369635271208992769" // kruto
    );


    private static final Set<String> TESTERS = Set.of(
            "medury1337",
            "_ston_island_",
            "xdeadforkloun99",
            "bez_kakashak",
            "taazik_0"
    );

    private static final Set<String> FRIENDS = Set.of(
            "karlova",
            "nxt8kabaner",
            "nestych",
            "troll52",
            "skywhakra1337",
            "paychek"
    );


    private static final String UNKNOWN_USER = "Unknown";

    private static final String DEVELOPER_ROLE = "Dev";
    private static final String TESTER_ROLE = "Tester";
    private static final String FRIEND_ROLE = "Friend";
    private static final String USER_ROLE = "User";

    private static final String BUILD_DATE = "12.08.2026";
    private static final String CLIENT_NAME = "LookStar Visuals";


    private ClientUserProfile() {
    }

    private static volatile User cachedDiscordUser;

    public static void setDiscordUser(User user) {
        cachedDiscordUser = user;
    }

    public static String getUsername() {
        String realName = mc.getUser().getName();

        StreamerModeModule mask = LookStarClient.getInstance().getModuleRegistry().getModule(StreamerModeModule.class);

        if (mask != null && mask.isState() && mask.hideName.isEnabled()) {
            return mask.replacement.getText();
        }

        if (realName.isBlank()) {
            return UNKNOWN_USER;
        }

        return realName;
    }


    private static String getRealSessionName() {
        String name = mc.getUser().getName();

        if (name.isBlank()) {
            return UNKNOWN_USER;
        }

        return name.toLowerCase(Locale.ROOT);
    }

    public static String getUserRole(User discordUser) {
        if (discordUser != null) {
            return getDiscordRole(discordUser);
        }

        return getMinecraftRole();
    }


    private static String getDiscordRole(User discordUser) {

        String discordId = discordUser.getUserId();

        if (discordId == null || discordId.isBlank()) {
            return USER_ROLE;
        }

        if (DISCORD_DEVELOPERS.contains(discordId)) {
            return DEVELOPER_ROLE;
        }

        if (DISCORD_TESTERS.contains(discordId)) {
            return TESTER_ROLE;
        }

        if (DISCORD_FRIENDS.contains(discordId)) {
            return FRIEND_ROLE;
        }

        return USER_ROLE;
    }

    private static String getMinecraftRole() {

        String sessionName = getRealSessionName();

        if (UNKNOWN_USER.equals(sessionName)) {
            return USER_ROLE;
        }

        if (TESTERS.contains(sessionName)) {
            return TESTER_ROLE;
        }

        if (FRIENDS.contains(sessionName)) {
            return FRIEND_ROLE;
        }

        return USER_ROLE;
    }

    public static boolean isDeveloper(User discordUser) {
        return DEVELOPER_ROLE.equals(getUserRole(discordUser));
    }

    public static boolean isDeveloper() {
        return false;
    }

    public static boolean isTester(User discordUser) {
        return TESTER_ROLE.equals(getUserRole(discordUser));
    }

    public static boolean isFriend(User discordUser) {
        return FRIEND_ROLE.equals(getUserRole(discordUser));
    }

    public static String getUserRole() {
        if (cachedDiscordUser != null) {
            return getDiscordRole(cachedDiscordUser);
        }
        return getMinecraftRole();
    }

    public static boolean isTester() {
        return TESTERS.contains(getRealSessionName());
    }

    public static boolean isFriend() {
        return FRIENDS.contains(getRealSessionName());
    }

    public static String getUserRoleFor(String name) {

        if (name == null || name.isBlank()) {
            return USER_ROLE;
        }

        String lower = name.toLowerCase(Locale.ROOT);

        if (TESTERS.contains(lower)) {
            return TESTER_ROLE;
        }

        if (FRIENDS.contains(lower)) {
            return FRIEND_ROLE;
        }

        return USER_ROLE;
    }


    public static String getBuildDate() {
        return BUILD_DATE;
    }

    public static String getClientName() {
        return CLIENT_NAME;
    }
}
