package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class PlayerHooks {

    private PlayerHooks() {
    }

    public static void tickStart(@Nullable Player player) {
        if (!LookStarClient.isInitialized() || !(player instanceof LocalPlayer localPlayer)) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new LocalPlayerTickEvent(localPlayer, LocalPlayerTickEvent.Stage.PRE));
    }

    public static void tickEnd(@Nullable Player player) {
        if (!LookStarClient.isInitialized() || !(player instanceof LocalPlayer localPlayer)) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new LocalPlayerTickEvent(localPlayer, LocalPlayerTickEvent.Stage.POST));
    }

    public static void attackStart(@Nullable Player player, @Nullable Entity target) {
        if (!LookStarClient.isInitialized() || !(player instanceof LocalPlayer) || target == null) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new PlayerAttackEvent(target, PlayerAttackEvent.Stage.PRE));
    }

    public static void attackEnd(@Nullable Player player, @Nullable Entity target) {
        if (!LookStarClient.isInitialized() || !(player instanceof LocalPlayer) || target == null) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new PlayerAttackEvent(target, PlayerAttackEvent.Stage.POST));
    }
}
