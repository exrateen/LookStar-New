package dev.lookstar.client.util.draggable;

public class Draggable {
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

        x = targetX;
        y = targetY;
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
            targetX = x;
            targetY = y;
            clampToKnownBounds();
        }
    }

    public boolean isHovered(int mouseX, int mouseY) {
        // x и width теперь всегда отражают реальные физические границы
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

    private float clampX(float value) {
        if (boundsWidth < 0.0F) return value;
        return clamp(value, 0.0F, Math.max(0.0F, boundsWidth - width));
    }

    private float clampY(float value) {
        if (boundsHeight < 0.0F) return value;
        return clamp(value, 0.0F, Math.max(0.0F, boundsHeight - height));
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
        // ✅ FIX: Если элемент центрирован, корректируем X при динамическом изменении ширины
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

//package dev.lookstar.client.util.draggable;
//
//public class Draggable {
//    private float x;
//    private float y;
//    private float width;
//    private float height;
//    private float targetX;
//    private float targetY;
//    private float dragX;
//    private float dragY;
//    private boolean dragging;
//    private float boundsWidth = -1.0F;
//    private float boundsHeight = -1.0F;
//
//    public Draggable(float x, float y, float width, float height) {
//        this.x = x;
//        this.y = y;
//        this.targetX = x;
//        this.targetY = y;
//        this.width = width;
//        this.height = height;
//    }
//
//    public void onDraw(int mouseX, int mouseY, float boundsWidth, float boundsHeight) {
//        if (dragging) {
//            targetX = mouseX - dragX;
//            targetY = mouseY - dragY;
//        }
//        clampToBounds(boundsWidth, boundsHeight);
//        x = targetX;
//        y = targetY;
//    }
//
//    public void clampToBounds(float boundsWidth, float boundsHeight) {
//        this.boundsWidth = boundsWidth;
//        this.boundsHeight = boundsHeight;
//        targetX = clampX(targetX);
//        targetY = clampY(targetY);
//        x = clampX(x);
//        y = clampY(y);
//    }
//
//    public void onClick(int mouseX, int mouseY, int button) {
//        if (button == 0 && isHovered(mouseX, mouseY)) {
//            dragX = mouseX - x;
//            dragY = mouseY - y;
//            dragging = true;
//        }
//    }
//
//    public void onRelease(int button) {
//        if (button == 0) {
//            dragging = false;
//            this.targetX = this.x;
//            this.targetY = this.y;
//            clampToKnownBounds();
//        }
//    }
//
//    public boolean isHovered(int mouseX, int mouseY) {
//        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
//    }
//
//    public float getAnimatedScale() {
//        return 1.0F;
//    }
//
//    public void setPosition(float x, float y) {
//        this.x = x;
//        this.y = y;
//        this.targetX = x;
//        this.targetY = y;
//        clampToKnownBounds();
//    }
//
//    private void clampToKnownBounds() {
//        if (boundsWidth >= 0.0F && boundsHeight >= 0.0F) {
//            clampToBounds(boundsWidth, boundsHeight);
//        }
//    }
//
//    private float clampX(float value) {
//        if (boundsWidth < 0.0F) return value;
//        return clamp(value, 0.0F, Math.max(0.0F, boundsWidth - width));
//    }
//
//    private float clampY(float value) {
//        if (boundsHeight < 0.0F) return value;
//        return clamp(value, 0.0F, Math.max(0.0F, boundsHeight - height));
//    }
//
//    private float clamp(float value, float min, float max) {
//        return Math.max(min, Math.min(max, value));
//    }
//
//    public float getX() {
//        return this.x;
//    }
//
//    public void setX(float x) {
//        this.x = x;
//        this.targetX = x;
//        clampToKnownBounds();
//    }
//
//    public float getY() {
//        return this.y;
//    }
//
//    public void setY(float y) {
//        this.y = y;
//        this.targetY = y;
//        clampToKnownBounds();
//    }
//
//    public float getWidth() {
//        return this.width;
//    }
//
//    public void setWidth(float width) {
//        this.width = width;
//        clampToKnownBounds();
//    }
//
//    public float getHeight() {
//        return this.height;
//    }
//
//    public void setHeight(float height) {
//        this.height = height;
//        clampToKnownBounds();
//    }
//
//    public float getTargetX() {
//        return this.targetX;
//    }
//
//    public void setTargetX(float targetX) {
//        this.targetX = targetX;
//        clampToKnownBounds();
//    }
//
//    public float getTargetY() {
//        return this.targetY;
//    }
//
//    public void setTargetY(float targetY) {
//        this.targetY = targetY;
//        clampToKnownBounds();
//    }
//
//    public float getDragX() {
//        return this.dragX;
//    }
//
//    public void setDragX(final float dragX) {
//        this.dragX = dragX;
//    }
//
//    public float getDragY() {
//        return this.dragY;
//    }
//
//    public void setDragY(final float dragY) {
//        this.dragY = dragY;
//    }
//
//    public boolean isDragging() {
//        return this.dragging;
//    }
//
//    public void setDragging(final boolean dragging) {
//        this.dragging = dragging;
//    }
//
//    public float getBoundsWidth() {
//        return this.boundsWidth;
//    }
//
//    public float getBoundsHeight() {
//        return this.boundsHeight;
//    }
//}
