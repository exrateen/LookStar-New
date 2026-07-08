package dev.lookstar.client.util.math;

public class ElapsedTimer {
    public long lastMS = System.currentTimeMillis();
    private long time;

    public ElapsedTimer() {
        this.resetCounter();
        reset();
    }

    public void resetCounter() {
        lastMS = System.currentTimeMillis();
    }

    public void reset() {
        this.time = System.nanoTime();
    }

    public long getMs(long time) {
        return time / 1000000L;
    }

    public long getTime() {
        return System.currentTimeMillis() - lastMS;
    }

    public void setTime(long time) {
        lastMS = time;
    }

    public boolean passedMs(long ms) {
        return getMs(System.nanoTime() - time) >= ms;
    }

    public boolean everyMs(long ms) {
        if (getMs(System.nanoTime() - time) >= ms) {
            reset();
            return true;
        }
        return false;
    }

    public long getLastMS() {
        return this.lastMS;
    }
}
