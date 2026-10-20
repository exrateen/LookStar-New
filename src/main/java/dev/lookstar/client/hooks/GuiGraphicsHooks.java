package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ItemCooldownDecorationEvent;
import dev.lookstar.client.event.payload.render.RenderItemUnderEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

public final class GuiGraphicsHooks {

    private GuiGraphicsHooks() {
    }

    public static void renderItemStart(@Nullable GuiGraphics graphics, @Nullable ItemStack stack, int x, int y) {
        if (!LookStarClient.isInitialized() || graphics == null || stack == null || stack.isEmpty()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new RenderItemUnderEvent(graphics, stack, x, y, RenderItemUnderEvent.Phase.PRE));
    }

    public static void renderItemEnd(@Nullable GuiGraphics graphics, @Nullable ItemStack stack, int x, int y) {
        if (!LookStarClient.isInitialized() || graphics == null || stack == null || stack.isEmpty()) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new RenderItemUnderEvent(graphics, stack, x, y, RenderItemUnderEvent.Phase.POST));
    }

    public static void decorationsStart(@Nullable GuiGraphics graphics, @Nullable Font font, @NonNull ItemStack stack, int x, int y) {
        if (!LookStarClient.isInitialized() || graphics == null || font == null) {
            return;
        }

        LookStarClient.getInstance().getEventBus().post(new ItemCooldownDecorationEvent(graphics, font, stack, x, y, ItemCooldownDecorationEvent.Phase.PRE));
    }

    public static void decorationsEnd(@Nullable GuiGraphics graphics, @Nullable Font font, @NonNull ItemStack stack, int x, int y) {
        if (!LookStarClient.isInitialized() || graphics == null || font == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getCooldowns().isOnCooldown(stack)) {
            LookStarClient.getInstance().getEventBus().post(new ItemCooldownDecorationEvent(graphics, font, stack, x, y, ItemCooldownDecorationEvent.Phase.POST));
        }
    }
}
