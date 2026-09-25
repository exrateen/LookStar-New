package dev.lookstar.client.hud.elements.watermark;

import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;

public class WatermarkRowAnimator {
    private static final float WIDTH_SPEED = 12.0f;

    private final Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);

    private float animatedWidth;
    private long lastWidthMs;

    public void update(boolean hasContent) {
        if (hasContent) {
            anim.start();
        } else {
            anim.reverse();
        }
    }

    public float getProgress() {
        return (float) anim.getOutput();
    }

    public float getWidth(float targetWidth) {
        long now = System.currentTimeMillis();
        if (lastWidthMs == 0L) {
            lastWidthMs = now;
            animatedWidth = targetWidth;
            return animatedWidth;
        }

        float delta = Math.min((now - lastWidthMs) / 1000.0f, 0.05f);
        lastWidthMs = now;

        float factor = 1.0f - (float) Math.exp(-WIDTH_SPEED * delta);
        animatedWidth += (targetWidth - animatedWidth) * factor;

        if (Math.abs(targetWidth - animatedWidth) < 0.05f) {
            animatedWidth = targetWidth;
        }
        return animatedWidth;
    }
}