package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.item.ItemMaxStackSizeEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

@ModuleMetadata(name = "FixPotions", description = "Позволяет складывать зелья в стаки до 64", category = ModuleCategory.UTILITIES)
public class FixPotionsModule extends ClientModule {

    @SubscribeEvent
    public void onItemMaxStackSize(ItemMaxStackSizeEvent event) {
        Item item = event.getItem();

        if (item == Items.POTION || item == Items.SPLASH_POTION || item == Items.LINGERING_POTION) {
            event.setMaxStackSize(64);
        }
    }
}