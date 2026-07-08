package dev.lookstar.client.util.tick;

import java.util.LinkedList;
import java.util.Queue;

public class TickSequence {

    private final Queue<Step> steps = new LinkedList<>();

    public TickSequence delay(int ticks) {
        steps.add(new DelayStep(Math.max(1, ticks)));
        return this;
    }

    public TickSequence run(Runnable runnable) {
        steps.add(new RunStep(runnable));
        return this;
    }

    public boolean tick() {

        Step step = steps.peek();
        if (step == null) return true;

        if (step.tick()) {
            steps.poll();
        }

        return steps.isEmpty();
    }

    private interface Step {
        boolean tick();
    }

    private static class DelayStep implements Step {

        private final int maxTicks;
        private int ticks;

        public DelayStep(int ticks) {
            this.maxTicks = ticks;
        }

        @Override
        public boolean tick() {
            return ++ticks >= maxTicks;
        }
    }

    private static class RunStep implements Step {

        private final Runnable runnable;
        private boolean executed;

        public RunStep(Runnable runnable) {
            this.runnable = runnable;
        }

        @Override
        public boolean tick() {
            if (!executed) {
                executed = true;
                runnable.run();
            }
            return true;
        }
    }
}