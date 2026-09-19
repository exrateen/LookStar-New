package dev.lookstar.client.event.payload.player;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Автор exrateen
 * Дата создания: 27.06.2026, в 13:47
 */
 
public class BlockDamageEvent extends LookStarEvent {
    private final BlockPos pos;
    private final Direction direction;

    public BlockDamageEvent(final BlockPos pos, final Direction direction) {
        this.pos = pos;
        this.direction = direction;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public Direction getDirection() {
        return this.direction;
    }
}