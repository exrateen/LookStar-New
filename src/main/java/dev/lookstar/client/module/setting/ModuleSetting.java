package dev.lookstar.client.module.setting;

import com.google.gson.JsonElement;
import dev.lookstar.client.LookStarClient;

import java.util.function.Supplier;

public abstract class ModuleSetting {
    private String name;
    private Supplier<Boolean> visibility = () -> true;

    public ModuleSetting(String name) {
        this.name = name;
    }

    public abstract ModuleSetting setVisible(Supplier<Boolean> visibility);

    protected void setVisibilitySupplier(Supplier<Boolean> visibility) {
        this.visibility = visibility;
    }

    public boolean isVisible() {
        return visibility.get();
    }

    protected void triggerSave() {
        if (LookStarClient.getInstance().getConfigManager() != null) {
            LookStarClient.getInstance().getConfigManager().saveCurrentConfig();
        }
    }

    public abstract JsonElement save();
    public abstract void load(JsonElement element);

    public String getName() { return this.name; }
    public void setName(final String name) { this.name = name; }
}