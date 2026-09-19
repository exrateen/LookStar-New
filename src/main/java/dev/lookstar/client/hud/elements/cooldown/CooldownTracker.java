package dev.lookstar.client.hud.elements.cooldown;

import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class CooldownTracker {
    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};

    private final Minecraft mc = Minecraft.getInstance();

    private final Map<Item, Animation> itemAnimations = new LinkedHashMap<>();
    private final Map<Item, CooldownData> cachedData = new LinkedHashMap<>();
    private final Set<Item> activeItems = new HashSet<>();

    private int exampleIndex = 0;
    private long lastExampleChange = 0;

    public void update() {
        if (mc.player == null) return;
        ItemCooldowns manager = mc.player.getCooldowns();
        activeItems.clear();

        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++)
            processItem(mc.player.getInventory().getItem(i), manager);
        processItem(mc.player.getOffhandItem(), manager);

        if (activeItems.isEmpty() && System.currentTimeMillis() - lastExampleChange >= 1500) {
            exampleIndex = (exampleIndex + 1) % EXAMPLES.length;
            lastExampleChange = System.currentTimeMillis();
        }
    }

    private void processItem(ItemStack stack, ItemCooldowns manager) {
        if (stack.isEmpty() || !manager.isOnCooldown(stack)) {
            return;
        }
        Item item = stack.getItem();
        activeItems.add(item);
        cachedData.computeIfAbsent(item, k -> new CooldownData()).update(manager, stack.getHoverName(), stack);
    }

    public boolean isEmpty() {
        return activeItems.isEmpty();
    }

    public Set<Item> getActiveItems() {
        return activeItems;
    }

    public CooldownData getData(Item item) {
        return cachedData.get(item);
    }

    public Item getExampleItem() {
        return EXAMPLES[exampleIndex];
    }

    public float getAnimation(Item item) {
        return (float) itemAnimations.computeIfAbsent(item, k -> {
            Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);
            anim.start();
            return anim;
        }).getOutput();
    }

    public float getRequiredHeight(boolean exampleShown) {
        return 25 + (exampleShown ? 14 : activeItems.size() * 14);
    }
}
