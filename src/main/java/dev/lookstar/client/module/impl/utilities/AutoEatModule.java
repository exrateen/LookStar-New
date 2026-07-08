package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

@ModuleMetadata(name = "AutoEat", description = "Автоматически ест подходящую еду при низком голоде", category = ModuleCategory.UTILITIES)
public class AutoEatModule extends ClientModule {

    private final NumberSetting hungerThreshold = new NumberSetting("Порог срабатывания", 1.0, 16.0, 20.0);

    private int oldSlot = -1;
    private boolean eating = false;

    public AutoEatModule() {
        this.restriction = new ModuleVisibilityRule("oremine", "funtime", "Unknown", "singleplayer");
        addSettings(hungerThreshold);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;

        if (mc.player == null || mc.player.getAbilities().instabuild) return;

        int currentHunger = mc.player.getFoodData().getFoodLevel();

        if (currentHunger <= hungerThreshold.getValue() && !eating) {
            int foodSlot = findFoodInHotbar();

            if (foodSlot != -1) {
                oldSlot = mc.player.getInventory().getSelectedSlot();
                mc.player.getInventory().setSelectedSlot(foodSlot);
                eating = true;
            }
        }

        if (eating) {
            ItemStack held = mc.player.getMainHandItem();
            if (currentHunger < 20 && !held.isEmpty() && held.has(DataComponents.FOOD)) {
                mc.options.keyUse.setDown(true);
            } else {
                stopEating(mc);
            }
        }
    }

    private void stopEating(Minecraft mc) {
        mc.options.keyUse.setDown(false);
        if (oldSlot != -1 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(oldSlot);
            oldSlot = -1;
        }
        eating = false;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (eating) {
            stopEating(Minecraft.getInstance());
        }
    }

    private int findFoodInHotbar() {
        if (mc.player == null) return -1;


        for (int i = 0; i < 9; i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (!stack.isEmpty() && stack.has(DataComponents.FOOD)) {
                return i;
            }
        }
        return -1;
    }
}
