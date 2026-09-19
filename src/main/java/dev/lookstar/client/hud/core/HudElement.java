package dev.lookstar.client.hud.core;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import dev.lookstar.client.hud.drag.HudDragController;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import dev.lookstar.client.util.draggable.Draggable;
import net.minecraft.client.gui.GuiGraphics;

public abstract class HudElement extends ClientModule {
    private static final int DEFAULT_FADE_DURATION = 350;
    protected final Draggable drag;
    protected boolean fadingOut;

    protected final Animation fade = new Animation(getFadeDuration(), Easing.CUBIC_IN_OUT);
    private final HudDragController dragController = new HudDragController();

    public HudElement(float x, float y, float width, float height) {
        this.drag = new Draggable(x, y, width, height);
        loadSavedPosition();
    }

    protected int getFadeDuration() {
        return DEFAULT_FADE_DURATION;
    }

    protected void startFadeIn() {
        fadingOut = false;
        fade.reset();
        fade.start();
    }

    protected void startFadeOut() {
        fade.reverse();
        fadingOut = true;
    }

    protected boolean handleFade() {
        return handleFadeOut(fade);
    }

    protected float getFadeAlpha() {
        return (float) fade.getOutput();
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
        dragController.clampToScreen(this);
    }

    @Override
    public void onDisable() {
        dragController.onDisable(this);
        super.onDisable();
    }

    protected boolean handleFadeOut(Animation anim) {
        if (!fadingOut) return false;
        if (anim.getOutput() <= 0.01 && anim.isFinished()) {
            fadingOut = false;
            super.onDisable();
            return true;
        }
        return false;
    }

    @SubscribeEvent
    public void onMouse(MouseButtonEvent event) {
        dragController.handleMouse(this, event);
    }

    protected void updateDrag() {
        dragController.updateDrag(this);
    }

    protected void updateDrag(GuiGraphics context) {
        dragController.updateDrag(this, context);
    }

    public Draggable getDrag() {
        return this.drag;
    }

    /**
     * Элементы с меняющимся размером (стек уведомлений) разрешают коллизии
     * постоянно, а не только во время перетаскивания.
     */
    public boolean dynamicCollision() {
        return false;
    }
}
