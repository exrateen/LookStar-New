package dev.lookstar.client.module.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.lookstar.client.module.setting.ModuleSetting;

import java.util.function.Supplier;

public class BooleanSetting extends ModuleSetting {
    private boolean enabled;

    public BooleanSetting(String name, boolean defaultValue) {
        super(name);
        this.enabled = defaultValue;
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(enabled);
    }

    @Override
    public void load(JsonElement element) {
        this.enabled = element.getAsBoolean();
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    public void setEnabled(final boolean enabled) {
        this.enabled = enabled;
        triggerSave();
    }

    @Override
    public BooleanSetting setVisible(Supplier<Boolean> visibility) {
        setVisibilitySupplier(visibility);
        return this;
    }
}
