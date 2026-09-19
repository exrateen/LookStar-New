package dev.lookstar.client.hud.drag;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import dev.lookstar.client.hud.collision.HudCollisionResolver;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.hud.snap.HudGridSnapper;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.animation.ValueAnimation;
import dev.lookstar.client.util.draggable.Draggable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Перетаскивание HUD-элементов — порт DragComponent из visauls: сетка плавно
 * проявляется, пока тащишь элемент, направляющие розовые линии анимированно
 * переезжают между позициями прилипания, ALT отключает прилипание.
 */
public class HudDragController {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final float MIN_HUD_WIDTH = 960.0F;
    private static final float MIN_HUD_HEIGHT = 540.0F;

    // сетка появляется/скрывается плавно, пока тащишь элемент
    private static final double GRID_FADE_SECONDS = 0.25D;
    // направляющие: позиция плавно переезжает, прозрачность затухает
    private static final double GUIDE_POS_SECONDS = 0.15D;
    private static final double GUIDE_ALPHA_SECONDS = 0.2D;

    private static HudElement activeDragOwner;

    // элемент, который рисует сетку в этом кадре (владелец перетаскивания;
    // после отпускания держит сетку до конца затухания)
    private static HudElement gridOwner;

    // плавное появление/скрытие сетки при перетаскивании (общее для всех элементов)
    private static final ValueAnimation gridAnim = new ValueAnimation();
    // анимации направляющих: X — вертикальные, Y — горизонтальные
    private static final ValueAnimation guideVAlpha = new ValueAnimation();
    private static final ValueAnimation guideHAlpha = new ValueAnimation();
    private static final ValueAnimation guideVPos = new ValueAnimation();
    private static final ValueAnimation guideHPos = new ValueAnimation();

    // направляющие, найденные прилипанием в этом кадре (null — снап к сетке)
    private static Float currentGuideV;
    private static Float currentGuideH;

    // троттлинг общих анимаций и память о последней цели fade сетки
    private static long lastGridAnimTickNs = 0L;
    private static boolean lastGridDragging = false;

    private final HudGridSnapper gridSnapper = new HudGridSnapper();
    private final HudCollisionResolver collisionResolver = new HudCollisionResolver();

    public void handleMouse(HudElement self, MouseButtonEvent event) {
        clampDragToScreen(self);
        if (!self.isState() || isClickableScreen()) {
            self.getDrag().setDragging(false);
            if (activeDragOwner == self) {
                activeDragOwner = null;
            }
            return;
        }
        // протухший владелец (потерянный release, ALT-Tab и т.п.) не должен
        // навсегда блокировать перетаскивание других элементов
        if (activeDragOwner != null && activeDragOwner != self && !activeDragOwner.getDrag().isDragging()) {
            activeDragOwner = null;
        }
        float mouseX = getMouseHudX();
        float mouseY = getMouseHudY();
        if (event.getAction() == 1) {
            if (event.getButton() == 0 && activeDragOwner != null && activeDragOwner != self) {
                return;
            }
            if (event.getButton() == 0 && self.getDrag().isHovered((int) mouseX, (int) mouseY) && isTopHoveredHudElement(self, mouseX, mouseY)) {
                activeDragOwner = self;
                gridOwner = self;
                self.getDrag().onClick((int) mouseX, (int) mouseY, event.getButton());
            }
        } else
        if (event.getAction() == 0) {
            if (activeDragOwner == self && self.getDrag().isDragging()) {
                self.getDrag().onRelease(event.getButton());
                clampDragToScreen(self);
                activeDragOwner = null;
                LookStarClient.getInstance().getConfigManager().saveCurrentConfig();
            } else if (event.getButton() == 0 && self.getDrag().isDragging()) {
                self.getDrag().onRelease(event.getButton());
                clampDragToScreen(self);
                if (activeDragOwner == self) {
                    activeDragOwner = null;
                }
            }
        }
    }

    public void updateDrag(HudElement self) {
        Draggable drag = self.getDrag();
        clampDragToScreen(self);
        boolean dynamic = self.dynamicCollision();
        if (isClickableScreen()) {
            // динамические элементы (стек уведомлений) разрешают коллизии
            // и вне чата — иначе они наезжают на другие элементы в игре
            if (dynamic && !drag.isDragging()) {
                collisionResolver.resolve(self, drag.getX(), drag.getY(), getHudWidth(), getHudHeight());
            }
            if (drag.isDragging()) {
                drag.setDragging(false);
            }
            if (activeDragOwner == self) {
                activeDragOwner = null;
            }
            drag.setTargetX(drag.getX());
            drag.setTargetY(drag.getY());
            updateGridState(false);
            return;
        }
        // самовосстановление рассинхрона владельца и фактического перетаскивания
        if (drag.isDragging() && activeDragOwner != self) {
            if (activeDragOwner == null || !activeDragOwner.getDrag().isDragging()) {
                activeDragOwner = self;
                gridOwner = self;
            } else {
                drag.setDragging(false);
            }
        } else if (!drag.isDragging() && activeDragOwner == self) {
            activeDragOwner = null;
        }
        if (activeDragOwner != null && activeDragOwner != self) {
            updateGridState(isAnyDragging());
            return;
        }
        int mouseX = (int) getMouseHudX();
        int mouseY = (int) getMouseHudY();
        float prevX = drag.getX();
        float prevY = drag.getY();
        drag.onDraw(mouseX, mouseY, (int) getHudWidth(), (int) getHudHeight());
        if (drag.isDragging()) {
            // страховка: сетка всегда привязана к элементу, который тащат прямо сейчас,
            // даже если handleMouse не смог выставить владельца
            if (gridOwner != self) {
                gridOwner = self;
            }
            // зажатый ALT — свободное перемещение без сетки и прилипания
            if (isFreeMovePressed()) {
                currentGuideV = null;
                currentGuideH = null;
            } else {
                HudGridSnapper.SnapResult snap = gridSnapper.applySnapping(drag, collectOtherElements(self));
                currentGuideV = snap.guideX();
                currentGuideH = snap.guideY();
            }
            // разводим наложения после прилипания
            collisionResolver.resolve(self, prevX, prevY, getHudWidth(), getHudHeight());
        } else if (dynamic) {
            collisionResolver.resolve(self, prevX, prevY, getHudWidth(), getHudHeight());
        }
        updateGridState(drag.isDragging());
    }

    public void updateDrag(HudElement self, GuiGraphics context) {
        updateDrag(self);
        if (isClickableScreen()) {
            return;
        }
        Draggable drag = self.getDrag();
        float scale = drag.getAnimatedScale();
        if (scale > 1.001F) {
            Matrix3x2fStack matrixStack = context.pose();
            float centerX = drag.getX() + drag.getWidth() / 2.0F;
            float centerY = drag.getY() + drag.getHeight() / 2.0F;
            matrixStack.translate(centerX, centerY);
            matrixStack.scale(scale, scale);
            matrixStack.translate(-centerX, -centerY);
        }
        // сетку рисует только владелец перетаскивания — ровно один раз за кадр
        if (gridOwner == self) {
            renderGridFrame(context);
        }
    }

    public void onDisable(HudElement self) {
        if (activeDragOwner == self) {
            activeDragOwner = null;
        }
        if (gridOwner == self) {
            gridOwner = null;
        }
        self.getDrag().setDragging(false);
    }

    public void clampToScreen(HudElement self) {
        self.getDrag().clampToBounds((int) getHudWidth(), (int) getHudHeight());
    }

    // ── сетка и направляющие (порт post()/drawGrid()/drawGuides() из visauls) ──

    private static boolean isAnyDragging() {
        return activeDragOwner != null && activeDragOwner.getDrag().isDragging();
    }

    private static void updateGridState(boolean dragging) {
        // общие анимации продвигаем максимум раз в миллисекунду: каждый элемент
        // вызывает updateGridState за кадр, без троттлинга fade ускоряется в N раз
        long now = System.nanoTime();
        if (now - lastGridAnimTickNs >= 1_000_000L) {
            lastGridAnimTickNs = now;
            gridAnim.update();
            guideVAlpha.update();
            guideHAlpha.update();
            guideVPos.update();
            guideHPos.update();
        }

        if (dragging != lastGridDragging) {
            // смена цели — принудительный перезапуск: safe-проверка иначе
            // блокирует повторный захват во время затухания (toValue остаётся 0)
            gridAnim.run(dragging ? 1 : 0, GRID_FADE_SECONDS, ValueAnimation.SINE_OUT);
            lastGridDragging = dragging;
        } else {
            gridAnim.run(dragging ? 1 : 0, GRID_FADE_SECONDS, ValueAnimation.SINE_OUT, true);
        }

        if (!dragging) {
            currentGuideV = null;
            currentGuideH = null;
            // владелец сетки не должен залипать: как только анимация затухла и
            // никто не тащит — сбрасываем, иначе сетка больше не появится
            if (gridAnim.get() <= 0.01F && gridOwner != null) {
                gridOwner = null;
            }
        }

        updateGuideAnimations();
    }

    private static void updateGuideAnimations() {
        boolean hasV = currentGuideV != null;
        boolean hasH = currentGuideH != null;

        if (hasV) {
            float target = currentGuideV;
            // если линия была скрыта — появляемся сразу на месте, без переезда через экран
            if (guideVAlpha.get() <= 0.01F) guideVPos.set(target);
            else guideVPos.run(target, GUIDE_POS_SECONDS, ValueAnimation.BACK_OUT, true);
        }
        if (hasH) {
            float target = currentGuideH;
            if (guideHAlpha.get() <= 0.01F) guideHPos.set(target);
            else guideHPos.run(target, GUIDE_POS_SECONDS, ValueAnimation.BACK_OUT, true);
        }

        guideVAlpha.run(hasV ? 1 : 0, GUIDE_ALPHA_SECONDS, ValueAnimation.SINE_OUT, true);
        guideHAlpha.run(hasH ? 1 : 0, GUIDE_ALPHA_SECONDS, ValueAnimation.SINE_OUT, true);
    }

    private static void renderGridFrame(GuiGraphics context) {
        if (gridAnim.get() <= 0.01F) {
            gridOwner = null;
            return;
        }

        float width = getHudWidth();
        float height = getHudHeight();
        float alpha = gridAnim.get();

        drawGrid(context, width, height, alpha);
        drawGuides(context, width, height, alpha);
        drawHint(context, width, height, alpha);
    }

    private static void drawGrid(GuiGraphics context, float width, float height, float alpha) {
        int color = rgba(255, 255, 255, (int) (16 * alpha));
        int colorMajor = rgba(255, 255, 255, (int) (34 * alpha));

        int i = 0;
        for (float x = 0; x <= width; x += HudGridSnapper.GRID, i++) {
            GuiRenderer.drawRoundedRect(context, x, 0.0F, 0.5F, height, 0.0F,
                    i % 5 == 0 ? colorMajor : color, false);
        }
        i = 0;
        for (float y = 0; y <= height; y += HudGridSnapper.GRID, i++) {
            GuiRenderer.drawRoundedRect(context, 0.0F, y, width, 0.5F, 0.0F,
                    i % 5 == 0 ? colorMajor : color, false);
        }

        // центральные оси экрана
        int center = rgba(255, 120, 170, (int) (70 * alpha));
        GuiRenderer.drawRoundedRect(context, width / 2.0F, 0.0F, 0.6F, height, 0.0F, center, false);
        GuiRenderer.drawRoundedRect(context, 0.0F, height / 2.0F, width, 0.6F, 0.0F, center, false);
    }

    private static void drawGuides(GuiGraphics context, float width, float height, float alpha) {
        float aV = guideVAlpha.get() * alpha;
        float aH = guideHAlpha.get() * alpha;

        if (aV > 0.01F) {
            int color = rgba(255, 120, 200, (int) (200 * aV));
            GuiRenderer.drawRoundedRect(context, guideVPos.get() - 0.3F, 0.0F, 0.6F, height, 0.0F, color, false);
        }
        if (aH > 0.01F) {
            int color = rgba(255, 120, 200, (int) (200 * aH));
            GuiRenderer.drawRoundedRect(context, 0.0F, guideHPos.get() - 0.3F, width, 0.6F, 0.0F, color, false);
        }
    }

    // подсказка под прицелом, пока тащишь элемент
    private static void drawHint(GuiGraphics context, float width, float height, float alpha) {
        String hint = "ALT - свободное перемещение";
        float fontSize = 15.0F;
        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, hint, fontSize);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, hint,
                width / 2.0F - textWidth / 2.0F, height / 2.0F + 120.0F, fontSize,
                rgba(255, 255, 255, (int) (0.3F * alpha * 255.0F)), false);
    }

    private static int rgba(int r, int g, int b, int a) {
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static boolean isFreeMovePressed() {
        long window = mc.getWindow().handle();
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_ALT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_ALT) == GLFW.GLFW_PRESS;
    }

    private static List<Draggable> collectOtherElements(HudElement self) {
        List<Draggable> others = new ArrayList<>();
        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (module instanceof HudElement hud && hud != self && hud.isState()) {
                others.add(hud.getDrag());
            }
        }
        return others;
    }

    private boolean isClickableScreen() {
        return !(mc.screen instanceof ChatScreen);
    }

    private void clampDragToScreen(HudElement self) {
        clampToScreen(self);
    }

    private boolean isTopHoveredHudElement(HudElement self, float mouseX, float mouseY) {
        HudElement topHovered = null;
        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (module instanceof HudElement hud && hud.isState() && hud.getDrag().isHovered((int) mouseX, (int) mouseY)) {
                topHovered = hud;
            }
        }
        return topHovered == self;
    }

    private static float getHudWidth() {
        return Math.max(MIN_HUD_WIDTH, GuiRenderer.getFixedScaledWidth());
    }

    private static float getHudHeight() {
        return Math.max(MIN_HUD_HEIGHT, GuiRenderer.getFixedScaledHeight());
    }

    private float getMouseHudX() {
        return (float) (GuiRenderer.mouseFixedX());
    }

    private float getMouseHudY() {
        return (float) (GuiRenderer.mouseFixedY());
    }
}

