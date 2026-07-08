package dev.lookstar.client.util.animation;

import dev.lookstar.client.util.math.RenderMath;

public interface Easing {
    Easing BAKEK = Easing.generate(0.45F, 1.45F, 0.49F, 1.15F);
    Easing BAKEK_SMALLER = Easing.generate(0.45F, 1.45F, 0.43F, 0.91F);
    Easing BAKEK_PAGES = Easing.generate(0.1F, 1.07F, 0.34F, 1.04F);
    Easing BAKEK_SIZE = Easing.generate(0.27F, 1.09F, 0.49F, 1.06F);
    Easing BAKEK_BACK = Easing.generate(0.62, -0.16, 0.8, 0.37);
    Easing BAKEK_MANY = Easing.generate(0.25, 1.07, 0.11, 1.1);
    Easing FIGMA_EASE_IN_OUT = Easing.generate(0.42, 0, 0.58, 1);
    Easing SMOOTH_STEP = (t, b, c, d) -> {
        float x = c * t / d + b;
        return (float) (-2 * Math.pow(x, 3) + (3 * Math.pow(x, 2)));
    };
    Easing BOTH_CUBIC = (t, b, c, d) -> {
        float x = c * t / d + b;
        return x < 0.5 ? 4 * x * x * x : (float) (1 - Math.pow(-2 * x + 2, 3) / 2);
    };
    Easing LINEAR = (t, b, c, d) -> c * t / d + b;
    Easing QUAD_IN = (t, b, c, d) -> c * (t /= d) * t + b;
    Easing QUAD_OUT = (t, b, c, d) -> -c * (t /= d) * (t - 2) + b;
    Easing QUAD_IN_OUT = (t, b, c, d) -> {
        if ((t /= d / 2) < 1) return c / 2 * t * t + b;
        return -c / 2 * ((--t) * (t - 2) - 1) + b;
    };
    Easing CUBIC_IN = (t, b, c, d) -> c * (t /= d) * t * t + b;
    Easing CUBIC_OUT = (t, b, c, d) -> c * ((t = t / d - 1) * t * t + 1) + b;
    Easing CUBIC_IN_OUT = (t, b, c, d) -> {
        if ((t /= d / 2) < 1) return c / 2 * t * t * t + b;
        return c / 2 * ((t -= 2) * t * t + 2) + b;
    };
    Easing QUARTIC_IN = (t, b, c, d) -> c * (t /= d) * t * t * t + b;
    Easing QUARTIC_OUT = (t, b, c, d) -> -c * ((t = t / d - 1) * t * t * t - 1) + b;
    Easing QUARTIC_IN_OUT = (t, b, c, d) -> {
        if ((t /= d / 2) < 1) return c / 2 * t * t * t * t + b;
        return -c / 2 * ((t -= 2) * t * t * t - 2) + b;
    };
    Easing QUINTIC_IN = (t, b, c, d) -> c * (t /= d) * t * t * t * t + b;
    Easing QUINTIC_OUT = (t, b, c, d) -> c * ((t = t / d - 1) * t * t * t * t + 1) + b;
    Easing QUINTIC_IN_OUT = (t, b, c, d) -> {
        if ((t /= d / 2) < 1) return c / 2 * t * t * t * t * t + b;
        return c / 2 * ((t -= 2) * t * t * t * t + 2) + b;
    };
    Easing SINE_IN = (t, b, c, d) -> -c * (float) RenderMath.cos(t / d * (Math.PI / 2)) + c + b;
    Easing SINE_OUT = (t, b, c, d) -> c * (float) RenderMath.sin(t / d * (Math.PI / 2)) + b;
    Easing SINE_IN_OUT = (t, b, c, d) -> -c / 2 * ((float) RenderMath.cos(Math.PI * t / d) - 1) + b;
    Easing EXPO_IN = (t, b, c, d) -> (t == 0) ? b : c * (float) Math.pow(2, 10 * (t / d - 1)) + b;
    Easing EXPO_OUT = (t, b, c, d) -> (t == d) ? b + c : c * (-(float) Math.pow(2, -10 * t / d) + 1) + b;
    Easing EXPO_IN_OUT = (t, b, c, d) -> {
        if (t == 0) return b;
        if (t == d) return b + c;
        if ((t /= d / 2) < 1) return c / 2 * (float) Math.pow(2, 10 * (t - 1)) + b;
        return c / 2 * (-(float) Math.pow(2, -10 * --t) + 2) + b;
    };
    Easing CIRC_IN = (t, b, c, d) -> -c * ((float) Math.sqrt(1 - (t /= d) * t) - 1) + b;
    Easing CIRC_OUT = (t, b, c, d) -> c * (float) Math.sqrt(1 - (t = t / d - 1) * t) + b;
    Easing CIRC_IN_OUT = (t, b, c, d) -> {
        if ((t /= d / 2) < 1) return -c / 2 * ((float) Math.sqrt(1 - t * t) - 1) + b;
        return c / 2 * ((float) Math.sqrt(1 - (t -= 2) * t) + 1) + b;
    };
    Elastic ELASTIC_IN = new ElasticIn();
    Elastic ELASTIC_OUT = new ElasticOut();
    Elastic ELASTIC_IN_OUT = new ElasticInOut();
    Back BACK_IN = new BackIn();
    Back BACK_OUT = new BackOut();
    Back BACK_IN_OUT = new BackInOut();
    Easing BOUNCE_OUT = (t, b, c, d) -> {
        if ((t /= d) < (1 / 2.75F)) {
            return c * (7.5625F * t * t) + b;
        } else if (t < (2 / 2.75F)) {
            return c * (7.5625F * (t -= (1.5F / 2.75F)) * t + 0.75F) + b;
        } else if (t < (2.5F / 2.75F)) {
            return c * (7.5625F * (t -= (2.25F / 2.75F)) * t + 0.9375F) + b;
        } else {
            return c * (7.5625F * (t -= (2.625F / 2.75F)) * t + 0.984375F) + b;
        }
    };
    Easing BOUNCE_IN = (t, b, c, d) -> c - Easing.BOUNCE_OUT.ease(d - t, 0, c, d) + b;
    Easing BOUNCE_IN_OUT = (t, b, c, d) -> {
        if (t < d / 2) return Easing.BOUNCE_IN.ease(t * 2, 0, c, d) * 0.5F + b;
        return Easing.BOUNCE_OUT.ease(t * 2 - d, 0, c, d) * 0.5F + c * 0.5F + b;
    };

    static Easing generate(double x1, double y1, double x2, double y2) {
        return new Easing() {
            @Override
            public float ease(float t, float b, float c, float d) {
                if (d <= 0 || t <= 0) return b;
                if (t >= d) return b + c;
                float progress = t / d;
                float tBez = solveTBez((float) x1, (float) x2, progress);
                float y = bezierY(tBez, (float) y1, (float) y2);
                return b + c * y;
            }

            private float solveTBez(float x1, float x2, float progress) {
                float t = progress;
                final int MAX_ITERATIONS = 8;
                final float EPSILON = 1.0E-5F;
                for (int i = 0; i < MAX_ITERATIONS; i++) {
                    float x = bezierX(t, x1, x2);
                    float dx = bezierDX(t, x1, x2);
                    if (Math.abs(x - progress) < EPSILON) break;
                    if (Math.abs(dx) < 1.0E-6F) break;
                    t -= (x - progress) / dx;
                    t = Math.max(0, Math.min(1, t));
                }
                return t;
            }

            private float bezierX(float t, float x1, float x2) {
                return 3 * (1 - t) * (1 - t) * t * x1 + 3 * (1 - t) * t * t * x2 + t * t * t;
            }

            private float bezierDX(float t, float x1, float x2) {
                return 3 * ((1 - t) * (1 - 3 * t) * x1 + (2 * t - 3 * t * t) * x2) + 3 * t * t;
            }

            private float bezierY(float t, float y1, float y2) {
                return 3 * (1 - t) * (1 - t) * t * y1 + 3 * (1 - t) * t * t * y2 + t * t * t;
            }
        };
    }

    float ease(float t, float b, float c, float d);


    abstract class Elastic implements Easing {
        private float amplitude;
        private float period;

        public Elastic(float amplitude, float period) {
            this.amplitude = amplitude;
            this.period = period;
        }

        public Elastic() {
            this(-1.0F, 0.0F);
        }

        public float getAmplitude() {
            return this.amplitude;
        }

        public void setAmplitude(final float amplitude) {
            this.amplitude = amplitude;
        }

        public float getPeriod() {
            return this.period;
        }

        public void setPeriod(final float period) {
            this.period = period;
        }
    }


    class ElasticIn extends Elastic {
        public ElasticIn(float amplitude, float period) {
            super(amplitude, period);
        }

        public ElasticIn() {
            super();
        }

        public float ease(float t, float b, float c, float d) {
            float a = getAmplitude();
            float p = getPeriod();
            if (t == 0) return b;
            if ((t /= d) == 1) return b + c;
            if (p == 0) p = d * 0.3F;
            float s;
            if (a < Math.abs(c)) {
                a = c;
                s = p / 4;
            } else s = p / (float) (2 * Math.PI) * (float) Math.asin(c / a);
            return -(a * (float) Math.pow(2, 10 * (t -= 1)) * (float) RenderMath.sin((t * d - s) * (2 * Math.PI) / p)) + b;
        }
    }


    class ElasticOut extends Elastic {
        public ElasticOut(float amplitude, float period) {
            super(amplitude, period);
        }

        public ElasticOut() {
            super();
        }

        public float ease(float t, float b, float c, float d) {
            float a = getAmplitude();
            float p = getPeriod();
            if (t == 0) return b;
            if ((t /= d) == 1) return b + c;
            if (p == 0) p = d * 0.3F;
            float s;
            if (a < Math.abs(c)) {
                a = c;
                s = p / 4;
            } else s = p / (float) (2 * Math.PI) * (float) Math.asin(c / a);
            return a * (float) Math.pow(2, -10 * t) * (float) RenderMath.sin((t * d - s) * (2 * Math.PI) / p) + c + b;
        }
    }


    class ElasticInOut extends Elastic {
        public ElasticInOut(float amplitude, float period) {
            super(amplitude, period);
        }

        public ElasticInOut() {
            super();
        }

        public float ease(float t, float b, float c, float d) {
            float a = getAmplitude();
            float p = getPeriod();
            if (t == 0) return b;
            if ((t /= d / 2) == 2) return b + c;
            if (p == 0) p = d * (0.3F * 1.5F);
            float s;
            if (a < Math.abs(c)) {
                a = c;
                s = p / 4.0F;
            } else s = p / (float) (2 * Math.PI) * (float) Math.asin(c / a);
            if (t < 1)
                return -0.5F * (a * (float) Math.pow(2, 10 * (t -= 1)) * (float) RenderMath.sin((t * d - s) * (2 * Math.PI) / p)) + b;
            return a * (float) Math.pow(2, -10 * (t -= 1)) * (float) RenderMath.sin((t * d - s) * (2 * Math.PI) / p) * 0.5F + c + b;
        }
    }


    abstract class Back implements Easing {
        public static final float DEFAULT_OVERSHOOT = 1.70158F;
        private float overshoot;

        public Back() {
            this(DEFAULT_OVERSHOOT);
        }

        public Back(float overshoot) {
            this.overshoot = overshoot;
        }

        public float getOvershoot() {
            return this.overshoot;
        }

        public void setOvershoot(final float overshoot) {
            this.overshoot = overshoot;
        }
    }


    class BackIn extends Back {
        public BackIn() {
            super();
        }

        public BackIn(float overshoot) {
            super(overshoot);
        }

        public float ease(float t, float b, float c, float d) {
            float s = getOvershoot();
            return c * (t /= d) * t * ((s + 1) * t - s) + b;
        }
    }


    class BackOut extends Back {
        public BackOut() {
            super();
        }

        public BackOut(float overshoot) {
            super(overshoot);
        }

        public float ease(float t, float b, float c, float d) {
            float s = getOvershoot();
            return c * ((t = t / d - 1) * t * ((s + 1) * t + s) + 1) + b;
        }
    }


    class BackInOut extends Back {
        public BackInOut() {
            super();
        }

        public BackInOut(float overshoot) {
            super(overshoot);
        }

        public float ease(float t, float b, float c, float d) {
            float s = getOvershoot();
            if ((t /= d / 2) < 1) return c / 2 * (t * t * (((s *= 1.525F) + 1) * t - s)) + b;
            return c / 2 * ((t -= 2) * t * (((s *= 1.525F) + 1) * t + s) + 2) + b;
        }
    }
}
