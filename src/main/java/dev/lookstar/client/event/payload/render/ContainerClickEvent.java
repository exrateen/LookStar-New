package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.world.inventory.ClickType;

 
public class ContainerClickEvent extends LookStarEvent {
    private final int slot;
    private final int button;
    private final ClickType clickType;

    public ContainerClickEvent(final int slot, final int button, final ClickType clickType) {
        this.slot = slot;
        this.button = button;
        this.clickType = clickType;
    }

    public int getSlot() {
        return this.slot;
    }

    public int getButton() {
        return this.button;
    }

    public ClickType getClickType() {
        return this.clickType;
    }
}
