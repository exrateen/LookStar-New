package dev.lookstar.client.gui.clickgui.panel;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.animation.AnimationMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class ModuleCategoryPanel {
    private static final Minecraft mc = Minecraft.getInstance();

    private final ModuleCategory category;
    private final List<ModuleToggleButton> buttons = new ArrayList<>();
    private float scrollAmount = 0;
    private float targetScrollAmount = 0;
    private float x;
    private float y;
    private float totalContentHeight = 0;

    public ModuleCategoryPanel(ModuleCategory category) {
        this.category = category;
        List<ClientModule> modules = LookStarClient.getInstance().getModuleRegistry().getModules(category);
        for (ClientModule m : modules) {
            buttons.add(new ModuleToggleButton(m));
        }
    }


    public void draw(GuiGraphics context, Matrix4f matrix, float x, float y, int mouseX, int mouseY, String filter, float animationScale, float animationOriginX, float animationOriginY) {
        this.x = x;
        this.y = y;

        GuiRenderer.drawRoundedRect(matrix, x, y, PANEL_W, HEADER_H, 9, COLOR_BG_PANEL, false);
        GuiRenderer.drawOutline(matrix, x + 4, y + 4, PANEL_W - 8, 22, 7, 1.2F, COLOR_RECT_OUTLINE, false);
        GuiRenderer.drawRoundedRect(matrix, x + 5, y + 5, PANEL_W - 10, 20, 6, false, GRAD_ON_TOP, GRAD_ON_BOT);

        MsdfTextRenderer.text(
                context,
                MsdfTextRenderer.HUDICONS,
                category.getIcon(),
                x + 12,
                y + 8.5F,
                13.0F,
                TEXT_COLOR,
                false
        );

        MsdfTextRenderer.text(
                context,
                MsdfTextRenderer.ROUNDBOLD,
                category.getName(),
                x + 32,
                y + 10.5F,
                9.0F,
                TEXT_COLOR,
                false
        );

        float yCols = y + HEADER_H + SPACING;

        GuiRenderer.drawRoundedRect(
                matrix,
                x,
                yCols,
                PANEL_W,
                PANEL_H,
                10,
                COLOR_BG_PANEL,
                false
        );

        GuiRenderer.drawOutline(
                matrix,
                x,
                yCols,
                PANEL_W,
                PANEL_H,
                10,
                1.2F,
                COLOR_OUTLINE,
                false
        );

        scrollAmount = AnimationMath.lerp(
                scrollAmount,
                targetScrollAmount,
                0.15F
        );

        double screenHeight = mc.getWindow().getScreenHeight();

        float factorX =
                (float) mc.getWindow().getScreenWidth()
                        / GuiRenderer.getFixedScaledWidth();

        float factorY =
                (float) mc.getWindow().getScreenHeight()
                        / GuiRenderer.getFixedScaledHeight();

        float scissorX =
                transform(x, animationOriginX, animationScale);

        float scissorY =
                transform(yCols + 2, animationOriginY, animationScale);

        float scissorW =
                PANEL_W * animationScale;

        float scissorH =
                (PANEL_H - 8) * animationScale;

        int panelScissorX =
                (int) (scissorX * factorX);

        int panelScissorY =
                (int) (
                        screenHeight
                                - ((scissorY + scissorH) * factorY)
                );

        int panelScissorWidth =
                (int) (scissorW * factorX);

        int panelScissorHeight =
                (int) (scissorH * factorY);

        GL11.glEnable(GL11.GL_SCISSOR_TEST);

        GL11.glScissor(
                panelScissorX,
                panelScissorY,
                panelScissorWidth,
                panelScissorHeight
        );

        try {
            float currentY = yCols + 8 + scrollAmount;
            float tempTotalHeight = 8;

            float clipTop = yCols + 8;
            float clipBottom = yCols + PANEL_H - 8;

            String lcFilter = filter == null
                    ? ""
                    : filter.toLowerCase(java.util.Locale.ROOT);

            for (ModuleToggleButton button : buttons) {

                if (button.getModule().isVisibleInGui()) {
                    continue;
                }

                boolean matches = button.matchesFilter(lcFilter);

                /*
                 * Всегда обновляем searchAnim.
                 *
                 * Поэтому при:
                 * "speed" -> "spe" -> "sp" -> ""
                 * анимация продолжает работать.
                 */
                button.x = x + 6;
                button.y = currentY;
                button.width = PANEL_W - 12;

                /*
                 * Для layout используем полную высоту,
                 * без searchAlpha.
                 */
                float layoutHeight = button.getLayoutHeight();

                /*
                 * Если модуль НЕ подходит под поиск,
                 * даём ему проиграть fade-out,
                 * но НЕ занимаем им место в layout.
                 */
                if (!matches) {
                    button.draw(
                            context,
                            matrix,
                            mouseX,
                            mouseY,
                            animationScale,
                            animationOriginX,
                            animationOriginY,
                            panelScissorX,
                            panelScissorY,
                            panelScissorWidth,
                            panelScissorHeight,
                            false
                    );

                    continue;
                }

                /*
                 * Подходящие модули получают нормальную позицию.
                 */
                boolean culled =
                        currentY + layoutHeight <= clipTop ||
                                currentY >= clipBottom;

                if (!culled) {
                    button.draw(
                            context,
                            matrix,
                            mouseX,
                            mouseY,
                            animationScale,
                            animationOriginX,
                            animationOriginY,
                            panelScissorX,
                            panelScissorY,
                            panelScissorWidth,
                            panelScissorHeight,
                            true
                    );
                }

                /*
                 * Только совпадающие модули двигают layout.
                 */
                currentY += layoutHeight + 4;
                tempTotalHeight += layoutHeight + 4;
            }

            this.totalContentHeight = tempTotalHeight;

            float maxScroll =
                    Math.min(
                            0,
                            -(totalContentHeight - PANEL_H + 15)
                    );

            if (totalContentHeight <= PANEL_H) {
                targetScrollAmount = 0;
                scrollAmount = 0;
            } else {
                targetScrollAmount =
                        Math.max(
                                maxScroll,
                                Math.min(
                                        0,
                                        targetScrollAmount
                                )
                        );
            }

        } finally {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }
//    public void draw(GuiGraphics context, Matrix4f matrix, float x, float y, int mouseX, int mouseY, String filter, float animationScale, float animationOriginX, float animationOriginY) {
//        this.x = x;
//        this.y = y;
//        GuiRenderer.drawRoundedRect(matrix, x, y, PANEL_W, HEADER_H, 9, COLOR_BG_PANEL, false);
//        GuiRenderer.drawOutline(matrix, x + 4, y + 4, PANEL_W - 8, 22, 7, 1.2F, COLOR_RECT_OUTLINE, false);
//        GuiRenderer.drawRoundedRect(matrix, x + 5, y + 5, PANEL_W - 10, 20, 6, false, GRAD_ON_TOP, GRAD_ON_BOT);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONS, category.getIcon(), x + 12, y + 8.5F, 13.0F, TEXT_COLOR, false);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, category.getName(), x + 32, y + 10.5F, 9.0F, TEXT_COLOR, false);
//
//        float yCols = y + HEADER_H + SPACING;
//        GuiRenderer.drawRoundedRect(matrix, x, yCols, PANEL_W, PANEL_H, 10, COLOR_BG_PANEL, false);
//        GuiRenderer.drawOutline(matrix, x, yCols, PANEL_W, PANEL_H, 10, 1.2F, COLOR_OUTLINE, false);
//
//        scrollAmount = AnimationMath.lerp(scrollAmount, targetScrollAmount, 0.15F);
//
//        double screenHeight = mc.getWindow().getScreenHeight();
//        float factorX = (float) mc.getWindow().getScreenWidth() / GuiRenderer.getFixedScaledWidth();
//        float factorY = (float) mc.getWindow().getScreenHeight() / GuiRenderer.getFixedScaledHeight();
//
//        float scissorX = transform(x, animationOriginX, animationScale);
//        float scissorY = transform(yCols + 2, animationOriginY, animationScale);
//        float scissorW = PANEL_W * animationScale;
//        float scissorH = (PANEL_H - 8) * animationScale;
//
//        int panelScissorX = (int) (scissorX * factorX);
//        int panelScissorY = (int) (screenHeight - ((scissorY + scissorH) * factorY));
//        int panelScissorWidth = (int) (scissorW * factorX);
//        int panelScissorHeight = (int) (scissorH * factorY);
//
//        GL11.glEnable(GL11.GL_SCISSOR_TEST);
//        GL11.glScissor(panelScissorX, panelScissorY, panelScissorWidth, panelScissorHeight);
//        try {
//float currentY = yCols + 8 + scrollAmount;
//        float tempTotalHeight = 8;
//        float clipBottom = yCols + PANEL_H - 8;
//
//        String lcFilter = filter.toLowerCase();
//
//        for (ModuleToggleButton button : buttons) {
//            if (button.getModule().isVisibleInGui()) continue;
//
//            boolean matches = button.matchesFilter(lcFilter);
//
//            button.x = x + 6;
//            button.y = currentY;
//            button.width = PANEL_W - 12;
//
//            float h = button.getFullHeight();
//            boolean culled = currentY + h <= yCols + 8 || currentY >= clipBottom;
//            if (!culled) {
//                button.draw(context, matrix, mouseX, mouseY, animationScale, animationOriginX, animationOriginY, panelScissorX, panelScissorY, panelScissorWidth, panelScissorHeight, matches);
//            }
//
//            if (h > 0.1F) {
//                    float step = h + 4;
//                    currentY += step;
//                    tempTotalHeight += step;
//                }
//            }
//
//            this.totalContentHeight = tempTotalHeight;
//            float maxScroll = Math.min(0, -(totalContentHeight - PANEL_H + 15));
//            if (targetScrollAmount < maxScroll && totalContentHeight > PANEL_H) {
//                targetScrollAmount = maxScroll;
//            } else if (totalContentHeight <= PANEL_H) {
//                targetScrollAmount = 0;
//            }
//        } finally {
//            GL11.glDisable(GL11.GL_SCISSOR_TEST);
//        }
//    }

    public void mouseClicked(double mouseX, double mouseY, int button, String filter) {
        float yCols = y + HEADER_H + SPACING;
        if (mouseX >= x && mouseX <= x + PANEL_W && mouseY >= yCols && mouseY <= yCols + PANEL_H) {
            String lcFilter = filter.toLowerCase();
            for (ModuleToggleButton mb : buttons) {
                if (mb.getModule().isVisibleInGui()) continue;
                boolean matches = mb.matchesFilter(lcFilter);

                if (!matches || mb.getFullHeight() < 5.0F) continue;

                if (mouseY >= mb.y && mouseY <= mb.y + mb.getFullHeight()) {
                    mb.mouseClicked(mouseX, mouseY, button);
                    break;
                }
            }
        }
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
        for (ModuleToggleButton mb : buttons) {
            if (mb.getModule().isVisibleInGui()) continue;
            mb.mouseReleased(mouseX, mouseY, button);
        }
    }

    public void onMouseScroll(double mouseX, double mouseY, double amount) {
        float yCols = y + HEADER_H + SPACING;
        if (mouseX >= x && mouseX <= x + PANEL_W && mouseY >= yCols && mouseY <= yCols + PANEL_H) {
            if (totalContentHeight < PANEL_H) {
                targetScrollAmount = 0;
                return;
            }
            targetScrollAmount += (float) (amount * 25);
            float maxScroll = -(totalContentHeight - PANEL_H + 10);
            targetScrollAmount = Math.min(0, Math.max(targetScrollAmount, maxScroll));
        }
    }

    public void updatePositions(float x, float y) {
        this.x = x;
        this.y = y;
    }

    private float transform(float value, float origin, float scale) {
        return origin + (value - origin) * scale;
    }

    public List<ModuleToggleButton> getButtons() { return this.buttons; }

    public ClientModule getHoveredModule(double mouseX, double mouseY, String filter) {
        float bodyTop = y + HEADER_H + SPACING + 2;
        float bodyBottom = bodyTop + PANEL_H - 8;
        if (mouseY < bodyTop || mouseY > bodyBottom) return null;
        String lcFilter = filter.toLowerCase();
        for (ModuleToggleButton btn : buttons) {
            if (btn.getModule().isVisibleInGui()) continue;
            boolean matches = btn.matchesFilter(lcFilter);
            if (!matches) continue;
            if (mouseX >= btn.x && mouseX <= btn.x + btn.width && mouseY >= btn.y && mouseY <= btn.y + MODULE_H) {
                return btn.getModule();
            }
        }
        return null;
    }
    public float getX() { return this.x; }
    public float getY() { return this.y; }
}