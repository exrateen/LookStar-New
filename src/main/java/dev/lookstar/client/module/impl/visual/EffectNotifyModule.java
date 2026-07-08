package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;

@ModuleMetadata(name = "EffectNotify", description = "Предупреждает, когда важные эффекты скоро закончатся", category = ModuleCategory.VISUAL)
public class EffectNotifyModule extends ClientModule {

    static final int ICON_SIZE = 16;
    static final float OFFSET_X = 15.0f;
    static final int SHOW_THRESHOLD = 100;
    final List<EffectEntry> activeEffects = new ArrayList<>();

    @SubscribeEvent
    public void onRender2D(HudRenderEvent event) {
        if (mc.player == null || mc.options.hideGui) return;

        GuiGraphics context = event.getContext();
        updateEffects();

        int centerX = context.guiWidth() / 2;
        int centerY = context.guiHeight() / 2;

        float currentYOffset = 0;
        for (EffectEntry entry : activeEffects) {
            entry.updateAnimation();
            if (entry.alpha > 0.001f) {
                renderIcon(context, entry, centerX + OFFSET_X, centerY + currentYOffset);
                currentYOffset += (ICON_SIZE + 4) * entry.alpha;
            }
        }
    }

    private void renderIcon(GuiGraphics context, EffectEntry entry, float x, float y) {
        Identifier effectId = BuiltInRegistries.MOB_EFFECT.getKey(entry.effectRef.value());
        if (effectId == null) return;


        Identifier texturePath = Identifier.fromNamespaceAndPath(effectId.getNamespace(), "textures/mob_effect/" + effectId.getPath() + ".png");

        Matrix3x2fStack matrices = context.pose();
        matrices.pushMatrix();
        matrices.translate(x, y);

        float pulse = (float) (1.0 + Math.sin(System.currentTimeMillis() / 200.0) * 0.1);
        matrices.scale(pulse, pulse);

        int alphaInt = (int) (entry.alpha * 255);
        int color = ARGB.color(alphaInt, 255, 255, 255);


        context.blit(
                RenderPipelines.GUI_TEXTURED,
                texturePath,
                -ICON_SIZE / 2, -ICON_SIZE / 2,
                0, 0,
                ICON_SIZE, ICON_SIZE,
                ICON_SIZE, ICON_SIZE,
                color
        );

        matrices.popMatrix();
    }

    private void updateEffects() {
        if (mc.player == null) return;

        for (MobEffectInstance instance : mc.player.getActiveEffects()) {
            Holder<MobEffect> type = instance.getEffect();
            if (!isTracking(type)) {
                activeEffects.add(new EffectEntry(type));
            }
        }

        activeEffects.removeIf(entry -> {
            MobEffectInstance inst = mc.player.getEffect(entry.effectRef);
            entry.shouldShow = inst != null && inst.getDuration() <= SHOW_THRESHOLD;
            return !entry.shouldShow && entry.alpha <= 0;
        });
    }

    private boolean isTracking(Holder<MobEffect> effect) {
        return activeEffects.stream().anyMatch(e -> e.effectRef.equals(effect));
    }

    private static class EffectEntry {
        public final Holder<MobEffect> effectRef;
        public float alpha = 0;
        public boolean shouldShow = false;

        public EffectEntry(Holder<MobEffect> effect) {
            this.effectRef = effect;
        }

        public void updateAnimation() {
            if (shouldShow) alpha = Math.min(1f, alpha + 0.1f);
            else alpha = Math.max(0f, alpha - 0.1f);
        }
    }
}
