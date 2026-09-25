package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.HudColors;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.armor.ArmorWarningService;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.gui.GuiItemRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@ModuleMetadata(name = "ArmorHUD", description = "Отображает прочность брони", category = ModuleCategory.HUD)
public class ArmorElement extends HudElement {

    private static final Identifier HOTBAR_SPRITE = Identifier.withDefaultNamespace("hud/hotbar");

    private static final Identifier WARNING_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/warn.png");

    private static final SoundEvent ARMOR_BREAKING_SOUND = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("lookstar", "armor_breaking"));

    private static final int SIZE = 22;
    private static final int STEP = 20;
    private static final int WARNING_SIZE = 8;

    // Геометрия стиля LookStar — компактные отступы
    private static final float LS_SLOT = 18.0f;
    private static final float LS_ITEM = 14.0f;
    private static final float LS_GAP = 1.0f;
    private static final float LS_PAD = 3.0f;
    private static final float LS_BAR_W = 12.0f;
    private static final float LS_BAR_H = 2.0f;
    private static final float LS_BAR_GAP = 1.5f;

    public ModeSetting style = new ModeSetting("Стиль", "Default", "Default", "LookStar");
    public ModeSetting orientation = new ModeSetting("Ориентация", "Горизонтальная", "Горизонтальная", "Вертикальная");
    public ModeSetting displayMode = new ModeSetting("Режим", "Всегда", "Всегда", "Если есть", "Не пустые", "Поврежденные");
    public BooleanSetting showWarning = new BooleanSetting("Предупреждение", true);
    public BooleanSetting playSound = new BooleanSetting("Звук поломки", true);
    public BooleanSetting reversed = new BooleanSetting("Инвертировать", false);

    public NumberSetting minPercent = new NumberSetting("Мин. Процент", 20, 20, 100);

    private final ArmorWarningService warningService = new ArmorWarningService();

    public ArmorElement() {
        super(100f, 100f, 82f, 22f);
        addSettings(style, orientation, displayMode, showWarning, playSound, reversed, minPercent);
    }

    @SubscribeEvent
    public void onHudRender(HudRenderEvent event) {
        if (mc.options.hideGui) return;
        if (mc.player == null) return;

        GuiGraphics g = event.getContext();
        updateDrag(g);

        boolean horizontal = orientation.is("Горизонтальная");

        List<ItemStack> armor = warningService.getArmorItems(mc.player, displayMode.getCurrentMode(), minPercent.getCurrent());
        if (armor.isEmpty()) return;

        if (reversed.isEnabled()) {
            armor = new ArrayList<>(armor);
            Collections.reverse(armor);
        }

        if (style.is("LookStar")) {
            renderLookStar(g, armor, horizontal);
        } else {
            renderDefault(g, armor, horizontal);
        }
    }

    private void renderDefault(GuiGraphics g, List<ItemStack> armor, boolean horizontal) {
        int count = armor.size();

        int textureWidth = SIZE + ((count - 1) * STEP);

        float w = horizontal ? textureWidth : SIZE;
        float h = horizontal ? SIZE : textureWidth;

        float kScale = interfaceScale();
        drag.setWidth(w * kScale);
        drag.setHeight(h * kScale);

        float anchorScale = fixedScale();

        g.pose().pushMatrix();
        g.pose().translate(drag.getX() * anchorScale, drag.getY() * anchorScale);

        if (horizontal) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, 0, 0, textureWidth - 3, SIZE);
            if (count > 1) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 182 - 3, 0, textureWidth - 3, 0, 3, SIZE);
            }
        } else {
            for (int i = 0; i < count; i++) {
                g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 3 + i * 20, 0, 0, i * STEP, SIZE, SIZE);
            }
        }

        for (int i = 0; i < count; i++) {
            ItemStack stack = armor.get(i);

            int x = horizontal ? i * STEP : 0;
            int y = horizontal ? 0 : i * STEP;

            if (!stack.isEmpty()) {
                g.renderItem(stack, x + 3, y + 3);
                g.renderItemDecorations(mc.font, stack, x + 3, y + 3);
            }

            if (showWarning.isEnabled() && warningService.shouldShowWarning(stack, minPercent.getCurrent())) {
                int yy = y;

                if (mc.level != null) {
                    yy += mc.level.random.nextInt(1);
                }

                int warnX = (SIZE - WARNING_SIZE) / 2;
                blitWarning(g, x + warnX, yy + 1, true);
            }
        }

        g.pose().popMatrix();
    }

    private void renderLookStar(GuiGraphics g, List<ItemStack> armor, boolean horizontal) {
        int count = armor.size();

        float pitch = LS_SLOT + LS_GAP;
        float inner = count * pitch - LS_GAP;

        float bgW, bgH;
        if (horizontal) {
            bgW = inner + LS_PAD * 2.0f;
            bgH = LS_PAD + LS_SLOT + LS_BAR_GAP + LS_BAR_H;
        } else {
            bgW = LS_PAD + LS_SLOT + LS_BAR_GAP + LS_BAR_W + LS_PAD;
            bgH = inner + LS_PAD * 2.0f;
        }

        drag.setWidth(bgW);
        drag.setHeight(bgH);

        float x0 = drag.getX();
        float y0 = drag.getY();

        int panelAlpha = 255;
        GuiRenderer.drawRoundedRect(g, x0, y0, bgW, bgH, 6.0f, ColorUtil.reAlphaInt(HudColors.BG, panelAlpha), false);
        GuiRenderer.drawOutline(g, x0, y0, bgW, bgH, 6.0f, 0.5f, ColorUtil.reAlphaInt(HudColors.BORDER, panelAlpha), false);

        for (int i = 0; i < count; i++) {
            ItemStack stack = armor.get(i);
            float slotX = x0 + LS_PAD + (horizontal ? i * pitch : 0);
            float slotY = y0 + LS_PAD + (horizontal ? 0 : i * pitch);

            float itemX = slotX + (LS_SLOT - LS_ITEM) * 0.5f;
            float itemY = slotY + (LS_SLOT - LS_ITEM) * 0.5f - 2.0f;
            if (!stack.isEmpty()) {
                GuiItemRenderer.drawItemNoDecorations(g, stack, itemX, itemY, LS_ITEM / 16.0f, 1.0f);
            }

            if (stack.isDamageableItem()) {
                float barX, barY, barW;

                if (horizontal) {
                    barW = LS_SLOT - 4.0f;
                    barX = slotX + (LS_SLOT - barW) * 0.5f;
                    barY = y0 + bgH - LS_PAD - LS_BAR_H - 1.5f;
                } else {
                    barW = LS_BAR_W;
                    barX = x0 + bgW - LS_PAD - LS_BAR_W  - 2;
                    barY = slotY + (LS_SLOT - LS_BAR_H) * 0.5f - 1.0f;
                }

                float ratio = 1.0f;
                int max = stack.getMaxDamage();
                if (max > 0) {
                    ratio = Math.clamp((float) (max - stack.getDamageValue()) / max, 0.0f, 1.0f);
                }

                GuiRenderer.drawRoundedRect(g, barX, barY, barW, LS_BAR_H, LS_BAR_H * 0.5f, ColorUtil.reAlphaInt(HudColors.BG, 255), false);
                if (ratio > 0.01f) {
                    GuiRenderer.drawRoundedRect(g, barX, barY, Math.max(1.0f, barW * ratio), LS_BAR_H, LS_BAR_H * 0.5f, durabilityColor(ratio), false);
                }
            }

            if (showWarning.isEnabled() && warningService.shouldShowWarning(stack, minPercent.getCurrent())) {
                int warnSize = 8;
                float warnX = slotX + (LS_SLOT - warnSize) * 0.5f;
                float warnY = slotY + 1;
                if (mc.level != null) {
                    warnY += mc.level.random.nextInt(1);
                }
                blitWarning(g, warnX, warnY, false);
            }
        }
    }

    /**
     * Во сколько раз «ванильный» элемент крупнее своего фиксированного (÷2)
     * размера при текущем GUI scale.
     */
    private float interfaceScale() {
        return mc.getWindow().getGuiScale() / GuiRenderer.FIXED_SCALE;
    }

    private float fixedScale() {
        return GuiRenderer.FIXED_SCALE / mc.getWindow().getGuiScale();
    }

    /**
     * Значок предупреждения. В стиле LookStar (фиксированное пространство) нужна
     * компенсация масштаба (vanillaPositioned = false); в Default контент уже
     * рисуется в ванильных координатах под translate-позой, поэтому дополнительный
     * scale не нужен (vanillaPositioned = true).
     */
    private void blitWarning(GuiGraphics g, float x, float y, boolean vanillaPositioned) {
        g.pose().pushMatrix();
        if (!vanillaPositioned) {
            g.pose().scale(fixedScale(), fixedScale());
        }
        g.blit(RenderPipelines.GUI_TEXTURED, WARNING_TEXTURE, Math.round(x), Math.round(y), 0, 0, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE);
        g.pose().popMatrix();
    }

    private static int durabilityColor(float ratio) {
        if (ratio > 0.66f) return 0xFF66E35C; // зелёный
        if (ratio > 0.33f) return 0xFFE7E35C; // жёлтый
        return 0xFFE35C5C;                    // красный
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (mc.player == null || !playSound.isEnabled()) return;

        if (warningService.shouldPlayBreakSound(mc.player, minPercent.getCurrent())) {
            mc.player.makeSound(ARMOR_BREAKING_SOUND);
        }
    }

    @Override
    public void onDisable() {
        warningService.reset();
        super.onDisable();
    }
}