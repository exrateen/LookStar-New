package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

public class GameRenderEvent extends LookStarEvent {

    public enum Stage {
        PRE,
        POST
    }

    private final Stage stage;
    private final boolean tick;

    public GameRenderEvent(Stage stage, boolean tick) {
        this.stage = stage;
        this.tick = tick;
    }

    public Stage getStage() {
        return stage;
    }

    public boolean isTick() {
        return tick;
    }
}