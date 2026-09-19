package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;

 
public final class PlayerSkinEvent extends LookStarEvent {
    private final AbstractClientPlayer player;
    private final PlayerSkin originalSkin;
    private PlayerSkin skin;

    public PlayerSkinEvent(AbstractClientPlayer player, PlayerSkin skin) {
        this.player = player;
        this.originalSkin = skin;
        this.skin = skin;
    }

    public AbstractClientPlayer getPlayer() {
        return this.player;
    }

    public PlayerSkin getOriginalSkin() {
        return this.originalSkin;
    }

    public PlayerSkin getSkin() {
        return this.skin;
    }

    public void setSkin(final PlayerSkin skin) {
        this.skin = skin;
    }
}
