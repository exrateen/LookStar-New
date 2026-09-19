package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

public class HandGlowEvent extends LookStarEvent
{
    private final Stage stage;

    public HandGlowEvent(Stage stage)
    {
        this.stage = stage;
    }

    public Stage getStage()
    {
        return stage;
    }

    public enum Stage
    {
        PRE_CAPTURE,
        POST_CAPTURE,
        RENDER
    }
}
