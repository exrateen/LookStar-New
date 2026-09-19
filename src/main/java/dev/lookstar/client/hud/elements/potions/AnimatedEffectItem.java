package dev.lookstar.client.hud.elements.potions;

public class AnimatedEffectItem {
    private String text;
    private String lastText;
    private long lastAnimStart;

    public AnimatedEffectItem(String initial) {
        this.text = initial;
        this.lastText = initial;
        this.lastAnimStart = System.currentTimeMillis();
    }

    public void update(String newText) {
        if (newText == null || this.text.equals(newText)) {
            return;
        }
        this.lastText = this.text;
        this.text = newText;
        this.lastAnimStart = System.currentTimeMillis();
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
