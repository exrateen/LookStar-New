package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.scissor.ScissorStack;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.AnimationMath;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DrawModule implements RenderGui {
    private static final int MODULE_BG = new Color(24, 22, 23, 255).getRGB();
    private static final int MODULE_ACTIVE_BG = new Color(28, 26, 27, 255).getRGB();
    private static float savedScrollOffset;
    private static ModuleCategory savedCategory;

    private static final long CARD_ANIM_DURATION = 180L;
    private static final long CARD_STAGGER_DELAY = 20L;
    private static final float CARD_SLIDE_OFFSET = 14f;
    private static final int INITIAL_CARD_CAPACITY = 150;

    private static final long STATE_ANIM_DURATION = 200L;
    private static final long STATE_ANIM_DURATION_KNOB = 150L;
    private static final long STATE_ANIM_DELAY = 70L;

    private static class ToggleAnim {
        final Animation knob = new Animation(STATE_ANIM_DURATION_KNOB, Easing.CUBIC_OUT);
        final Animation glow = new Animation(STATE_ANIM_DURATION, Easing.CUBIC_OUT);
        boolean wasEnabled;
    }

    private final Map<ClientModule, ToggleAnim> stateAnimations = new HashMap<>();
    private final CsGuiManager manager;
    private float scrollOffset;
    private float targetScrollOffset;
    private float maxScroll;
    private ModuleCategory lastCategory;
    private Animation[] cardAnimations;
    private boolean needsEntrance;

    public DrawModule(CsGuiManager manager) {
        this.manager = manager;
        this.cardAnimations = new Animation[INITIAL_CARD_CAPACITY];
        ModuleCategory currentCategory = manager.getSelectedCategory();

        if (currentCategory == savedCategory) {
            scrollOffset = savedScrollOffset;
            needsEntrance = false;
        } else {
            scrollOffset = 0f;
            targetScrollOffset = 0f;
            savedScrollOffset = 0f;
            savedCategory = currentCategory;
            needsEntrance = true;
        }

        lastCategory = currentCategory;
        initAllFinished();
    }

    private void ensureCapacity(int capacity) {
        if (cardAnimations.length < capacity) {
            Animation[] newAnimations = new Animation[Math.max(capacity, cardAnimations.length * 2)];
            System.arraycopy(cardAnimations, 0, newAnimations, 0, cardAnimations.length);
            long done = System.currentTimeMillis() - CARD_ANIM_DURATION - 1000L;
            for (int i = cardAnimations.length; i < newAnimations.length; i++) {
                newAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
                newAnimations[i].setStartTime(done);
                newAnimations[i].setReversed(false);
            }
            cardAnimations = newAnimations;
        }
    }

    private void initAllFinished() {
        long done = System.currentTimeMillis() - CARD_ANIM_DURATION - 1000L;
        for (int i = 0; i < cardAnimations.length; i++) {
            cardAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
            cardAnimations[i].setStartTime(done);
            cardAnimations[i].setReversed(false);
        }
    }

    private void triggerEntrance() {
        long now = System.currentTimeMillis();
        for (int i = 0; i < cardAnimations.length; i++) {
            if (cardAnimations[i] == null) {
                cardAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
            }
            cardAnimations[i].setStartTime(now + (long) i * CARD_STAGGER_DELAY);
            cardAnimations[i].setReversed(false);
        }
    }

    private ToggleAnim getToggleAnim(ClientModule module) {
        ToggleAnim anim = stateAnimations.get(module);
        if (anim == null) {
            anim = new ToggleAnim();
            boolean on = module.isState();
            anim.wasEnabled = on;
            if (on) {
                long done = System.currentTimeMillis() - STATE_ANIM_DURATION;
                anim.knob.setStartTime(done);
                anim.knob.setReversed(false);
                anim.glow.setStartTime(done);
                anim.glow.setReversed(false);
            } else {
                anim.knob.setReversed(true);
                anim.glow.setReversed(true);
            }
            stateAnimations.put(module, anim);
        }
        return anim;
    }

    private int dim(int color, float scale) {
        int r = (int) (((color >> 16) & 0xFF) * scale);
        int g = (int) (((color >> 8) & 0xFF) * scale);
        int b = (int) ((color & 0xFF) * scale);
        return (0xFF << 24) | (r << 16) | (g << 8) | b;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    private float getX() {
        return CsGuiLayout.x + 120f;
    }

    private float getY() {
        return CsGuiLayout.y + 38.5f;
    }

    private float getWidth() {
        return 485f / 2f;
    }

    private float getHeight() {
        return 445f / 2f;
    }

    private float getModuleX() {
        return getX() - 5f;
    }

    private float getItemHeight() {
        return 50f / 2f;
    }

    private float getSpacing() {
        return 3f;
    }

    private float getModuleWidth() {
        float width = getWidth();
        float spacing = getSpacing();
        return (width - 20f - spacing) / 2f;
    }

    private float getScrollTop() {
        return getY() - 35f;
    }

    private float getScrollBottom() {
        return getY() + getHeight() + 35f;
    }

    private void updateScrollBounds(int moduleCount) {
        float itemHeight = getItemHeight();
        float spacing = getSpacing();
        float scissorTop = getScrollTop();
        float scissorBottom = getScrollBottom();

        if (moduleCount <= 0) {
            maxScroll = 0f;
            scrollOffset = 0f;
            savedScrollOffset = 0f;
            return;
        }

        int rows = (moduleCount + 1) / 2;
        float step = itemHeight + spacing;
        float lastModuleBottom = scissorTop + (rows - 1) * step + itemHeight;

        maxScroll = Math.max(0f, lastModuleBottom - scissorBottom);
        scrollOffset = Math.max(-maxScroll, Math.min(0f, scrollOffset));
        savedScrollOffset = scrollOffset;
    }

    private List<ClientModule> getModules() {
        String query = CsGuiManager.getSearchQuery().toLowerCase().trim();

        if (query.isEmpty()) {
            ModuleCategory category = manager.getSelectedCategory();
            if (category == null) return List.of();
            return LookStarClient.getInstance().getModuleRegistry().getModules().stream()
                    .filter(module -> module.getCategory() == category)
                    .filter(module -> !module.getRestriction().isVisible())
                    .toList();
        }

        return LookStarClient.getInstance().getModuleRegistry().getModules().stream()
                .filter(module -> module.getName().toLowerCase().contains(query) || module.getDesc().toLowerCase().contains(query))
                .filter(module -> !module.getRestriction().isVisible())
                .toList();
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (manager.isExtraSelected()) return;

        ModuleCategory currentCategory = manager.getSelectedCategory();
        if (currentCategory == null) return;

        if (lastCategory != currentCategory || needsEntrance) {
            scrollOffset = 0f;
            targetScrollOffset = 0f;
            savedScrollOffset = 0f;
            savedCategory = currentCategory;
            lastCategory = currentCategory;
            needsEntrance = false;
            triggerEntrance();
            CsGuiManager.setSearchQuery("");
        }

        List<ClientModule> modules = getModules();
        ensureCapacity(modules.size());

        float moduleX = getModuleX();
        float scrollTop = getScrollTop();
        float width = getWidth();
        float height = getHeight();
        float itemHeight = getItemHeight();
        float spacing = getSpacing();
        float moduleWidth = getModuleWidth();

        updateScrollBounds(modules.size());

        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) {
            scrollOffset = targetScrollOffset;
        }
        savedScrollOffset = scrollOffset;

        float startY = scrollTop + scrollOffset;

        ScissorStack.enable(moduleX, scrollTop, width, height + 70f);

        for (int i = 0; i < modules.size(); i++) {
            ClientModule module = modules.get(i);

            int column = i % 2;
            int row = i / 2;

            float currentX = moduleX + 10f + column * (moduleWidth + spacing);
            float currentY = startY + row * (itemHeight + spacing);

            if (currentY + itemHeight < scrollTop || currentY > scrollTop + height + 70f) continue;

            if (cardAnimations[i] == null) {
                cardAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
            }
            float cardProgress = (float) cardAnimations[i].getOutput();
            float slideY = CARD_SLIDE_OFFSET * (1f - cardProgress);

            ToggleAnim toggleState = getToggleAnim(module);
            boolean enabled = module.isState();

            if (enabled) toggleState.knob.start();
            else toggleState.knob.reverse();

            if (enabled && !toggleState.wasEnabled) {
                toggleState.glow.setStartTime(System.currentTimeMillis() + STATE_ANIM_DELAY);
                toggleState.glow.setReversed(false);
            } else if (!enabled && toggleState.wasEnabled) {
                toggleState.glow.setStartTime(System.currentTimeMillis() + STATE_ANIM_DELAY);
                toggleState.glow.setReversed(true);
            }
            toggleState.wasEnabled = enabled;

            float knobProgress = (float) toggleState.knob.getOutput();
            float glowProgress = (float) toggleState.glow.getOutput();

            int bgColor = CsGuiStyle.lerpColor(MODULE_BG, MODULE_ACTIVE_BG, glowProgress);

            float drawY = currentY + slideY;

            GuiRenderer.drawRoundedRect(projection, currentX, drawY, moduleWidth, itemHeight, 6f, al(CsGuiStyle.withAlpha(bgColor, cardProgress)), false);
            GuiRenderer.drawOutline(projection, currentX, drawY, moduleWidth, itemHeight, 6f, 1.0f, al(CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, cardProgress)), false);

            float fontSize = 8f;
            float textX = currentX + 5f;
            float textY = drawY + 7f;

            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, module.getName(), textX, textY, fontSize, al(CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, cardProgress)), false);

            float toggleWidth = 16f;
            float toggleHeight = 9f;
            float toggleX = Math.round(currentX + moduleWidth - toggleWidth - 6f);
            float toggleY = Math.round(drawY + (itemHeight - toggleHeight) / 2f);

            int knobColor = CsGuiStyle.lerpColor(CsGuiStyle.COL_TEXT_MUTED, CsGuiStyle.COL_DESIGN_LOGO_ICON, knobProgress);

            int toggleBg = CsGuiStyle.lerpColor(dim(CsGuiStyle.COL_TEXT_MUTED, 0.45f), dim(CsGuiStyle.COL_DESIGN_LOGO_ICON, 0.45f), glowProgress);

            GuiRenderer.drawRoundedRect(projection, toggleX, toggleY, toggleWidth, toggleHeight, toggleHeight / 2f, al(CsGuiStyle.withAlpha(toggleBg, cardProgress)), false);

            float knobSize = toggleHeight - 2f;
            float knobMinX = toggleX + 0.5f;
            float knobMaxX = toggleX + toggleWidth - knobSize - 1.5f;
            float knobX = knobMinX + (knobMaxX - knobMinX) * knobProgress;
            float knobY = Math.round(toggleY + 1.5f);

            GuiRenderer.drawRoundedRect(projection, knobX, knobY - 1, knobSize, knobSize, knobSize / 2f, al(CsGuiStyle.withAlpha(knobColor, cardProgress)), false);
        }

        ScissorStack.disable();
    }

    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (manager.isExtraSelected()) return;

        ModuleCategory currentCategory = manager.getSelectedCategory();
        if (currentCategory == null) return;

        float moduleX = getModuleX();
        float scrollTop = getScrollTop();
        float scrollBottom = getScrollBottom();
        float itemHeight = getItemHeight();
        float spacing = getSpacing();
        float moduleWidth = getModuleWidth();
        float startY = scrollTop + scrollOffset;

        if (mouseX < moduleX + 10f || mouseX > moduleX + 10f + getWidth() - 20f || mouseY < scrollTop || mouseY > scrollBottom) {
            return;
        }

        List<ClientModule> modules = getModules();

        for (int i = 0; i < modules.size(); i++) {
            ClientModule module = modules.get(i);

            int column = i % 2;
            int row = i / 2;

            float currentX = moduleX + 10f + column * (moduleWidth + spacing);
            float currentY = startY + row * (itemHeight + spacing);

            if (mouseX < currentX || mouseX > currentX + moduleWidth || mouseY < currentY || mouseY > currentY + itemHeight) {
                continue;
            }

            if (button == 0) {
                module.toggle();
            } else if (button == 1) {
                // Заготовка под открытие настроек модуля (правая кнопка мыши)
            } else if (button == 2) {
                // Заготовка под среднюю кнопку мыши (колёсико) для бинда
            }

            return;
        }
    }

    @Override
    public void mouseScrolled(float mouseX, float mouseY, double amount) {
        if (manager.isExtraSelected()) return;

        ModuleCategory currentCategory = manager.getSelectedCategory();
        if (currentCategory == null) return;

        float moduleX = getModuleX();
        float scrollTop = getScrollTop();
        float scrollBottom = getScrollBottom();
        float width = getWidth();

        if (mouseX < moduleX + 10f || mouseX > moduleX + 10f + width - 20f || mouseY < scrollTop || mouseY > scrollBottom) {
            return;
        }

        List<ClientModule> modules = getModules();

        updateScrollBounds(modules.size());

        targetScrollOffset += (float) (amount * 12.0);
        targetScrollOffset = Math.max(-maxScroll, Math.min(0f, targetScrollOffset));

        savedScrollOffset = targetScrollOffset;
        savedCategory = currentCategory;
    }
}

//package dev.lookstar.client.gui.csgui.component;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.gui.csgui.CsGuiLayout;
//import dev.lookstar.client.gui.csgui.CsGuiManager;
//import dev.lookstar.client.gui.csgui.CsGuiStyle;
//import dev.lookstar.client.gui.csgui.RenderGui;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.render.gui.GuiRenderer;
//import dev.lookstar.client.render.scissor.ScissorStack;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.AnimationMath;
//import dev.lookstar.client.util.animation.Easing;
//import net.minecraft.client.gui.GuiGraphics;
//import org.joml.Matrix4f;
//
//import java.awt.*;
//import java.util.List;
//
//public class DrawModule implements RenderGui {
//    private static final int MODULE_BG = new Color(24, 22, 23, 255).getRGB();
//    private static final int MODULE_ACTIVE_BG = new Color(28, 26, 27, 255).getRGB();
//    private static float savedScrollOffset;
//    private static ModuleCategory savedCategory;
//
//    private static final long CARD_ANIM_DURATION = 300L;
//    private static final long CARD_STAGGER_DELAY = 40L;
//    private static final float CARD_SLIDE_OFFSET = 14f;
//    private static final int MAX_VISIBLE_CARDS = 40;
//
//    private final CsGuiManager manager;
//    private float scrollOffset;
//    private float targetScrollOffset;
//    private float maxScroll;
//    private ModuleCategory lastCategory;
//    private final Animation[] cardAnimations;
//    private boolean needsEntrance;
//
//    public DrawModule(CsGuiManager manager) {
//        this.manager = manager;
//        this.cardAnimations = new Animation[MAX_VISIBLE_CARDS];
//        ModuleCategory currentCategory = manager.getSelectedCategory();
//
//        if (currentCategory == savedCategory) {
//            scrollOffset = savedScrollOffset;
//            needsEntrance = false;
//        } else {
//            scrollOffset = 0f;
//            targetScrollOffset = 0f;
//            savedScrollOffset = 0f;
//            savedCategory = currentCategory;
//            needsEntrance = true;
//        }
//
//        lastCategory = currentCategory;
//        initAllFinished();
//    }
//
//    private void initAllFinished() {
//        long done = System.currentTimeMillis() - CARD_ANIM_DURATION - 1000L;
//        for (int i = 0; i < MAX_VISIBLE_CARDS; i++) {
//            cardAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
//            cardAnimations[i].setStartTime(done);
//            cardAnimations[i].setReversed(false);
//        }
//    }
//
//    private void triggerEntrance() {
//        long now = System.currentTimeMillis();
//        for (int i = 0; i < MAX_VISIBLE_CARDS; i++) {
//            cardAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
//            cardAnimations[i].setStartTime(now + (long) i * CARD_STAGGER_DELAY);
//            cardAnimations[i].setReversed(false);
//        }
//    }
//
//    private int al(int color) {
//        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
//    }
//
//    private float getX() {
//        return CsGuiLayout.x + 120f;
//    }
//
//    private float getY() {
//        return CsGuiLayout.y + 38.5f;
//    }
//
//    private float getWidth() {
//        return 485f / 2f;
//    }
//
//    private float getHeight() {
//        return 445f / 2f;
//    }
//
//    private float getModuleX() {
//        return getX() - 5f;
//    }
//
//    private float getItemHeight() {
//        return 50f / 2f;
//    }
//
//    private float getSpacing() {
//        return 3f;
//    }
//
//    private float getModuleWidth() {
//        float width = getWidth();
//        float spacing = getSpacing();
//        return (width - 20f - spacing) / 2f;
//    }
//
//    private float getScrollTop() {
//        return getY() - 35f;
//    }
//
//    private float getScrollBottom() {
//        return getY() + getHeight() + 35f;
//    }
//
//    private void updateScrollBounds(int moduleCount) {
//        float itemHeight = getItemHeight();
//        float spacing = getSpacing();
//        float scissorTop = getScrollTop();
//        float scissorBottom = getScrollBottom();
//
//        if (moduleCount <= 0) {
//            maxScroll = 0f;
//            scrollOffset = 0f;
//            savedScrollOffset = 0f;
//            return;
//        }
//
//        int rows = (moduleCount + 1) / 2;
//        float step = itemHeight + spacing;
//        float lastModuleBottom = scissorTop + (rows - 1) * step + itemHeight;
//
//        maxScroll = Math.max(0f, lastModuleBottom - scissorBottom);
//        scrollOffset = Math.max(-maxScroll, Math.min(0f, scrollOffset));
//        savedScrollOffset = scrollOffset;
//    }
//
//    private List<ClientModule> getModules() {
//        String query = CsGuiManager.getSearchQuery().toLowerCase().trim();
//
//        if (query.isEmpty()) {
//            ModuleCategory category = manager.getSelectedCategory();
//            if (category == null) return List.of();
//            return LookStarClient.getInstance().getModuleRegistry().getModules().stream()
//                    .filter(module -> module.getCategory() == category)
//                    .filter(module -> !module.getRestriction().isVisible())
//                    .toList();
//        }
//
//        return LookStarClient.getInstance().getModuleRegistry().getModules().stream()
//                .filter(module -> module.getName().toLowerCase().contains(query)
//                        || module.getDesc().toLowerCase().contains(query))
//                .filter(module -> !module.getRestriction().isVisible())
//                .toList();
//    }
//
//    @Override
//    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
//        if (manager.isExtraSelected()) return;
//
//        ModuleCategory currentCategory = manager.getSelectedCategory();
//        if (currentCategory == null) return;
//
//        if (lastCategory != currentCategory || needsEntrance) {
//            scrollOffset = 0f;
//            targetScrollOffset = 0f;
//            savedScrollOffset = 0f;
//            savedCategory = currentCategory;
//            lastCategory = currentCategory;
//            needsEntrance = false;
//            triggerEntrance();
//            CsGuiManager.setSearchQuery("");
//        }
//
//        List<ClientModule> modules = getModules();
//
//        float moduleX = getModuleX();
//        float scrollTop = getScrollTop();
//        float width = getWidth();
//        float height = getHeight();
//        float itemHeight = getItemHeight();
//        float spacing = getSpacing();
//        float moduleWidth = getModuleWidth();
//
//        updateScrollBounds(modules.size());
//
//        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
//        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) {
//            scrollOffset = targetScrollOffset;
//        }
//        savedScrollOffset = scrollOffset;
//
//        float startY = scrollTop + scrollOffset;
//
//        ScissorStack.enable(moduleX, scrollTop, width, height + 70f);
//
//        for (int i = 0; i < modules.size() && i < MAX_VISIBLE_CARDS; i++) {
//            ClientModule module = modules.get(i);
//
//            int column = i % 2;
//            int row = i / 2;
//
//            float currentX = moduleX + 10f + column * (moduleWidth + spacing);
//            float currentY = startY + row * (itemHeight + spacing);
//
//            if (currentY + itemHeight < scrollTop || currentY > scrollTop + height + 70f) continue;
//
//            float cardProgress = (float) cardAnimations[i].getOutput();
//            float slideY = CARD_SLIDE_OFFSET * (1f - cardProgress);
//
//            int bgColor = module.isState() ? MODULE_ACTIVE_BG : MODULE_BG;
//
//            float drawY = currentY + slideY;
//
//            GuiRenderer.drawRoundedRect(projection, currentX, drawY, moduleWidth, itemHeight, 6f, al(CsGuiStyle.withAlpha(bgColor, cardProgress)), false);
//            GuiRenderer.drawOutline(projection, currentX, drawY, moduleWidth, itemHeight, 6f, 1.0f, al(CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, cardProgress)), false);
//
//            float fontSize = 8f;
//            float textX = currentX + 5f;
//            float textY = drawY + 7f;
//
//            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, module.getName(), textX, textY, fontSize, al(CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, cardProgress)), false);
//
//// Отрисовка тумблера состояния справа в карточке с использованием акцентного цвета клиента
//            float toggleWidth = 16f;
//            float toggleHeight = 9f;
//            float toggleX = currentX + moduleWidth - toggleWidth - 6f;
//            float toggleY = drawY + (itemHeight - toggleHeight) / 2f;
//
//            // Используем COL_ACCENT (139, 92, 246) для активного состояния и COL_DESIGN_OUTLINE для выключенного
//            int toggleBg = module.isState() ? CsGuiStyle.COL_ACCENT : CsGuiStyle.COL_DESIGN_OUTLINE;
//            GuiRenderer.drawRoundedRect(projection, toggleX, toggleY, toggleWidth, toggleHeight, toggleHeight / 2f, al(CsGuiStyle.withAlpha(toggleBg, cardProgress)), false);
//
//            float knobSize = toggleHeight - 3f;
//            float knobX = module.isState() ? (toggleX + toggleWidth - knobSize - 1.5f) : (toggleX + 1.5f);
//            float knobY = toggleY + 1.5f;
//
//            // Цвет ползунка берем из COL_DESIGN_VALUE для гармонии с текстом
//            GuiRenderer.drawRoundedRect(projection, knobX, knobY, knobSize, knobSize, knobSize / 2f, al(CsGuiStyle.withAlpha(0xFFE0E0E0, cardProgress)), false);
//        }
//
//        ScissorStack.disable();
//    }
//
//    @Override
//    public void mouseClicked(float mouseX, float mouseY, int button) {
//        if (manager.isExtraSelected()) return;
//
//        ModuleCategory currentCategory = manager.getSelectedCategory();
//        if (currentCategory == null) return;
//
//        float moduleX = getModuleX();
//        float scrollTop = getScrollTop();
//        float scrollBottom = getScrollBottom();
//        float itemHeight = getItemHeight();
//        float spacing = getSpacing();
//        float moduleWidth = getModuleWidth();
//        float startY = scrollTop + scrollOffset;
//
//        if (mouseX < moduleX + 10f ||
//                mouseX > moduleX + 10f + getWidth() - 20f ||
//                mouseY < scrollTop ||
//                mouseY > scrollBottom) {
//            return;
//        }
//
//        List<ClientModule> modules = getModules();
//
//        for (int i = 0; i < modules.size(); i++) {
//            ClientModule module = modules.get(i);
//
//            int column = i % 2;
//            int row = i / 2;
//
//            float currentX = moduleX + 10f + column * (moduleWidth + spacing);
//            float currentY = startY + row * (itemHeight + spacing);
//
//            if (mouseX < currentX ||
//                    mouseX > currentX + moduleWidth ||
//                    mouseY < currentY ||
//                    mouseY > currentY + itemHeight) {
//                continue;
//            }
//
//            if (button == 0) {
//                module.toggle();
//            }
//
//            return;
//        }
//    }
//
//    @Override
//    public void mouseScrolled(float mouseX, float mouseY, double amount) {
//        if (manager.isExtraSelected()) return;
//
//        ModuleCategory currentCategory = manager.getSelectedCategory();
//        if (currentCategory == null) return;
//
//        float moduleX = getModuleX();
//        float scrollTop = getScrollTop();
//        float scrollBottom = getScrollBottom();
//        float width = getWidth();
//
//        if (mouseX < moduleX + 10f ||
//                mouseX > moduleX + 10f + width - 20f ||
//                mouseY < scrollTop ||
//                mouseY > scrollBottom) {
//            return;
//        }
//
//        List<ClientModule> modules = getModules();
//
//        updateScrollBounds(modules.size());
//
//        targetScrollOffset += (float) (amount * 12.0);
//        targetScrollOffset = Math.max(-maxScroll, Math.min(0f, targetScrollOffset));
//
//        savedScrollOffset = targetScrollOffset;
//        savedCategory = currentCategory;
//    }
//}
//
////package dev.lookstar.client.gui.csgui.component;
////
////import dev.lookstar.client.LookStarClient;
////import dev.lookstar.client.gui.csgui.CsGuiLayout;
////import dev.lookstar.client.gui.csgui.CsGuiManager;
////import dev.lookstar.client.gui.csgui.CsGuiStyle;
////import dev.lookstar.client.gui.csgui.RenderGui;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.render.font.MsdfTextRenderer;
////import dev.lookstar.client.render.gui.GuiRenderer;
////import dev.lookstar.client.render.scissor.ScissorStack;
////import dev.lookstar.client.util.animation.Animation;
////import dev.lookstar.client.util.animation.AnimationMath;
////import dev.lookstar.client.util.animation.Easing;
////import net.minecraft.client.gui.GuiGraphics;
////import org.joml.Matrix4f;
////
////import java.awt.*;
////import java.util.ArrayList;
////import java.util.List;
////
////public class DrawModule implements RenderGui {
////    private static final int MODULE_BG = new Color(24, 22, 23, 255).getRGB();
////    private static final int MODULE_ACTIVE_BG = new Color(28, 26, 27, 255).getRGB();
////    private static float savedScrollOffset;
////    private static ModuleCategory savedCategory;
////
////    private static final long CARD_ANIM_DURATION = 300L;
////    private static final long CARD_STAGGER_DELAY = 40L;
////    private static final float CARD_SLIDE_OFFSET = 14f;
////    private static final int MAX_VISIBLE_CARDS = 40;
////
////    private final CsGuiManager manager;
////    private float scrollOffset;
////    private float targetScrollOffset;
////    private float maxScroll;
////    private ModuleCategory lastCategory;
////    private final Animation[] cardAnimations;
////    private boolean needsEntrance;
////
////    public DrawModule(CsGuiManager manager) {
////        this.manager = manager;
////        this.cardAnimations = new Animation[MAX_VISIBLE_CARDS];
////        ModuleCategory currentCategory = manager.getSelectedCategory();
////
////        if (currentCategory == savedCategory) {
////            scrollOffset = savedScrollOffset;
////            needsEntrance = false;
////        } else {
////            scrollOffset = 0f;
////            targetScrollOffset = 0f;
////            savedScrollOffset = 0f;
////            savedCategory = currentCategory;
////            needsEntrance = true;
////        }
////
////        lastCategory = currentCategory;
////        initAllFinished();
////    }
////
////    private void initAllFinished() {
////        long done = System.currentTimeMillis() - CARD_ANIM_DURATION - 1000L;
////        for (int i = 0; i < MAX_VISIBLE_CARDS; i++) {
////            cardAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
////            cardAnimations[i].setStartTime(done);
////            cardAnimations[i].setReversed(false);
////        }
////    }
////
////    private void triggerEntrance() {
////        long now = System.currentTimeMillis();
////        for (int i = 0; i < MAX_VISIBLE_CARDS; i++) {
////            cardAnimations[i] = new Animation(CARD_ANIM_DURATION, Easing.CUBIC_OUT);
////            cardAnimations[i].setStartTime(now + (long) i * CARD_STAGGER_DELAY);
////            cardAnimations[i].setReversed(false);
////        }
////    }
////
////    private int al(int color) {
////        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
////    }
////
////    private float getX() {
////        return CsGuiLayout.x + 120f;
////    }
////
////    private float getY() {
////        return CsGuiLayout.y + 38.5f;
////    }
////
////    private float getWidth() {
////        return 485f / 2f;
////    }
////
////    private float getHeight() {
////        return 445f / 2f;
////    }
////
////    private float getModuleX() {
////        return getX() - 5f;
////    }
////
////    private float getItemHeight() {
////        return 65f / 2f;
////    }
////
////    private float getSpacing() {
////        return 3f;
////    }
////
////    private float getModuleWidth() {
////        float width = getWidth();
////        float spacing = getSpacing();
////        return (width - 20f - spacing) / 2f;
////    }
////
////    private float getScrollTop() {
////        return getY() - 35f;
////    }
////
////    private float getScrollBottom() {
////        return getY() + getHeight() + 35f;
////    }
////
////    private void updateScrollBounds(int moduleCount) {
////        float itemHeight = getItemHeight();
////        float spacing = getSpacing();
////        float scissorTop = getScrollTop();
////        float scissorBottom = getScrollBottom();
////
////        if (moduleCount <= 0) {
////            maxScroll = 0f;
////            scrollOffset = 0f;
////            savedScrollOffset = 0f;
////            return;
////        }
////
////        int rows = (moduleCount + 1) / 2;
////        float step = itemHeight + spacing;
////        float lastModuleBottom = scissorTop + (rows - 1) * step + itemHeight;
////
////        maxScroll = Math.max(0f, lastModuleBottom - scissorBottom);
////        scrollOffset = Math.max(-maxScroll, Math.min(0f, scrollOffset));
////        savedScrollOffset = scrollOffset;
////    }
////
////    private List<ClientModule> getModules() {
////        String query = CsGuiManager.getSearchQuery().toLowerCase().trim();
////
////        if (query.isEmpty()) {
////            ModuleCategory category = manager.getSelectedCategory();
////            if (category == null) return List.of();
////            return LookStarClient.getInstance().getModuleRegistry().getModules().stream()
////                    .filter(module -> module.getCategory() == category)
////                    .filter(module -> !module.getRestriction().isVisible())
////                    .toList();
////        }
////
////        return LookStarClient.getInstance().getModuleRegistry().getModules().stream()
////                .filter(module -> module.getName().toLowerCase().contains(query)
////                        || module.getDesc().toLowerCase().contains(query))
////                .filter(module -> !module.getRestriction().isVisible())
////                .toList();
////    }
////
////    @Override
////    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
////        if (manager.isExtraSelected()) return;
////
////        ModuleCategory currentCategory = manager.getSelectedCategory();
////        if (currentCategory == null) return;
////
////        if (lastCategory != currentCategory || needsEntrance) {
////            scrollOffset = 0f;
////            targetScrollOffset = 0f;
////            savedScrollOffset = 0f;
////            savedCategory = currentCategory;
////            lastCategory = currentCategory;
////            needsEntrance = false;
////            triggerEntrance();
////            CsGuiManager.setSearchQuery("");
////        }
////
////        List<ClientModule> modules = getModules();
////
////        float moduleX = getModuleX();
////        float scrollTop = getScrollTop();
////        float width = getWidth();
////        float height = getHeight();
////        float itemHeight = getItemHeight();
////        float spacing = getSpacing();
////        float moduleWidth = getModuleWidth();
////
////        updateScrollBounds(modules.size());
////
////        scrollOffset = AnimationMath.lerp(scrollOffset, targetScrollOffset, 0.25f);
////        if (Math.abs(scrollOffset - targetScrollOffset) < 0.1f) {
////            scrollOffset = targetScrollOffset;
////        }
////        savedScrollOffset = scrollOffset;
////
////        float startY = scrollTop + scrollOffset;
////
////        ScissorStack.enable(moduleX, scrollTop, width, height + 70f);
////
////        for (int i = 0; i < modules.size() && i < MAX_VISIBLE_CARDS; i++) {
////            ClientModule module = modules.get(i);
////
////            int column = i % 2;
////            int row = i / 2;
////
////            float currentX = moduleX + 10f + column * (moduleWidth + spacing);
////            float currentY = startY + row * (itemHeight + spacing);
////
////            if (currentY + itemHeight < scrollTop || currentY > scrollTop + height + 70f) continue;
////
////            float cardProgress = (float) cardAnimations[i].getOutput();
////            float slideY = CARD_SLIDE_OFFSET * (1f - cardProgress);
////
////            int bgColor = module.isState() ? MODULE_ACTIVE_BG : MODULE_BG;
////
////            float drawY = currentY + slideY;
////
////            GuiRenderer.drawRoundedRect(projection, currentX, drawY, moduleWidth, itemHeight, 6f, al(CsGuiStyle.withAlpha(bgColor, cardProgress)), false);
////            GuiRenderer.drawOutline(projection, currentX, drawY, moduleWidth, itemHeight, 6f, 1.0f, al(CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_OUTLINE, cardProgress)), false);
////
////            MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, module.getName(), currentX + 5f, drawY + 5f, 8f, al(CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, cardProgress)), false);
////
////            List<String> descLines = wrapText(module.getDesc(), moduleWidth + 5.2f);
////
////            for (int l = 0; l < Math.min(descLines.size(), 2); l++) {
////                MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, descLines.get(l), currentX + 5f, drawY + 14.5f + l * 7f, 5.2f, al(CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LABEL, cardProgress)), false);
////            }
////        }
////
////        ScissorStack.disable();
////    }
////
////    @Override
////    public void mouseClicked(float mouseX, float mouseY, int button) {
////        if (manager.isExtraSelected()) return;
////
////        ModuleCategory currentCategory = manager.getSelectedCategory();
////        if (currentCategory == null) return;
////
////        float moduleX = getModuleX();
////        float scrollTop = getScrollTop();
////        float scrollBottom = getScrollBottom();
////        float itemHeight = getItemHeight();
////        float spacing = getSpacing();
////        float moduleWidth = getModuleWidth();
////        float startY = scrollTop + scrollOffset;
////
////        if (mouseX < moduleX + 10f ||
////                mouseX > moduleX + 10f + getWidth() - 20f ||
////                mouseY < scrollTop ||
////                mouseY > scrollBottom) {
////            return;
////        }
////
////        List<ClientModule> modules = getModules();
////
////        for (int i = 0; i < modules.size(); i++) {
////            ClientModule module = modules.get(i);
////
////            int column = i % 2;
////            int row = i / 2;
////
////            float currentX = moduleX + 10f + column * (moduleWidth + spacing);
////            float currentY = startY + row * (itemHeight + spacing);
////
////            if (mouseX < currentX ||
////                    mouseX > currentX + moduleWidth ||
////                    mouseY < currentY ||
////                    mouseY > currentY + itemHeight) {
////                continue;
////            }
////
////            if (button == 0) {
////                module.toggle();
////            }
////
////            return;
////        }
////    }
////
////    @Override
////    public void mouseScrolled(float mouseX, float mouseY, double amount) {
////        if (manager.isExtraSelected()) return;
////
////        ModuleCategory currentCategory = manager.getSelectedCategory();
////        if (currentCategory == null) return;
////
////        float moduleX = getModuleX();
////        float scrollTop = getScrollTop();
////        float scrollBottom = getScrollBottom();
////        float width = getWidth();
////
////        if (mouseX < moduleX + 10f ||
////                mouseX > moduleX + 10f + width - 20f ||
////                mouseY < scrollTop ||
////                mouseY > scrollBottom) {
////            return;
////        }
////
////        List<ClientModule> modules = getModules();
////
////        updateScrollBounds(modules.size());
////
////        targetScrollOffset += (float) (amount * 12.0);
////        targetScrollOffset = Math.max(-maxScroll, Math.min(0f, targetScrollOffset));
////
////        savedScrollOffset = targetScrollOffset;
////        savedCategory = currentCategory;
////    }
////
////    private List<String> wrapText(String text, float maxWidth) {
////        List<String> lines = new ArrayList<>();
////
////        if (text == null || text.isEmpty()) {
////            lines.add("");
////            return lines;
////        }
////
////        String[] words = text.split(" ");
////        StringBuilder currentLine = new StringBuilder();
////
////        for (String word : words) {
////            String testLine = currentLine.isEmpty()
////                    ? word
////                    : currentLine + " " + word;
////
////            if (testLine.length() * (5.2f * 0.65f) > maxWidth && !currentLine.isEmpty()) {
////                lines.add(currentLine.toString());
////                currentLine = new StringBuilder(word);
////            } else {
////                currentLine = new StringBuilder(testLine);
////            }
////        }
////
////        if (!currentLine.isEmpty()) {
////            lines.add(currentLine.toString());
////        }
////
////        return lines;
////    }
////}