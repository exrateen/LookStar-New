package dev.lookstar.client.hud.elements.cooldown;

import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CooldownTracker {
    private static final Item[] EXAMPLES = {Items.ENDER_PEARL, Items.CHORUS_FRUIT, Items.MACE};

    private static final long ROW_ANIMATION_MS = 150;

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

        Map<Item, Animation> snapshot = new LinkedHashMap<>(itemAnimations);
        for (Map.Entry<Item, Animation> entry : snapshot.entrySet()) {
            Item item = entry.getKey();
            Animation anim = entry.getValue();
            if (activeItems.contains(item)) {
                anim.start();
            } else {
                anim.reverse();
                if (anim.isFinished() && anim.getOutput() <= 0.01f) {
                    itemAnimations.remove(item);
                    cachedData.remove(item);
                }
            }
        }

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
        initAnimation(item);
    }

    private void initAnimation(Item item) {
        if (itemAnimations.containsKey(item)) return;
        Animation anim = new Animation(ROW_ANIMATION_MS, Easing.CUBIC_IN_OUT);
        anim.start();
        itemAnimations.put(item, anim);
    }

    public boolean isEmpty() {
        return activeItems.isEmpty();
    }

    public Set<Item> getActiveItems() {
        return activeItems;
    }

    public List<Item> getVisibleItems() {
        List<Item> visible = new ArrayList<>();
        for (Item item : activeItems) {
            if (getAnimation(item) > 0.01f) visible.add(item);
        }
        for (Map.Entry<Item, Animation> entry : itemAnimations.entrySet()) {
            Item item = entry.getKey();
            if (!activeItems.contains(item) && entry.getValue().getOutput() > 0.01f) {
                visible.add(item);
            }
        }
        return visible;
    }

    public CooldownData getData(Item item) {
        return cachedData.get(item);
    }

    public Item getExampleItem() {
        return EXAMPLES[exampleIndex];
    }

    public float getAnimation(Item item) {
        Animation anim = itemAnimations.get(item);
        return anim == null ? 0f : (float) anim.getOutput();
    }
}