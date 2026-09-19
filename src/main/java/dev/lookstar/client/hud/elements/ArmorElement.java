package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.elements.armor.ArmorWarningService;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.gui.GuiItemRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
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

        List<ItemStack> armor = warningService.getArmorItems(mc.player, displayMode.getCurrentMode(), minPercent.getCurrent());
        if (armor.isEmpty()) return;

        if (reversed.isEnabled()) {
            armor = new ArrayList<>(armor);
            Collections.reverse(armor);
        }

        if (style.is("LookStar")) {
            renderLookStar(g, armor);
        } else {
            renderDefault(g, armor);
        }
    }

    private void renderDefault(GuiGraphics g, List<ItemStack> armor) {
        boolean horizontal = orientation.is("Горизонтальная");
        int count = armor.size();

        int textureWidth = SIZE + ((count - 1) * STEP);

        float w = horizontal ? textureWidth : SIZE;
        float h = horizontal ? SIZE : textureWidth;
        drag.setWidth(w);
        drag.setHeight(h);

        int x0 = (int) drag.getX();
        int y0 = (int) drag.getY();

        g.pose().pushMatrix();
        g.pose().translate(x0, y0);

        if (!horizontal) {
            g.pose().rotate(Mth.HALF_PI).translate(0, -SIZE);
        }

        g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, 0, 0, textureWidth - 3, SIZE);
        if (count > 1) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 182 - 3, 0, textureWidth - 3, 0, 3, SIZE);
        }

        g.pose().popMatrix();

        for (int i = 0; i < count; i++) {
            ItemStack stack = armor.get(i);

            int x = x0 + (horizontal ? i * STEP : 0);
            int y = y0 + (horizontal ? 0 : i * STEP);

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
                g.blit(RenderPipelines.GUI_TEXTURED, WARNING_TEXTURE, x + warnX, yy + 1, 0, 0, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE);
            }
        }
    }

    private void renderLookStar(GuiGraphics g, List<ItemStack> armor) {
        boolean horizontal = orientation.is("Горизонтальная");
        int count = armor.size();

        float slotSize = 18.0f;
        float gap = 2.0f;
        float paddingX = 5.0f;
        float paddingY = 4.0f;
        float itemSize = 14.0f;

        float innerWidth = count * slotSize + (count - 1) * gap;
        float bgWidth, bgHeight;

        if (horizontal) {
            bgWidth = innerWidth + paddingX * 2.0f;
            bgHeight = slotSize + paddingY * 2.0f;
        } else {
            bgWidth = slotSize + paddingY * 2.0f;
            bgHeight = innerWidth + paddingX * 2.0f;
        }

        drag.setWidth(bgWidth);
        drag.setHeight(bgHeight);

        float x0 = drag.getX();
        float y0 = drag.getY();

        GuiRenderer.drawRoundedRect(g, x0, y0, bgWidth, bgHeight, 6.0f, 0xBB111116, false);
        GuiRenderer.drawRoundedRect(g, x0, y0, bgWidth, bgHeight, 6.0f, 0x22000000, false);

        for (int i = 0; i < count; i++) {
            ItemStack stack = armor.get(i);
            float slotX = x0 + paddingX + (horizontal ? i * (slotSize + gap) : 0);
            float slotY = y0 + paddingY + (horizontal ? 0 : i * (slotSize + gap));

            float itemX = slotX + (slotSize - itemSize) * 0.5f;
            float itemY = slotY + (slotSize - itemSize) * 0.5f;

            GuiItemRenderer.drawItemNoDecorations(g, stack, itemX, itemY, itemSize / 16.0f, 1.0f);

            if (showWarning.isEnabled() && warningService.shouldShowWarning(stack, minPercent.getCurrent())) {
                int warnSize = 8;
                float warnX = slotX + (slotSize - warnSize) * 0.5f;
                float warnY = slotY + 1;
                if (mc.level != null) {
                    warnY += mc.level.random.nextInt(1);
                }
                g.blit(RenderPipelines.GUI_TEXTURED, WARNING_TEXTURE, (int) warnX, (int) warnY, 0, 0, warnSize, warnSize, warnSize, warnSize);
            }
        }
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
