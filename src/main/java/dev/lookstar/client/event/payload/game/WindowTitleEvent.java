package dev.lookstar.client.event.payload.game;

import dev.lookstar.client.event.LookStarEvent;

 
public final class WindowTitleEvent extends LookStarEvent {
    private final String originalTitle;
    private String title;

    public WindowTitleEvent(String title) {
        this.originalTitle = title;
        this.title = title;
    }

    public String getOriginalTitle() {
        return this.originalTitle;
    }

    public String getTitle() {
        return this.title;
    }

    public void setTitle(final String title) {
        this.title = title;
    }
}
