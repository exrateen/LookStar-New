package dev.lookstar.client.event.payload.player;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.entity.Entity;

 
public class PlayerAttackEvent extends LookStarEvent {
    private final Entity target;
    private final Stage stage;


    public PlayerAttackEvent(final Entity target, final Stage stage) {
        this.target = target;
        this.stage = stage;
    }

    public Entity getTarget() {
        return this.target;
    }

    public Stage getStage() {
        return this.stage;
    }

    public enum Stage {
        PRE, POST
    }
}
