package dev.lookstar.client.util.tick;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;

import java.util.LinkedList;
import java.util.Queue;

public class TickTaskQueue {

    private final Queue<TickSequence> tasks = new LinkedList<>();

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {

        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) {
            return;
        }

        TickSequence task = tasks.peek();

        if (task == null) {
            return;
        }

        if (task.tick()) {
            tasks.poll();
        }
    }

    public void addTask(TickSequence task) {
        tasks.add(task);
    }

    public boolean isBusy() {
        return !tasks.isEmpty();
    }
}