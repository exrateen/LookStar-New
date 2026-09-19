package dev.lookstar.client.hud.elements.watermark;

import java.util.ArrayList;
import java.util.List;

public class WatermarkRow {
    private final String mainIcon;
    private final List<WatermarkItem> items = new ArrayList<>();

    public WatermarkRow(String mainIcon) {
        this.mainIcon = mainIcon;
    }

    public void add(WatermarkItem item) {
        items.add(item);
    }

    public void clear() {
        items.clear();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public String getMainIcon() {
        return mainIcon;
    }

    public List<WatermarkItem> getItems() {
        return items;
    }
}
