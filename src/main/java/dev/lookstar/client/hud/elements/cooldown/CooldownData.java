package dev.lookstar.client.hud.elements.cooldown;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

public class CooldownData {
    private static final Minecraft mc = Minecraft.getInstance();

    private String text = "0:05";
    private String lastText = "0:05";
    private long lastAnim = System.currentTimeMillis();
    private Component displayName = Component.literal("");
    private int seconds = 0;

    public void update(ItemCooldowns cooldowns, Component name, ItemStack stack) {
        this.displayName = name;

        try {
            var group = cooldowns.getCooldownGroup(stack);
            var entries = cooldowns.cooldowns;
            var cooldown = entries.get(group);

            if (!(cooldown instanceof ItemCooldowns.CooldownInstance instance)) {
                return;
            }

            float delta = mc.getDeltaTracker().getGameTimeDeltaTicks();
            float currentTicks = cooldowns.tickCount + delta;
            float remainingTicks = instance.endTime - currentTicks;

            if (remainingTicks <= 0) {
                seconds = 0;
                text = "0:00";
                return;
            }

            float remainingSeconds = remainingTicks / 20.0f;
            int totalSeconds = (int) Math.ceil(remainingSeconds);

            int minutes = totalSeconds / 60;
            int secs = totalSeconds % 60;

            String newText = String.format("%d:%02d", minutes, secs);

            if (!newText.equals(text)) {
                lastText = text;
                text = newText;
                lastAnim = System.currentTimeMillis();
            }

            seconds = totalSeconds;

        } catch (Exception ignored) {
        }
    }

    public String getText() {
        return text;
    }

    public String getLastText() {
        return lastText;
    }

    public long getLastAnim() {
        return lastAnim;
    }

    public Component getDisplayName() {
        return displayName;
    }

    public int getSeconds() {
        return seconds;
    }
}
