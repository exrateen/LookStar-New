package dev.lookstar.client.module.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.lookstar.client.module.setting.ModuleSetting;

import java.awt.*;
import java.util.function.Supplier;

public class ColorSetting extends ModuleSetting {
    private int color;
    private boolean rainbow;

    public ColorSetting(String name, Color defaultColor) {
        super(name);
        this.color = defaultColor.getRGB();
        this.rainbow = false;
    }

    public Color getColor() {
        return new Color(color, true);
    }

    public int getColorARGB() {
        return this.color;
    }

    public void setColorARGB(int argb) {
        this.color = argb;
        triggerSave();
    }

    public void setColor(Color color) {
        this.color = color.getRGB();
        triggerSave();
    }

    @Override
    public JsonElement save() {
        JsonObject obj = new JsonObject();
        obj.addProperty("color", Integer.toHexString(color));
        obj.addProperty("rainbow", rainbow);
        return obj;
    }

    @Override
    public void load(JsonElement element) {
        if (element.isJsonObject()) {
            JsonObject obj = element.getAsJsonObject();
            if (obj.has("color")) {
                try {
                    this.color = (int) Long.parseLong(obj.get("color").getAsString(), 16);
                } catch (NumberFormatException e) {
                    this.color = -1;
                }
            }
            if (obj.has("rainbow")) {
                this.rainbow = obj.get("rainbow").getAsBoolean();
            }
        }
    }

    public boolean isRainbow() {
        return this.rainbow;
    }

    @Override
    public ColorSetting setVisible(Supplier<Boolean> visibility) {
        setVisibilitySupplier(visibility);
        return this;
    }

    public void setRainbow(boolean rainbow) {
        this.rainbow = rainbow;
        triggerSave();
    }
}
