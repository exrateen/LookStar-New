package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.network.chat.Component;

/**
 * Автор exrateen
 * Дата создания: 02.07.2026, в 22:27
 */
 
public class ScoreboardTitleEvent extends LookStarEvent {
    private Component title;

    public ScoreboardTitleEvent(Component title) {
        this.title = title;
    }

    public Component getTitle() { return title; }
    public void setTitle(Component title) { this.title = title; }
}