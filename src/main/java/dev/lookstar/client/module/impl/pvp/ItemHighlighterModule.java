package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HotbarRenderEvent;
import dev.lookstar.client.event.payload.render.RenderItemUnderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.awt.*;
import java.util.HashMap;
import java.util.Map;

@ModuleMetadata(name = "ItemHighlighter", description = "Подсвечивает важные предметы под их текстурой везде (включая мешочки и хотбар)", category = ModuleCategory.PVP)
public class ItemHighlighterModule extends ClientModule {

    private final Map<Item, ItemConfig> trackedItems = new HashMap<>();

    public ItemHighlighterModule() {
        addTrackedItem(Items.ENDER_EYE, "Дезка", new Color(0, 255, 200, 100));
        addTrackedItem(Items.FIRE_CHARGE, "Смерч", new Color(255, 80, 0, 100));
        addTrackedItem(Items.SUGAR, "Явка", new Color(240, 240, 255, 100));
        addTrackedItem(Items.TOTEM_OF_UNDYING, "Тотем", new Color(255, 200, 0, 100));
        addTrackedItem(Items.EXPERIENCE_BOTTLE, "Опыт", new Color(0, 255, 0, 100));
        addTrackedItem(Items.NETHERITE_SCRAP, "Трапка", new Color(80, 50, 50, 110));
        addTrackedItem(Items.DRIED_KELP, "Пласт", new Color(40, 100, 40, 100));
        addTrackedItem(Items.GOLDEN_APPLE, "Яблоко", new Color(255, 230, 100, 90));
        addTrackedItem(Items.ENCHANTED_GOLDEN_APPLE, "Чарка", new Color(255, 0, 255, 90));
        addTrackedItem(Items.CHORUS_FRUIT, "Плод хоруса", new Color(180, 70, 180, 100));
        addTrackedItem(Items.ENDER_PEARL, "Пёрка", new Color(0, 150, 150, 100));
        addTrackedItem(Items.SNOWBALL, "Снежок", new Color(200, 230, 255, 90));
        addTrackedItem(Items.POPPED_CHORUS_FRUIT, "Трапка HW", new Color(140, 50, 140, 100));
        addTrackedItem(Items.NETHER_STAR, "Стан", new Color(255, 255, 255, 110));
        addTrackedItem(Items.JACK_O_LANTERN, "Тыква", new Color(255, 120, 0, 90));
        addTrackedItem(Items.PRISMARINE_SHARD, "Трапка HW 2", new Color(100, 200, 200, 100));
        addTrackedItem(Items.WIND_CHARGE, "Заряд ветра", new Color(150, 200, 255, 100));
    }

    private void addTrackedItem(Item item, String name, Color defaultColor) {
        ItemConfig config = new ItemConfig(
                new BooleanSetting(name, true),
                new ColorSetting(name + " Цвет", defaultColor)
        );
        trackedItems.put(item, config);
        addSettings(config.enabled, config.color);
    }

    @SubscribeEvent
    public void onRenderItemUnder(RenderItemUnderEvent event) {

        if (event.getPhase() != RenderItemUnderEvent.Phase.PRE) {
            return;
        }
        if (mc.screen == null) return;

        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || event.getGuiGraphics() == null) return;

        ItemConfig config = trackedItems.get(stack.getItem());
        if (config != null && config.enabled.isEnabled()) {
            int x = event.getX();
            int y = event.getY();
            event.getGuiGraphics().fill(x, y, x + 16, y + 16, config.color.getColor().getRGB());
        }
    }

    @SubscribeEvent
    public void onRenderHotbar(HotbarRenderEvent event) {
        Player player = mc.player;
        if (player == null || event.getGuiGraphics() == null) return;

        int midX = event.getGuiGraphics().guiWidth() / 2;
        int y = event.getGuiGraphics().guiHeight() - 16 - 3;

        for (int m = 0; m < 9; ++m) {
            ItemStack stack = player.getInventory().getItem(m);
            if (stack.isEmpty()) continue;

            ItemConfig config = trackedItems.get(stack.getItem());
            if (config != null && config.enabled.isEnabled()) {
                int x = midX - 90 + m * 20 + 2; // Точная ванильная координата 'n'
                event.getGuiGraphics().fill(x, y, x + 16, y + 16, config.color.getColor().getRGB());
            }
        }

        ItemStack offhandStack = player.getOffhandItem();
        if (!offhandStack.isEmpty()) {
            ItemConfig config = trackedItems.get(offhandStack.getItem());
            if (config != null && config.enabled.isEnabled()) {
                HumanoidArm oppositeArm = player.getMainArm().getOpposite();
                int offhandX;

                if (oppositeArm == HumanoidArm.LEFT) {
                    offhandX = midX - 91 - 26;
                } else {
                    offhandX = midX + 91 + 10;
                }

                event.getGuiGraphics().fill(offhandX, y, offhandX + 16, y + 16, config.color.getColor().getRGB());
            }
        }
    }

    public record ItemConfig(BooleanSetting enabled, ColorSetting color) {
    }
}