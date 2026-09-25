package dev.lookstar.client.module.setting.impl;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.lookstar.client.module.setting.ModuleSetting;

import java.util.Arrays;
import java.util.function.Supplier;

public class ModeSetting extends ModuleSetting {
    private final String[] modes;
    private String currentMode;
    private int index;

    public ModeSetting(String name, String defaultMode, String... modes) {
        super(name);
        this.modes = modes;
        this.currentMode = defaultMode;
        this.index = Arrays.asList(modes).indexOf(defaultMode);
    }

    public void next() {
        index = (index + 1) % modes.length;
        currentMode = modes[index];
    }

    @Override
    public JsonElement save() {
        return new JsonPrimitive(currentMode);
    }

    @Override
    public void load(JsonElement element) {
        this.currentMode = element.getAsString();
        this.index = Arrays.asList(modes).indexOf(currentMode);
        if (this.index == -1) this.index = 0;
    }

    @Override
    public ModeSetting setVisible(Supplier<Boolean> visibility) {
        setVisibilitySupplier(visibility);
        return this;
    }

    public boolean is(String mode) {
        return this.currentMode.equalsIgnoreCase(mode);
    }

    public String[] getModes() {
        return this.modes;
    }

    public String getCurrentMode() {
        return this.currentMode;
    }

    public void setCurrentMode(final String currentMode) {
        this.currentMode = currentMode;
        this.index = Arrays.asList(modes).indexOf(currentMode);
        if (this.index == -1) this.index = 0;
        triggerSave();
    }
}
