package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.utilities.macro.ItemMacroModule;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import net.minecraft.world.item.Items;

@ModuleMetadata(name = "FTHelper", description = "Быстро использует выбранные предметы FunTime по горячим клавишам", category = ModuleCategory.UTILITIES)
public class FTHelperModule extends ItemMacroModule {

    public FTHelperModule() {
        this.restriction = new ModuleVisibilityRule("funtime", "singleplayer", "Unknown", "thunderhack", "space-times", "skytime", "funsky", "gulpvp");
        registerItemMacro(Items.SUGAR, "Явная пыль", 85);
        registerItemMacro(Items.ENDER_EYE, "Дезка", 82);
        registerItemMacro(Items.NETHERITE_SCRAP, "Трапка", 84);
        registerItemMacro(Items.DRIED_KELP, "Пласт", 75);
        registerItemMacro(Items.SNOWBALL, "Снежок", 71);
        registerItemMacro(Items.PHANTOM_MEMBRANE, "Божья Аура", 74);
        registerItemMacro(Items.CHORUS_FRUIT, "Хорус", 89);
        registerItemMacro(Items.ENDER_PEARL, "Эндер Жемчуг", 72);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent e) {
        if (!this.isState()) return;
        if (e.getStage() == LocalPlayerTickEvent.Stage.PRE) {
            handleMacroTick();
        } else if (e.getStage() == LocalPlayerTickEvent.Stage.POST) {
            releaseMacroKeys();
        }
    }
}
