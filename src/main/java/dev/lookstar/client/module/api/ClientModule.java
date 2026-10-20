package dev.lookstar.client.module.api;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.ModuleSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

 
public abstract class ClientModule {
    protected static final Minecraft mc = Minecraft.getInstance();
    private final String name;
    private final String desc;
    private final ModuleCategory category;
    private final List<ModuleSetting> settings = new ArrayList<>();
    protected ModuleVisibilityRule restriction = new ModuleVisibilityRule();
    private boolean extended;
    private boolean state;

    public ClientModule() {
        ModuleMetadata moduleInfo = this.getClass().getAnnotation(ModuleMetadata.class);
        Objects.requireNonNull(moduleInfo, "ModuleMetadata cannot be null");
        this.name = moduleInfo.name();
        this.desc = moduleInfo.description();
        this.category = moduleInfo.category();
    }

    public int getKeyCode() {
        for (ModuleSetting s : settings) {
            if (s instanceof KeyBindSetting b) {
                return b.getKeyCode();
            }
        }
        return 0;
    }

    public void addSettings(ModuleSetting... settings) {
        this.settings.addAll(Arrays.asList(settings));
    }

    public void setStateSilently(boolean state) {
        if (this.state == state) {
            return;
        }
        this.state = state;
        if (this.state) {
            LookStarClient.getInstance().getEventBus().subscribe(this);
        } else {
            try {
                LookStarClient.getInstance().getEventBus().unsubscribe(this);
            } catch (Exception ignored) {
            }
        }
    }

    public void onEnable() {
        LookStarClient.getInstance().getEventBus().subscribe(this);
    }

    public void onDisable() {
        try {
            LookStarClient.getInstance().getEventBus().unsubscribe(this);
        } catch (Exception ignored) {
        }
    }

    public void toggle() {
        setState(!state);
    }

    public ModuleSetting getSetting(String name) {
        return settings.stream().filter(s -> s.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    public boolean isVisibleInGui() {
        return restriction.isVisible();
    }

    public String getName() {
        return this.name;
    }

    public String getDesc() {
        // Описания переводимы через en_us.lang / ru_ru.lang (ключ lookstar.module.<имя>.desc),
        // при отсутствии ключа показывается текст из аннотации модуля
        return TranslationManager.translatePresent(descKey(), this.desc);
    }

    private String descKey() {
        return "lookstar.module." + TranslationManager.toAsciiKey(this.name) + ".desc";
    }

    public ModuleCategory getCategory() {
        return this.category;
    }

    public List<ModuleSetting> getSettings() {
        return this.settings;
    }

    public ModuleVisibilityRule getRestriction() {
        return this.restriction;
    }

    public void setRestriction(final ModuleVisibilityRule restriction) {
        this.restriction = restriction;
    }

    public boolean isExtended() {
        return this.extended;
    }

    public void setExtended(final boolean extended) {
        this.extended = extended;
    }

    public boolean isState() {
        return this.state;
    }

    public void setState(boolean state) {
        if (this.state == state) {
            return;
        }
        if (state && restriction.isVisible()) {
            return;
        }
        this.state = state;
        if (this.state) {
            onEnable();
        } else {
            onDisable();
        }

        ModuleEffectHandler.handle(this, this.state);

        if (LookStarClient.isInitialized() && LookStarClient.getInstance().getConfigManager() != null && !LookStarClient.getInstance().getConfigManager().isLoading()) {
            LookStarClient.getInstance().getConfigManager().saveCurrentConfig();
        }
    }
}
