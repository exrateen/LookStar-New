package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.restriction.ModuleVisibilityRule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

@ModuleMetadata(name = "AutoInvis", description = "Автоматически выпивает зелье невидимости из хотбара", category = ModuleCategory.UTILITIES)
public class AutoInvisModule extends ClientModule {

    private int oldSlot = -1;
    private boolean drinking = false;

    public AutoInvisModule() {
        this.restriction = new ModuleVisibilityRule("funtime", "Unknown", "singleplayer");
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;

        if (mc.player == null || mc.player.getAbilities().instabuild) return;

        MobEffectInstance invisEffect = mc.player.getEffect(MobEffects.INVISIBILITY);
        boolean hasInvis = invisEffect != null;
        boolean shouldDrink = !hasInvis || (invisEffect.getDuration() <= 20);

        if (shouldDrink && !drinking) {
            int potionSlot = findInvisPotionInHotbar();

            if (potionSlot != -1) {
                Inventory inv = mc.player.getInventory();
                oldSlot = inv.getSelectedSlot();
                inv.setSelectedSlot(potionSlot);
                drinking = true;
            }
        }

        if (drinking) {
            ItemStack held = mc.player.getMainHandItem();
            if (!hasInvis && isInvisPotion(held)) {
                mc.options.keyUse.setDown(true);
            } else {
                stopDrinking(mc);
            }
        }
    }

    private void stopDrinking(Minecraft mc) {
        if (mc.player == null) return;

        mc.options.keyUse.setDown(false);

        if (oldSlot != -1) {
            mc.player.getInventory().setSelectedSlot(oldSlot);
            oldSlot = -1;
        }
        drinking = false;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (drinking) {
            stopDrinking(Minecraft.getInstance());
        }
    }

    private int findInvisPotionInHotbar() {
        if (mc.player == null) return -1;

        Inventory inv = mc.player.getInventory();

        for (int i = 0; i < 9; i++) {
            ItemStack stack = inv.getItem(i);
            if (isInvisPotion(stack)) {
                return i;
            }
        }
        return -1;
    }

    private boolean isInvisPotion(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(Items.POTION)) return false;

        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents == null) return false;

        return contents.potion()
                .map(potion -> potion.equals(Potions.INVISIBILITY) || potion.equals(Potions.LONG_INVISIBILITY))
                .orElse(false);
    }
}
