package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

 
public final class ArmorRenderTypeEvent extends LookStarEvent {
    private final Identifier identifier;
    private final boolean takingDamage;
    private RenderType renderType;

    public ArmorRenderTypeEvent(Identifier identifier, boolean takingDamage, RenderType renderType) {
        this.identifier = identifier;
        this.takingDamage = takingDamage;
        this.renderType = renderType;
    }

    public Identifier getIdentifier() {
        return this.identifier;
    }

    public boolean isTakingDamage() {
        return this.takingDamage;
    }

    public RenderType getRenderType() {
        return this.renderType;
    }

    public void setRenderType(final RenderType renderType) {
        this.renderType = renderType;
    }
}
