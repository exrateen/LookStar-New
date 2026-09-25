package dev.lookstar.client.hud.elements.watermark;

public class WatermarkItem {
    private static final float FADE_SPEED = 9.0f;

    private final String iconCode;
    private String text = "";
    private String lastText = "";
    private long lastAnimStart;

    private float fade = 1.0f;
    private long lastFadeUpdate;

    public WatermarkItem(String iconCode) {
        this.iconCode = iconCode;
    }

    public void update(String newText) {
        if (newText == null) {
            return;
        }

        if (this.text.isEmpty()) {
            this.text = newText;
            this.lastText = newText;
            this.lastAnimStart = System.currentTimeMillis();
            return;
        }

        if (!this.text.equals(newText)) {
            this.lastText = this.text;
            this.text = newText;
            this.lastAnimStart = System.currentTimeMillis();
        }
    }

    public void onRollComplete() {
        this.lastText = this.text;
    }

    /**
     * Вызывается каждый кадр: ведёт прозрачность пункта к цели
     * (1 — включён, 0 — выключен), чтобы включение происходило с fade.
     */
    public void setShown(boolean shown) {
        long now = System.currentTimeMillis();
        if (lastFadeUpdate == 0L) {
            lastFadeUpdate = now;
            if (!shown) {
                fade = 0.0f;
            }
            return;
        }
        float delta = Math.min((now - lastFadeUpdate) / 1000.0f, 0.05f);
        lastFadeUpdate = now;
        float target = shown ? 1.0f : 0.0f;
        float factor = 1.0f - (float) Math.exp(-FADE_SPEED * delta);
        fade += (target - fade) * factor;
        if (fade < 0.01f) {
            fade = 0.0f;
        } else if (fade > 0.99f) {
            fade = 1.0f;
        }
    }

    public float getFade() {
        return fade;
    }

    public String getIconCode() {
        return iconCode;
    }

    public String getText() {
        return text;
    }

    public String getLastText() {
        return lastText;
    }

    public long getLastAnimStart() {
        return lastAnimStart;
    }
}