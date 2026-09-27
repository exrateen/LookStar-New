package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.ChatAdditionEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.event.payload.render.RenderChatEvent;
import dev.lookstar.client.event.payload.render.RenderChatLineEvent;
import dev.lookstar.client.event.payload.render.RenderSelectionEvent;
import dev.lookstar.client.event.payload.render.RenderTabEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix3x2fStack;

@ModuleMetadata(name = "Animation", description = "Анимация элементов интерфейса (Чат, Таб и Хотбар)", category = ModuleCategory.VISUAL)
public class AnimationModule extends ClientModule {

    private static final double NANOS_PER_MILLI = 1_000_000.0D;
    private static final double TICK_MILLIS = 50.0D;

    private static final double CHAT_FADE_OUT_START_MILLIS = 9_000.0D;
    private static final double CHAT_FADE_OUT_LENGTH_MILLIS = 1_000.0D;

    private final BooleanSetting tabEnabled = new BooleanSetting("Анимировать Таб", true);
    private final BooleanSetting hotbarEnabled = new BooleanSetting("Анимировать Хотбар", true);
    private final BooleanSetting chatEnabled = new BooleanSetting("Анимировать Чат", true);
    private final BooleanSetting chatExitEnabled = new BooleanSetting("Анимировать Исчезновение", true);
    private final ModeSetting tabMode = new ModeSetting("Режим Таба", "Scale", "Scale", "Slide");
    private final NumberSetting tabDuration = new NumberSetting("Скорость Таба", 100.0, 300.0, 1000.0);
    private final NumberSetting hotbarDuration = new NumberSetting("Скорость Хотбара", 50.0, 250.0, 1000.0);
    private final ModeSetting chatMode = new ModeSetting("Режим Чата", "Slide", "Slide", "Fade", "Slide + Fade");
    private final ModeSetting chatPart = new ModeSetting("Что Анимировать", "Всё", "Всё", "Только текст");
    private final NumberSetting chatDuration = new NumberSetting("Скорость Чата", 100.0, 400.0, 1000.0);
    private final NumberSetting chatDisplacement = new NumberSetting("Сдвиг Чата", 0.0, 0.5, 3.0);
    private final NumberSetting chatDisplacementDuration = new NumberSetting("Скорость Сдвига", 50.0, 450.0, 600.0);
    private final Animation tabAnim = new Animation(300, Easing.CIRC_OUT);
    private final Animation hotbarAnim = new Animation(250, Easing.CUBIC_OUT);

    private int lastSlot = -1;

    private float oldX = -1;
    private float targetX = -1;

    private int lastChatAdditionTick = Integer.MIN_VALUE;

    private long lastChatAdditionNanos = -1L;

    private int lastObservedTick = Integer.MIN_VALUE;

    private long lastObservedNanos = -1L;

    public AnimationModule() {
        addSettings(tabEnabled, tabMode, hotbarEnabled, tabDuration, hotbarDuration,chatEnabled, chatMode, chatPart, chatExitEnabled, chatDuration, chatDisplacement, chatDisplacementDuration);
    }

    @SubscribeEvent
    public void onChatAddition(ChatAdditionEvent e) {
        if (!chatEnabled.isEnabled()) return;

        this.lastChatAdditionTick = mc.gui.getGuiTicks();
        this.lastChatAdditionNanos = System.nanoTime();
    }

    @SubscribeEvent
    public void onRenderChat(RenderChatEvent e) {
        this.trackTick(e.getTickCount());

        if (!chatEnabled.isEnabled()) return;

        e.setOffsetY(this.calculateChatDisplacement(e));
    }

    @SubscribeEvent
    public void onRenderChatLine(RenderChatLineEvent e) {
        if (!chatEnabled.isEnabled()) return;

        boolean slide = !chatMode.is("Fade");
        boolean fade = !chatMode.is("Slide");

        if (!slide && !fade) return;

        e.setTextOnly(chatPart.is("Только текст"));

        float vanish = chatExitEnabled.isEnabled() ? this.getChatLineDisappearProgress(e) : 0.0F;

        if (vanish > 0.0F) {
            float reversed = Easing.SINE_IN_OUT.ease(vanish, 0.0F, 1.0F, 1.0F);

            if (slide) {
                e.setXOffset(-e.getWidth() * reversed);
            }

            if (fade) {
                e.setAlphaScale(1.0F - reversed);
            }

            return;
        }

        float progress = this.getChatLineProgress(e);

        if (progress >= 1.0F) return;

        float eased = Easing.SINE_IN_OUT.ease(progress, 0.0F, 1.0F, 1.0F);

        if (slide) {
            e.setXOffset(-e.getWidth() * (1.0F - eased));
        }

        if (fade) {
            e.setAlphaScale(eased);
        }
    }

    private void trackTick(int tick) {
        if (tick == this.lastObservedTick) return;

        this.lastObservedTick = tick;
        this.lastObservedNanos = System.nanoTime();
    }

    private float calculateChatDisplacement(RenderChatEvent e) {
        double duration = chatDisplacementDuration.getCurrent();

        if (duration <= 0.0D || lastChatAdditionNanos <= 0L) return 0.0F;

        if (e.getScrollPosition() != 0) return 0.0F;

        double scale = chatDisplacement.getCurrent();

        if (scale <= 0.0D) return 0.0F;

        double alive = (System.nanoTime() - lastChatAdditionNanos) / NANOS_PER_MILLI;

        if (alive < 0.0D || alive >= duration) return 0.0F;

        float progress = (float) Math.min(1.0D, alive / duration);

        float eased = Easing.SINE_OUT.ease(progress, 0.0F, 1.0F, 1.0F);

        return (float) (e.getLineHeight() * scale * (1.0F - eased));
    }

    private float getChatLineProgress(RenderChatLineEvent e) {
        double duration = chatDuration.getCurrent();

        if (duration <= 0.0D) return 1.0F;

        if (lastChatAdditionNanos <= 0L || e.getLine().addedTime() < lastChatAdditionTick) return 1.0F;

        double age = (System.nanoTime() - lastChatAdditionNanos) / NANOS_PER_MILLI;

        if (age <= 0.0D) return 0.0F;

        return (float) Math.min(1.0D, age / duration);
    }

    private float getChatLineDisappearProgress(RenderChatLineEvent e) {
        if (e.getAlpha() >= 1.0F) return 0.0F;

        double age = this.getLineAgeMillis(e);

        if (age < CHAT_FADE_OUT_START_MILLIS) return 0.0F;

        return (float) Math.min(1.0D, (age - CHAT_FADE_OUT_START_MILLIS) / CHAT_FADE_OUT_LENGTH_MILLIS);
    }

    private double getLineAgeMillis(RenderChatLineEvent e) {
        long now = System.nanoTime();

        if (e.getTickCount() != this.lastObservedTick) {
            this.trackTick(e.getTickCount());
        }

        double partial = lastObservedNanos <= 0L ? 0.0D : (now - lastObservedNanos) / NANOS_PER_MILLI;

        return (e.getTickCount() - e.getLine().addedTime()) * TICK_MILLIS + partial;
    }

    @SubscribeEvent
    public void onHudRender(HudRenderEvent e) {
        if (!tabEnabled.isEnabled()) return;

        tabAnim.setDuration((long) tabDuration.getCurrent());

        if (mc.options.keyPlayerList.isDown()) {
            tabAnim.start();
        } else {
            tabAnim.reverse();
        }

        if (!mc.options.keyPlayerList.isDown() && tabAnim.getOutput() > 0.005) {
            drawForcedTab(e.getContext());
        }
    }

    @SubscribeEvent
    public void onRenderTab(RenderTabEvent e) {
        if (!tabEnabled.isEnabled()) return;

        if (mc.options.keyPlayerList.isDown()) {

            Matrix3x2fStack stack = e.getPose();

            if (e.getStage() == RenderTabEvent.Stage.BEFORE) {
                applyTabTransformations(stack, tabAnim.getOutput());
            } else if (e.getStage() == RenderTabEvent.Stage.AFTER) {
                stack.popMatrix();
            }
        }
    }

    private void drawForcedTab(GuiGraphics graphics) {
        if (mc.level == null) return;

        Scoreboard scoreboard = mc.level.getScoreboard();

        Objective objective = scoreboard.getDisplayObjective(DisplaySlot.LIST);

        Matrix3x2fStack stack = graphics.pose();

        applyTabTransformations(stack, tabAnim.getOutput());

        mc.gui.getTabList().render(graphics, mc.getWindow().getGuiScaledWidth(), scoreboard, objective);

        stack.popMatrix();
    }

    private void applyTabTransformations(Matrix3x2fStack stack, double progress) {

        stack.pushMatrix();

        float centerX = (float) mc.getWindow().getGuiScaledWidth() / 2f;

        float topY = 10f;

        if (tabMode.is("Scale")) {

            stack.translate(centerX, topY);

            float scale = (float) (0.4 + 0.6 * progress);

            stack.scale(scale, scale);
            stack.translate(-centerX, -topY);

            float slideOffset = (float) (10 * (1 - progress));

            stack.translate(0, -slideOffset);

        } else if (tabMode.is("Slide")) {

            float hiddenOffset = -150f;
            float yOffset = (float) (hiddenOffset * (1.0 - progress));

            stack.translate(0, yOffset);
        }
    }

    @SubscribeEvent
    public void onRenderSelection(RenderSelectionEvent e) {
        if (!hotbarEnabled.isEnabled() || mc.player == null) return;

        int currentSlot = mc.player.getInventory().getSelectedSlot();

        int centerX = e.getGraphics().guiWidth() / 2;

        float currentTargetX = centerX - 91 - 1 + (currentSlot * 20);

        if (lastSlot != currentSlot) {

            if (lastSlot != -1) {
                oldX = (oldX == -1) ? currentTargetX : getAnimatedHotbarX();
            } else {
                oldX = currentTargetX;
            }

            targetX = currentTargetX;
            lastSlot = currentSlot;

            hotbarAnim.setDuration((long) hotbarDuration.getCurrent());

            hotbarAnim.reset();
            hotbarAnim.start();
        }

        float animatedX = getAnimatedHotbarX();

        float offset = animatedX - currentTargetX;

        e.push();

        e.getGraphics().pose().translate(offset, 0.0f);
    }

    private float getAnimatedHotbarX() {
        if (oldX == -1) return targetX;

        double progress = hotbarAnim.getOutput();

        return (float) (oldX + (targetX - oldX) * progress);
    }

    @Override
    public void onDisable() {

        lastSlot = -1;

        oldX = -1;

        lastChatAdditionTick = Integer.MIN_VALUE;

        lastChatAdditionNanos = -1L;

        lastObservedTick = Integer.MIN_VALUE;

        lastObservedNanos = -1L;

        tabAnim.reset();
        hotbarAnim.reset();

        super.onDisable();
    }
}
