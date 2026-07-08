package dev.lookstar.client.service;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;

import java.util.List;
import java.util.Locale;

public class CombatStateService {
    public static final CombatStateService INSTANCE = new CombatStateService();

    private static final List<String> PVP_WORDS = List.of("режим боя", "пвп", "pvp", "дуэль", "дуель", "дуел", "duel");
    private final Minecraft mc = Minecraft.getInstance();

    public boolean isInPvp() {
        if (mc.player == null) return false;

        for (LerpingBossEvent bossEvent : mc.gui.getBossOverlay().events.values()) {

            String name = bossEvent.getName().getString().toLowerCase(Locale.ROOT);

            for (String word : PVP_WORDS) {
                if (name.contains(word)) {

                    if (name.contains("0 сек") || name.contains("0s") || name.contains("заверш")) continue;
                    return true;
                }
            }
        }
        return false;
    }
}
