package dev.lookstar.client.event.payload.render;


import dev.lookstar.client.event.LookStarEvent;

 
public class BlockOutlineEvent extends LookStarEvent {
    private final boolean original;

    public BlockOutlineEvent(boolean original) {
        this.original = original;
    }

    public boolean getOriginal() {
        return original;
    }
}