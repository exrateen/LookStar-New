package dev.lookstar.client.hud.core;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.render.GuiRenderer;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.util.draggable.Draggable;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import org.joml.Matrix3x2fStack;

public abstract class HudElement extends ClientModule {
    private static final float HUD_COLLISION_GAP = 2.0F;
    private static final float HUD_COLLISION_EPSILON = 0.01F;
    private static final int HUD_COLLISION_PASSES = 8;
    private static final float FIXED_GUI_SCALE = 2.0F;
    private static final float MIN_HUD_WIDTH = 960.0F;
    private static final float MIN_HUD_HEIGHT = 540.0F;
    private static final float HUD_GRID_STEP = 10.0F;
    private static final float HUD_GRID_MAJOR_STEP = 50.0F;
    private static final float HUD_GRID_SNAP_DISTANCE = 2.5F;
    private static final int HUD_GRID_MINOR_COLOR = 0x16FFFFFF;
    private static final int HUD_GRID_MAJOR_COLOR = 0x32FFFFFF;
    private static final int HUD_GRID_ANCHOR_COLOR = 0x70FFFFFF;
    private static final int HUD_GRID_COORD_BG = 0xBB111116;
    private static final int HUD_GRID_COORD_TEXT = 0xFFEDEDF4;
    private static HudElement activeDragOwner;
    protected final Draggable drag;

    public HudElement(float x, float y, float width, float height) {
        this.drag = new Draggable(x, y, width, height);
        loadSavedPosition();
    }

    private void loadSavedPosition() {
        if (this.drag != null) {
            this.drag.setX(this.drag.getTargetX());
            this.drag.setY(this.drag.getTargetY());
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        this.drag.setX(this.drag.getTargetX());
        this.drag.setY(this.drag.getTargetY());
        clampDragToScreen();
    }

    @Override
    public void onDisable() {
        if (activeDragOwner == this) {
            activeDragOwner = null;
        }
        drag.setDragging(false);
        super.onDisable();
    }

    private float getHudWidth() {
        return Math.max(MIN_HUD_WIDTH, mc.getWindow().getScreenWidth() / FIXED_GUI_SCALE);
    }

    private float getHudHeight() {
        return Math.max(MIN_HUD_HEIGHT, mc.getWindow().getScreenHeight() / FIXED_GUI_SCALE);
    }

    private float getMouseHudX() {
        return (float) (mc.mouseHandler.xpos() / FIXED_GUI_SCALE);
    }

    private float getMouseHudY() {
        return (float) (mc.mouseHandler.ypos() / FIXED_GUI_SCALE);
    }

    @SubscribeEvent
    public void onMouse(MouseButtonEvent event) {
        clampDragToScreen();
        if (!this.isState() || isClickableScreen()) {
            drag.setDragging(false);
            if (activeDragOwner == this) {
                activeDragOwner = null;
            }
            return;
        }
        float mouseX = getMouseHudX();
        float mouseY = getMouseHudY();
        /*
         * PRESS
         */
        if (event.getAction() == 1) {
            if (event.getButton() == 0 && activeDragOwner != null && activeDragOwner != this) {
                return;
            }
            if (event.getButton() == 0 && drag.isHovered((int) mouseX, (int) mouseY) && isTopHoveredHudElement(mouseX, mouseY)) {
                activeDragOwner = this;
                drag.onClick((int) mouseX, (int) mouseY, event.getButton());
            }
        } else
            /*
             * RELEASE
             */
            if (event.getAction() == 0) {
                if (activeDragOwner == this && drag.isDragging()) {
                    drag.onRelease(event.getButton());
                    clampDragToScreen();
                    activeDragOwner = null;
                    LookStarClient.getInstance().getConfigManager().saveCurrentConfig();
                } else if (event.getButton() == 0 && drag.isDragging()) {
                    drag.onRelease(event.getButton());
                    clampDragToScreen();
                    if (activeDragOwner == this) {
                        activeDragOwner = null;
                    }
                }
            }
    }

    protected void updateDrag() {
        clampDragToScreen();
        if (isClickableScreen()) {
            if (drag.isDragging()) {
                drag.setDragging(false);
            }
            if (activeDragOwner == this) {
                activeDragOwner = null;
            }
            drag.setTargetX(drag.getX());
            drag.setTargetY(drag.getY());
            return;
        }
        if (activeDragOwner != null && activeDragOwner != this) {
            return;
        }
        int mouseX = (int) getMouseHudX();
        int mouseY = (int) getMouseHudY();
        float previousX = drag.getX();
        float previousY = drag.getY();
        drag.onDraw(mouseX, mouseY, (int) getHudWidth(), (int) getHudHeight());
        if (drag.isDragging()) {
            applySoftGridSnap();
            resolveHudCollisions(previousX, previousY);
        }
    }

    protected void updateDrag(GuiGraphics context) {
        updateDrag();
        if (isClickableScreen()) {
            return;
        }
        if (activeDragOwner == this && drag.isDragging()) {
            renderDragGrid(context);
        }
        float scale = drag.getAnimatedScale();
        if (scale > 1.001F) {
            Matrix3x2fStack matrixStack = context.pose();
            float centerX = drag.getX() + drag.getWidth() / 2.0F;
            float centerY = drag.getY() + drag.getHeight() / 2.0F;
            matrixStack.translate(centerX, centerY);
            matrixStack.scale(scale, scale);
            matrixStack.translate(-centerX, -centerY);
        }
    }

    private void applySoftGridSnap() {
        float boundsWidth = getHudWidth();
        float boundsHeight = getHudHeight();
        float snappedX = snapCoordinate(drag.getX());
        float snappedY = snapCoordinate(drag.getY());

        snappedX = clamp(snappedX, 0.0F, Math.max(0.0F, boundsWidth - drag.getWidth()));
        snappedY = clamp(snappedY, 0.0F, Math.max(0.0F, boundsHeight - drag.getHeight()));

        if (Math.abs(snappedX - drag.getX()) > HUD_COLLISION_EPSILON
                || Math.abs(snappedY - drag.getY()) > HUD_COLLISION_EPSILON) {
            drag.setPosition(snappedX, snappedY);
        }
    }

    private float snapCoordinate(float value) {
        float snapped = Math.round(value / HUD_GRID_STEP) * HUD_GRID_STEP;
        return Math.abs(snapped - value) <= HUD_GRID_SNAP_DISTANCE ? snapped : value;
    }

    private void renderDragGrid(GuiGraphics context) {
        float width = getHudWidth();
        float height = getHudHeight();

        for (float x = 0.0F; x <= width; x += HUD_GRID_STEP) {
            boolean major = Math.round(x) % Math.round(HUD_GRID_MAJOR_STEP) == 0;
            int color = major ? HUD_GRID_MAJOR_COLOR : HUD_GRID_MINOR_COLOR;
            GuiRenderer.drawRoundedRect(context, x, 0.0F, 0.65F, height, 0.0F, color, false);
        }

        for (float y = 0.0F; y <= height; y += HUD_GRID_STEP) {
            boolean major = Math.round(y) % Math.round(HUD_GRID_MAJOR_STEP) == 0;
            int color = major ? HUD_GRID_MAJOR_COLOR : HUD_GRID_MINOR_COLOR;
            GuiRenderer.drawRoundedRect(context, 0.0F, y, width, 0.65F, 0.0F, color, false);
        }

        GuiRenderer.drawRoundedRect(context, drag.getX(), 0.0F, 1.0F, height, 0.0F, HUD_GRID_ANCHOR_COLOR, false);
        GuiRenderer.drawRoundedRect(context, 0.0F, drag.getY(), width, 1.0F, 0.0F, HUD_GRID_ANCHOR_COLOR, false);
        renderDragCoordinates(context, width, height);
    }

    private void renderDragCoordinates(GuiGraphics context, float width, float height) {
        String text = "x " + Math.round(drag.getX()) + "  y " + Math.round(drag.getY());
        float fontSize = 7.0F;
        float textWidth = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, text, fontSize);
        float boxWidth = textWidth + 10.0F;
        float boxHeight = 13.0F;
        float boxX = clamp(drag.getX(), 4.0F, Math.max(4.0F, width - boxWidth - 4.0F));
        float preferredY = drag.getY() - boxHeight - 5.0F;
        float boxY = preferredY >= 4.0F ? preferredY : drag.getY() + drag.getHeight() + 5.0F;
        boxY = clamp(boxY, 4.0F, Math.max(4.0F, height - boxHeight - 4.0F));

        GuiRenderer.drawRoundedRect(context, boxX, boxY, boxWidth, boxHeight, 4.0F, HUD_GRID_COORD_BG, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, text, boxX + 5.0F, boxY + 3.0F, fontSize, HUD_GRID_COORD_TEXT, false);
    }

    private boolean isClickableScreen() {
        return !(mc.screen instanceof ChatScreen);
    }

    private void clampDragToScreen() {
        drag.clampToBounds((int) getHudWidth(), (int) getHudHeight());
    }

    private boolean isTopHoveredHudElement(float mouseX, float mouseY) {
        HudElement topHovered = null;
        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (module instanceof HudElement hud && hud.isState() && hud.drag.isHovered((int) mouseX, (int) mouseY)) {
                topHovered = hud;
            }
        }
        return topHovered == this;
    }

    private void resolveHudCollisions(float previousX, float previousY) {
        float x = drag.getX();
        float y = drag.getY();
        float boundsWidth = getHudWidth();
        float boundsHeight = getHudHeight();
        for (int pass = 0; pass < HUD_COLLISION_PASSES; pass++) {
            HudElement blocker = findBlockingHud(x, y);
            if (blocker == null) {
                break;
            }
            float left = blocker.drag.getX() - HUD_COLLISION_GAP;
            float top = blocker.drag.getY() - HUD_COLLISION_GAP;
            float right = blocker.drag.getX() + blocker.drag.getWidth() + HUD_COLLISION_GAP;
            float bottom = blocker.drag.getY() + blocker.drag.getHeight() + HUD_COLLISION_GAP;
            int preferredSide = preferredCollisionSide(previousX, previousY, left, top, right, bottom);
            float bestX = x;
            float bestY = y;
            float bestScore = Float.MAX_VALUE;
            for (int side = 0; side < 4; side++) {
                float candidateX = x;
                float candidateY = y;
                if (side == 0) {
                    candidateX = left - drag.getWidth();
                } else if (side == 1) {
                    candidateX = right;
                } else if (side == 2) {
                    candidateY = top - drag.getHeight();
                } else {
                    candidateY = bottom;
                }
                candidateX = clamp(candidateX, 0.0F, Math.max(0.0F, boundsWidth - drag.getWidth()));
                candidateY = clamp(candidateY, 0.0F, Math.max(0.0F, boundsHeight - drag.getHeight()));
                float overlapPenalty = totalHudOverlapArea(candidateX, candidateY) * 1000000.0F;
                float dx = candidateX - x;
                float dy = candidateY - y;
                float distancePenalty = dx * dx + dy * dy;
                float sidePenalty = preferredSide >= 0 && preferredSide != side ? 1000000.0F : 0.0F;
                float score = overlapPenalty + sidePenalty + distancePenalty;
                if (score < bestScore) {
                    bestScore = score;
                    bestX = candidateX;
                    bestY = candidateY;
                }
            }
            if (Math.abs(bestX - x) <= HUD_COLLISION_EPSILON && Math.abs(bestY - y) <= HUD_COLLISION_EPSILON) {
                break;
            }
            x = bestX;
            y = bestY;
        }
        drag.setPosition(x, y);
    }

    private HudElement findBlockingHud(float x, float y) {
        HudElement best = null;
        float bestArea = 0.0F;
        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (!(module instanceof HudElement hud) || !isCollisionBlocker(hud)) {
                continue;
            }
            float area = hudOverlapArea(hud, x, y);
            if (area > bestArea) {
                bestArea = area;
                best = hud;
            }
        }
        return best;
    }

    private boolean isCollisionBlocker(HudElement hud) {
        return hud != this && hud.isState() && hud.drag.getWidth() > 1.0F && hud.drag.getHeight() > 1.0F;
    }

    private float totalHudOverlapArea(float x, float y) {
        float area = 0.0F;
        for (ClientModule module : LookStarClient.getInstance().getModuleRegistry().getModules()) {
            if (module instanceof HudElement hud && isCollisionBlocker(hud)) {
                area += hudOverlapArea(hud, x, y);
            }
        }
        return area;
    }

    private float hudOverlapArea(HudElement hud, float x, float y) {
        float left = hud.drag.getX() - HUD_COLLISION_GAP;
        float top = hud.drag.getY() - HUD_COLLISION_GAP;
        float right = hud.drag.getX() + hud.drag.getWidth() + HUD_COLLISION_GAP;
        float bottom = hud.drag.getY() + hud.drag.getHeight() + HUD_COLLISION_GAP;
        float overlapW = Math.min(x + drag.getWidth(), right) - Math.max(x, left);
        float overlapH = Math.min(y + drag.getHeight(), bottom) - Math.max(y, top);
        if (overlapW <= 0.0F || overlapH <= 0.0F) {
            return 0.0F;
        }
        return overlapW * overlapH;
    }

    private int preferredCollisionSide(float previousX, float previousY, float left, float top, float right, float bottom) {
        if (previousX + drag.getWidth() <= left) {
            return 0;
        }
        if (previousX >= right) {
            return 1;
        }
        if (previousY + drag.getHeight() <= top) {
            return 2;
        }
        if (previousY >= bottom) {
            return 3;
        }
        return -1;
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public Draggable getDrag() {
        return this.drag;
    }
}