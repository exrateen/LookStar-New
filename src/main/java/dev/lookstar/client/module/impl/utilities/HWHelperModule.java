package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.utilities.macro.ItemMacroModule;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import net.minecraft.world.item.Items;

@ModuleMetadata(name = "HWHelper", description = "Быстро использует предметы HolyWorld по горячим клавишам", category = ModuleCategory.UTILITIES)
public class HWHelperModule extends ItemMacroModule {

    public HWHelperModule() {
        this.restriction = new ModuleVisibilityRule("holyworld", "Unknown", "singleplayer");
        registerItemMacro(Items.SNOWBALL, "Ком снега", 90);
        registerItemMacro(Items.NETHER_STAR, "Стан", 88);
        registerShulkerMacro();
        registerItemMacro(Items.PRISMARINE_SHARD, "Взрывная трапка", 86);
        registerItemMacro(Items.POPPED_CHORUS_FRUIT, "Трапка", 66);
        registerItemMacro(Items.FIRE_CHARGE, "Взрывная штучка", 78);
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