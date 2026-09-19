package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.ItemCooldownDecorationEvent;
import dev.lookstar.client.event.payload.render.RenderItemUnderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;

import java.awt.*;
import java.util.Locale;
import java.util.Map;

@ModuleMetadata(name = "CooldownOverlay", description = "Показывает кулдауны предметов прямо на иконках", category = ModuleCategory.PVP)
public class CooldownOverlayModule extends ClientModule {

    public BooleanSetting shadow = new BooleanSetting("Shadow", true);
    public NumberSetting scale = new NumberSetting("Размер", 0.1, 0.85, 1.5);
    public ModeSetting colorMode = new ModeSetting("Режим цвета", "Кастомный", "Кастомный", "По кулдауну");
    public ColorSetting textColor = new ColorSetting("Цвет", new Color(255, 255, 255, 255)).setVisible(() -> colorMode.is("Кастомный"));;;


    public CooldownOverlayModule() {
        addSettings(shadow, scale, colorMode, textColor);
    }

    @SubscribeEvent
    public void onItemCooldownDecoration(ItemCooldownDecorationEvent event) {
        if (event.getPhase() == ItemCooldownDecorationEvent.Phase.POST) {
            renderCooldown(event.getGraphics(), event.getFont(), event.getStack(), event.getX(), event.getY());
        }
    }

    @SubscribeEvent
    public void onRenderItemUnder(RenderItemUnderEvent event) {

        if (event.getPhase() != RenderItemUnderEvent.Phase.POST) {
            return;
        }


        renderCooldown(event.getGuiGraphics(), mc.font, event.getItemStack(), event.getX(), event.getY());
    }

    private void renderCooldown(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {

        if (stack == null || stack.isEmpty()) {
            return;
        }

        if (mc.player == null) {
            return;
        }

        ItemCooldowns cooldowns = mc.player.getCooldowns();

        if (!cooldowns.isOnCooldown(stack)) {
            return;
        }

        Identifier group = cooldowns.getCooldownGroup(stack);

        Map<Identifier, ?> entries = cooldowns.cooldowns;

        Object cooldownInstance = entries.get(group);

        if (!(cooldownInstance instanceof ItemCooldowns.CooldownInstance instance)) {
            return;
        }

        float frameDelta = mc.getDeltaTracker().getGameTimeDeltaTicks();
        float currentTicks = (float) cooldowns.tickCount + frameDelta;
        float remainingTicks = (float) instance.endTime - currentTicks;
        float totalTicks = (float) instance.endTime - instance.startTime;

        if (remainingTicks <= 0) {
            return;
        }

        float seconds = remainingTicks / 20.0f;

        float progress = remainingTicks / totalTicks;

        int color = colorMode.is("Кастомный") ? textColor.getColor().getRGB() : getCooldownColor(progress);

        float textScale = scale.getValue();

        String text = formatTime(seconds);

        graphics.pose().pushMatrix();

        graphics.pose().translate((float) x + 1.0f, (float) y + 1.0f);

        graphics.pose().scale(textScale, textScale);

        graphics.drawString(font, text, 0, 0, color, shadow.isEnabled());

        graphics.pose().popMatrix();
    }

    private int getCooldownColor(float progress) {

        progress = Math.max(0.0f, Math.min(1.0f, progress));

        int red;
        int green;

        if (progress > 0.5f) {

            float local = (progress - 0.5f) / 0.5f;

            red = 255;

            green = (int) (255 * (1.0f - local));

        } else {

            float local = progress / 0.5f;

            red = (int) (255 * local);

            green = 255;
        }

        return new Color(red, green, 0).getRGB();
    }

    private String formatTime(float seconds) {

        if (seconds >= 9.95f) {
            return String.format(Locale.US, "%d", (int) Math.ceil(seconds));
        }

        return String.format(Locale.US, "%.1f", seconds);
    }
}
