package dev.lookstar.client.module.impl.utilities.fakeplayer;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.NonNull;

public class FakePlayerEntity extends RemotePlayer {

    private final Minecraft mc = Minecraft.getInstance();
    private AABB defaultBoundingBox;

    public FakePlayerEntity(ClientLevel clientLevel, GameProfile gameProfile) {
        super(clientLevel, gameProfile);
        setId(-1000000 - clientLevel.random.nextInt(1000000));
    }

    public void initBoundingBox() {
        if (mc.player != null) {
            defaultBoundingBox = mc.player.getBoundingBox();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (defaultBoundingBox != null) {
            this.setBoundingBox(defaultBoundingBox);
        }
    }



    @Override
    public boolean equals(Object obj) {
        return obj instanceof FakePlayerEntity other && this.getId() == other.getId();
    }

    @Override
    public int hashCode() {
        return this.getId();
    }


    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(@NonNull Entity entity) {
        // no-op: fake player cannot be pushed
    }

    @Override
    protected void doPush(@NonNull Entity entity) {
        // no-op: fake player cannot push other entities
    }

    @Override
    public boolean canCollideWith(@NonNull Entity entity) {
        return false;
    }
}
