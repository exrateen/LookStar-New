package dev.lookstar.client.event.payload.player;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.player.LocalPlayer;

 
public class LocalPlayerTickEvent extends LookStarEvent {
    private final LocalPlayer player;
    private final Stage stage;


    public LocalPlayerTickEvent(final LocalPlayer player, final Stage stage) {
        this.player = player;
        this.stage = stage;
    }

    public LocalPlayer getPlayer() {
        return this.player;
    }

    public Stage getStage() {
        return this.stage;
    }

    public enum Stage {
        PRE, POST
    }
}
