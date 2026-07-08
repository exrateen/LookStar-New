package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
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

@ModuleMetadata(
        name = "Animation",
        description = "Анимация элементов интерфейса (Таб и Хотбар)",
        category = ModuleCategory.VISUAL
)
public class AnimationModule extends ClientModule {

    private final BooleanSetting tabEnabled = new BooleanSetting("Анимировать Таб", true);

    private final BooleanSetting hotbarEnabled = new BooleanSetting("Анимировать Хотбар", true);

    private final ModeSetting tabMode = new ModeSetting("Режим Таба", "Scale", "Scale", "Slide");

    private final NumberSetting tabDuration = new NumberSetting("Скорость Таба", 100.0, 300.0, 1000.0);

    private final NumberSetting hotbarDuration = new NumberSetting("Скорость Хотбара", 50.0, 250.0, 1000.0);

    private final Animation tabAnim = new Animation(300, Easing.CIRC_OUT);

    private final Animation hotbarAnim = new Animation(250, Easing.CUBIC_OUT);

    private int lastSlot = -1;

    private float oldX = -1;
    private float targetX = -1;

    public AnimationModule() {
        addSettings(tabEnabled, tabMode, hotbarEnabled, tabDuration, hotbarDuration);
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

        if (!mc.options.keyPlayerList.isDown()
                && tabAnim.getOutput() > 0.005) {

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

        Objective objective =
                scoreboard.getDisplayObjective(DisplaySlot.LIST);

        Matrix3x2fStack stack = graphics.pose();

        applyTabTransformations(stack, tabAnim.getOutput());

        mc.gui.getTabList().render(graphics, mc.getWindow().getGuiScaledWidth(), scoreboard, objective);

        stack.popMatrix();
    }

    private void applyTabTransformations(
            Matrix3x2fStack stack,
            double progress
    ) {

        stack.pushMatrix();

        float centerX =
                (float) mc.getWindow().getGuiScaledWidth() / 2f;

        float topY = 10f;

        if (tabMode.is("Scale")) {

            stack.translate(centerX, topY);

            float scale = (float) (0.4 + 0.6 * progress);

            stack.scale(scale, scale);

            stack.translate(-centerX, -topY);

            float slideOffset =
                    (float) (10 * (1 - progress));

            stack.translate(0, -slideOffset);

        } else if (tabMode.is("Slide")) {

            /*
             * 0.0 = скрыт
             * 1.0 = показан
             */

            float hiddenOffset = -150f;

            float yOffset =
                    (float) (hiddenOffset * (1.0 - progress));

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
                oldX = (oldX == -1)
                        ? currentTargetX
                        : getAnimatedHotbarX();
            } else {
                oldX = currentTargetX;
            }

            targetX = currentTargetX;
            lastSlot = currentSlot;

            hotbarAnim.setDuration(
                    (long) hotbarDuration.getCurrent()
            );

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

        return (float) (
                oldX + (targetX - oldX) * progress
        );
    }

    @Override
    public void onDisable() {

        lastSlot = -1;

        oldX = -1;

        tabAnim.reset();
        hotbarAnim.reset();

        super.onDisable();
    }
}
