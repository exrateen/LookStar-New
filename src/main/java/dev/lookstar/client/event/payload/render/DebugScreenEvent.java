package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;

import java.util.List;

/**
 * Автор exrateen
 * Дата создания: 02.07.2026, в 22:21
 */
 
public class DebugScreenEvent extends LookStarEvent {
    private final List<String> left;
    private final List<String> right;

    public DebugScreenEvent(List<String> left, List<String> right) {
        this.left = left;
        this.right = right;
    }

    public List<String> getLeft() { return left; }
    public List<String> getRight() { return right; }
}