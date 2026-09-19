package dev.lookstar.client.util.animation;

/**
 * Анимация произвольного значения к цели: run() задаёт цель и длительность,
 * update() продвигает значение по easing'у от текущего кадра времени.
 * Порт аниматора из visauls — тайминги и формулы совпадают один в один,
 * поэтому сетка/направляющие HUD двигаются точно так же.
 */
public class ValueAnimation {

    /** Формулы как в visauls (utils/animation/Easings). */
    public interface ValueEasing {
        double ease(double value);
    }

    public static final ValueEasing LINEAR = value -> value;
    public static final ValueEasing SINE_OUT = value -> Math.sin(value * Math.PI / 2.0D);
    public static final ValueEasing BACK_OUT = value ->
            1.0D + 2.70158D * Math.pow(value - 1.0D, 3.0D) + 1.70158D * Math.pow(value - 1.0D, 2.0D);

    private long start;
    private double duration;
    private double fromValue;
    private double toValue;
    private double value;
    private double prevValue;
    private ValueEasing easing = LINEAR;
    private Runnable finishAction;

    public void run(double valueTo, double durationSeconds) {
        run(valueTo, durationSeconds, LINEAR, false);
    }

    public void run(double valueTo, double durationSeconds, ValueEasing easing) {
        run(valueTo, durationSeconds, easing, false);
    }

    public ValueAnimation run(double valueTo, double durationSeconds, boolean safe) {
        return run(valueTo, durationSeconds, LINEAR, safe);
    }

    /** safe = не перезапускать анимацию, если цель уже достигнута/не менялась. */
    public ValueAnimation run(double valueTo, double durationSeconds, ValueEasing easing, boolean safe) {
        if (!check(safe, valueTo)) {
            this.easing = easing;
            this.duration = durationSeconds * 1000.0D;
            this.start = System.currentTimeMillis();
            this.fromValue = this.value;
            this.toValue = valueTo;
        }
        return this;
    }

    public boolean update() {
        this.prevValue = this.value;
        boolean alive = isAlive();
        if (alive) {
            this.value = interpolate(this.fromValue, this.toValue, this.easing.ease(calculatePart()));
        } else {
            this.start = 0L;
            this.value = this.toValue;
            if (this.finishAction != null) {
                this.finishAction.run();
                this.finishAction = null;
            }
        }
        return alive;
    }

    public boolean isAlive() {
        return !isFinished();
    }

    public boolean isFinished() {
        return calculatePart() >= 1.0D;
    }

    public double calculatePart() {
        return (double) (System.currentTimeMillis() - this.start) / this.duration;
    }

    public boolean check(boolean safe, double valueTo) {
        return safe && this.isAlive()
                && (valueTo == this.fromValue || valueTo == this.toValue || valueTo == this.value);
    }

    public double interpolate(double start, double end, double pct) {
        return start + (end - start) * pct;
    }

    public ValueAnimation onFinished(Runnable action) {
        this.finishAction = action;
        return this;
    }

    public float get() {
        return (float) this.value;
    }

    public float getPrev() {
        return (float) this.prevValue;
    }

    /** Мгновенно выставить значение без анимации. */
    public void set(double value) {
        run(value, 0E-100D);
        update();
        this.value = value;
    }
}
