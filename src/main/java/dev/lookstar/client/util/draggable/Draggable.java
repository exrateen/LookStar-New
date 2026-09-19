package dev.lookstar.client.util.draggable;

public class Draggable {
    /**
     * Скольжение элемента к цели — покадровый lerp (как smooth() в меню visauls).
     * Анимация с перезапуском здесь не подходит: при движении мыши цель меняется
     * каждый кадр и анимация, начатая заново, не успевает продвинуться — элемент
     * «замерзает». Lerp даёт ту же короткую доводку без зависаний.
     */
    private static final float MOVE_SMOOTHING = 0.35F;
    private static final float SNAP_EPSILON = 0.05F;

    private float x;
    private float y;
    private float width;
    private float height;
    private float targetX;
    private float targetY;
    private float dragX;
    private float dragY;
    private boolean dragging;
    private boolean centered;

    private float boundsWidth = -1.0F;
    private float boundsHeight = -1.0F;

    // номинальный размер для клампа: у элементов с динамической высотой
    // (стек уведомлений) реальный рост не должен выталкивать якорь к краю
    private float nominalWidth = -1.0F;
    private float nominalHeight = -1.0F;

    public Draggable(float x, float y, float width, float height) {
        this.x = x;
        this.y = y;
        this.targetX = x;
        this.targetY = y;
        this.width = width;
        this.height = height;
    }

    public void onDraw(int mouseX, int mouseY, float boundsWidth, float boundsHeight) {
        if (dragging) {
            targetX = mouseX - dragX;
            targetY = mouseY - dragY;
        }

        clampToBounds(boundsWidth, boundsHeight);

        x = smoothTo(x, targetX);
        y = smoothTo(y, targetY);

        clampToBounds(boundsWidth, boundsHeight);
    }

    private static float smoothTo(float value, float target) {
        float next = value + (target - value) * MOVE_SMOOTHING;
        if (Math.abs(target - next) < SNAP_EPSILON) {
            return target;
        }
        return next;
    }

    public void clampToBounds(float boundsWidth, float boundsHeight) {
        this.boundsWidth = boundsWidth;
        this.boundsHeight = boundsHeight;

        targetX = clampX(targetX);
        targetY = clampY(targetY);

        x = clampX(x);
        y = clampY(y);
    }

    public void onClick(int mouseX, int mouseY, int button) {
        if (button == 0 && isHovered(mouseX, mouseY)) {
            dragX = mouseX - x;
            dragY = mouseY - y;
            dragging = true;
        }
    }

    public void onRelease(int button) {
        if (button == 0) {
            dragging = false;
            clampToKnownBounds();
        }
    }

    public boolean isHovered(int mouseX, int mouseY) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    public float getAnimatedScale() {
        return 1.0F;
    }

    public void setPosition(float x, float y) {
        this.x = x;
        this.y = y;
        this.targetX = x;
        this.targetY = y;
        clampToKnownBounds();
    }

    private void clampToKnownBounds() {
        if (boundsWidth >= 0.0F && boundsHeight >= 0.0F) {
            clampToBounds(boundsWidth, boundsHeight);
        }
    }

    public void setNominalBounds(float nominalWidth, float nominalHeight) {
        this.nominalWidth = nominalWidth;
        this.nominalHeight = nominalHeight;
    }

    private float clampX(float value) {
        if (boundsWidth < 0.0F) return value;
        float size = nominalWidth >= 0.0F ? nominalWidth : width;
        return clamp(value, 0.0F, Math.max(0.0F, boundsWidth - size));
    }

    private float clampY(float value) {
        if (boundsHeight < 0.0F) return value;
        float size = nominalHeight >= 0.0F ? nominalHeight : height;
        return clamp(value, 0.0F, Math.max(0.0F, boundsHeight - size));
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    public void setCentered(boolean centered) {
        this.centered = centered;
    }

    public boolean isCentered() {
        return centered;
    }

    public float getX() {
        return x;
    }

    public void setX(float x) {
        this.x = x;
        this.targetX = x;
        clampToKnownBounds();
    }

    public float getY() {
        return y;
    }

    public void setY(float y) {
        this.y = y;
        this.targetY = y;
        clampToKnownBounds();
    }

    public float getWidth() {
        return width;
    }

    public void setWidth(float width) {
        if (this.centered && this.width > 0 && this.width != width) {
            float diff = width - this.width;
            this.x -= diff / 2.0F;
            this.targetX -= diff / 2.0F;
        }
        this.width = width;
        clampToKnownBounds();
    }

    public float getHeight() {
        return height;
    }

    public void setHeight(float height) {
        this.height = height;
        clampToKnownBounds();
    }

    public float getTargetX() {
        return targetX;
    }

    public void setTargetX(float targetX) {
        this.targetX = targetX;
        clampToKnownBounds();
    }

    public float getTargetY() {
        return targetY;
    }

    public void setTargetY(float targetY) {
        this.targetY = targetY;
        clampToKnownBounds();
    }

    public float getDragX() {
        return dragX;
    }

    public void setDragX(float dragX) {
        this.dragX = dragX;
    }

    public float getDragY() {
        return dragY;
    }

    public void setDragY(float dragY) {
        this.dragY = dragY;
    }

    public boolean isDragging() {
        return dragging;
    }

    public void setDragging(boolean dragging) {
        this.dragging = dragging;
    }

    public float getBoundsWidth() {
        return boundsWidth;
    }

    public float getBoundsHeight() {
        return boundsHeight;
    }
}