package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;

@ModuleMetadata(name = "MacePredictor", description = "Подсвечивает булаву в хотбаре по серверному кулдауну", category = ModuleCategory.PVP)
public class MacePredictorModule extends ClientModule {

    private final float[] progress = new float[9];

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (mc.options.hideGui) return;
        LocalPlayer player = mc.player;
        if (player == null || !this.isState()) return;

        GuiGraphics graphics = event.getContext();

        int midX = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() - 16 - 3;

        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getItem(i);

            if (!stack.isEmpty() && stack.is(Items.MACE)) {
                progress[i] = getReadyProgress(stack);

                int x = midX - 90 + i * 20 + 2;
                renderMaceHighlight(graphics, x, y, progress[i]);

            } else {
                progress[i] = 0.0f;
            }
        }
    }

    private float getReadyProgress(ItemStack stack) {
        LocalPlayer player = mc.player;
        if (player == null) return 1.0f;

        ItemCooldowns cooldowns = player.getCooldowns();

        if (!cooldowns.isOnCooldown(stack)) {
            return 1.0f;
        }

        Identifier group = cooldowns.getCooldownGroup(stack);

        Map<Identifier, ?> entries = cooldowns.cooldowns;
        Object cooldownInstance = entries.get(group);

        if (!(cooldownInstance instanceof ItemCooldowns.CooldownInstance instance)) {
            return 1.0f;
        }

        float frameDelta = mc.getDeltaTracker().getGameTimeDeltaTicks();
        float currentTicks = (float) cooldowns.tickCount + frameDelta;
        float remainingTicks = (float) instance.endTime - currentTicks;
        float totalTicks = (float) instance.endTime - instance.startTime;

        if (remainingTicks <= 0 || totalTicks <= 0) {
            return 1.0f;
        }

        float elapsedProgress = remainingTicks / totalTicks;
        return Mth.clamp(1.0f - elapsedProgress, 0.0f, 1.0f);
    }

    private void renderMaceHighlight(GuiGraphics graphics, int x, int y, float factor) {
        int r, g, b;

        float subFactor;
        if (factor < 0.5f) {
            subFactor = factor * 2.0f;

            r = 255;
            g = (int) Mth.lerp(subFactor, 50.0f, 255.0f);
        } else {
            subFactor = (factor - 0.5f) * 2.0f;

            r = (int) Mth.lerp(subFactor, 255.0f, 50.0f);
            g = 255;
        }
        b = 50;

        int alpha = 100;
        int color = ColorUtil.getColor(r, g, b, alpha);

        graphics.fill(x, y, x + 16, y + 16, color);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        for (int i = 0; i < 9; i++) {
            progress[i] = 0.0f;
        }
    }
}

//package dev.lookstar.client.module.impl.pvp;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.util.color.ColorUtil;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.util.Mth;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//
//@ModuleMetadata(name = "MacePredictor", description = "Подсвечивает булаву в хотбаре и отслеживает время удержания", category = ModuleCategory.PVP)
//public class MacePredictorModule extends ClientModule {
//
//    private final float[] progress = new float[9];
//    private final long[] handActiveTime = new long[9];
//    private long lastTime = System.currentTimeMillis();
//
//    @SubscribeEvent
//    public void onRender2D(HudRenderEvent event) {
//        if (mc.options.hideGui) return;
//        Player player = mc.player;
//        if (player == null || !this.isState()) return;
//
//        long now = System.currentTimeMillis();
//        float delta = (now - lastTime) / 1000.0f;
//        lastTime = now;
//
//        int midX = event.getContext().guiWidth() / 2;
//        int y = event.getContext().guiHeight() - 16 - 3;
//
//        int selectedSlot = player.getInventory().getSelectedSlot();
//
//        for (int i = 0; i < 9; i++) {
//            ItemStack stack = player.getInventory().getItem(i);
//
//            if (!stack.isEmpty() && stack.is(Items.MACE)) {
//                if (selectedSlot == i) {
//                    if (handActiveTime[i] == 0) {
//                        handActiveTime[i] = now;
//                    }
//
//                    if (now - handActiveTime[i] >= 500) {
//                        progress[i] = Math.min(1.0f, progress[i] + delta * 4.0f);
//                    } else {
//                        progress[i] = Math.max(0.0f, progress[i] - delta * 4.0f);
//                    }
//                } else {
//                    handActiveTime[i] = 0;
//                    progress[i] = Math.max(0.0f, progress[i] - delta * 4.0f);
//                }
//
//                int x = midX - 90 + i * 20 + 2;
//                renderMaceHighlight(event.getContext(), x, y, progress[i]);
//
//            } else {
//                progress[i] = 0.0f;
//                handActiveTime[i] = 0;
//            }
//        }
//    }
//
//    private void renderMaceHighlight(GuiGraphics graphics, int x, int y, float factor) {
//        int r, g, b;
//
//        float subFactor;
//        if (factor < 0.5f) {
//            subFactor = factor * 2.0f;
//
//            r = 255;
//            g = (int) Mth.lerp(subFactor, 50.0f, 255.0f);
//        } else {
//            subFactor = (factor - 0.5f) * 2.0f;
//
//            r = (int) Mth.lerp(subFactor, 255.0f, 50.0f);
//            g = 255;
//        }
//        b = 50;
//
//        int alpha = 100;
//        int color = ColorUtil.getColor(r, g, b, alpha);
//
//        graphics.fill(x, y, x + 16, y + 16, color);
//    }
//
//    @Override
//    public void onEnable() {
//        super.onEnable();
//        lastTime = System.currentTimeMillis();
//        for (int i = 0; i < 9; i++) {
//            progress[i] = 0.0f;
//            handActiveTime[i] = 0;
//        }
//    }
//}
