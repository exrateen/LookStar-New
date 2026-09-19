package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.GuiMessageTag;

 
public class ChatTagEvent extends LookStarEvent {
    private GuiMessageTag tag;

    public ChatTagEvent(GuiMessageTag tag) {
        this.tag = tag;
    }

    public GuiMessageTag getTag() {
        return this.tag;
    }

    public void setTag(final GuiMessageTag tag) {
        this.tag = tag;
    }
}
