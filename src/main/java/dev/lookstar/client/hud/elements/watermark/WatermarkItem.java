package dev.lookstar.client.hud.elements.watermark;

public class WatermarkItem {
    private final String iconCode;
    private String text = "";
    private String lastText = "";
    private long lastAnimStart;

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
