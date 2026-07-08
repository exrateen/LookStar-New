package dev.lookstar.client.util.animation;

public class Animation {
    private final Easing easing;
    private long duration;
    private long startTime;
    private boolean reversed;

    public Animation(long duration) {
        this(duration, Easing.LINEAR);
    }

    public Animation(long duration, Easing easing) {
        this.duration = duration;
        this.easing = easing;
        this.startTime = -1;
        this.reversed = true;
    }

    public void start() {
        if (!reversed && startTime != -1) return;
        double currentProgress = getLinearProgress();
        this.startTime = System.currentTimeMillis() - (long) (currentProgress * duration);
        this.reversed = false;
    }

    public void reverse() {
        if (reversed && startTime != -1) return;
        double currentProgress = getLinearProgress();
        this.startTime = System.currentTimeMillis() - (long) ((1.0 - currentProgress) * duration);
        this.reversed = true;
    }

    public double getOutput() {
        if (startTime == -1) return reversed ? 0.0 : 1.0;
        double progress = getLinearProgress();
        return easing.ease((float) progress, 0, 1, 1);
    }

    private double getLinearProgress() {
        if (startTime == -1) return reversed ? 0.0 : 1.0;
        long elapsed = System.currentTimeMillis() - startTime;
        double progress = Math.min(1.0, (double) elapsed / duration);
        return reversed ? 1.0 - progress : progress;
    }

    public boolean isFinished() {
        if (startTime == -1) return true;
        return (System.currentTimeMillis() - startTime) >= duration;
    }

    public void reset() {
        this.startTime = -1;
        this.reversed = true;
    }

    public Easing getEasing() {
        return this.easing;
    }

    public long getDuration() {
        return this.duration;
    }

    public void setDuration(final long duration) {
        this.duration = duration;
    }

    public long getStartTime() {
        return this.startTime;
    }

    public void setStartTime(final long startTime) {
        this.startTime = startTime;
    }

    public boolean isReversed() {
        return this.reversed;
    }

    public void setReversed(final boolean reversed) {
        this.reversed = reversed;
    }
}
