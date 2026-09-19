package dev.lookstar.client.event.payload.player;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.entity.player.Player;

 
public final class TotemPopEvent extends LookStarEvent {
    private final Player player;

    public TotemPopEvent(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return this.player;
    }
}
