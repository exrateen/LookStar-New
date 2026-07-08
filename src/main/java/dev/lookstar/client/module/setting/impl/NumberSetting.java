package dev.lookstar.client.module.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.lookstar.client.module.setting.ModuleSetting;

import java.util.function.Supplier;

public class NumberSetting extends ModuleSetting {
    private double min;
    private double max;
    private double current;

    public NumberSetting(String name, double min, double current, double max) {
        super(name);
        this.min = min;
        this.current = current;
        this.max = max;
    }

    public float getValue() {
        return (float) current;
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(current);
    }

    @Override
    public void load(JsonElement element) {
        this.current = element.getAsDouble();
    }

    public double getMin() {
        return this.min;
    }

    public void setMin(final double min) {
        this.min = min;
    }

    public double getMax() {
        return this.max;
    }

    public void setMax(final double max) {
        this.max = max;
    }

    public double getCurrent() {
        return this.current;
    }

    public void setCurrent(final double current) {
        this.current = current;
    }

    @Override
    public NumberSetting setVisible(Supplier<Boolean> visibility) {
        setVisibilitySupplier(visibility);
        return this;
    }
}
