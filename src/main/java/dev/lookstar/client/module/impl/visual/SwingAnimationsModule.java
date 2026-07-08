package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.item.CurrentSwingDurationEvent;
import dev.lookstar.client.event.payload.render.item.HeldItemSwingEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;


@ModuleMetadata(name = "SwingAnimations", description = "Настраивает анимацию взмаха руки и предмета", category = ModuleCategory.VISUAL)
public class SwingAnimationsModule extends ClientModule {

    public ModeSetting swingType = new ModeSetting("Тип взмаха", "Chop",
            "Chop", "Swipe", "Down", "Smooth", "Smooth 2", "Power", "Feast", "Twist", "Default");

    public NumberSetting hitStrength = new NumberSetting("Сила взмаха", 0.5, 1.0, 3.0);
    public NumberSetting swingSpeed = new NumberSetting("Длительность взмаха", 0.5, 1.0, 4.0);

    public BooleanSetting onlySwing = new BooleanSetting("Только при взмахе", false);

    public SwingAnimationsModule() {
        addSettings(swingType, hitStrength, swingSpeed);
    }

    @SubscribeEvent
    public void onSwingDuration(CurrentSwingDurationEvent e) {
        e.setAnimation(swingSpeed.getValue());
        e.cancel();
    }

    @SubscribeEvent
    public void onHandAnimation(HeldItemSwingEvent e) {
        if (mc.player == null) return;
        if (e.getHand() != InteractionHand.MAIN_HAND) return;


        InteractionHand activeHand = e.getHand();
        PoseStack matrix = e.getMatrices();

        if (!onlySwing.isEnabled() || mc.player.swingTime != 0) {
            float swingProgress = e.getSwingProgress();
            float strength = hitStrength.getValue();

            boolean isRight = activeHand == InteractionHand.MAIN_HAND ?
                    mc.player.getMainArm() == HumanoidArm.RIGHT :
                    mc.player.getMainArm() == HumanoidArm.LEFT;

            float i = isRight ? 1.0F : -1.0F;

            float sin1 = Mth.sin(swingProgress * swingProgress * (float) Math.PI);
            float sin2 = Mth.sin(Mth.sqrt(swingProgress) * (float) Math.PI);
            float sinSmooth = (float) (Math.sin(swingProgress * Math.PI) * 0.5F);

            if (swingType.is("Chop")) {
                matrix.translate(0.56F * i, -0.44F, -0.72F);
                matrix.translate(0.0F, 0.33F * -0.6F, 0.0F);
                matrix.mulPose(Axis.YP.rotationDegrees(45.0F * i));
                matrix.mulPose(Axis.ZP.rotationDegrees(sin2 * -20.0F * i * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(sin2 * -80.0F * strength));
                matrix.translate(0.4F * i, 0.2F, 0.2F);
                matrix.translate(-0.5F * i, 0.08F, 0.0F);
                matrix.mulPose(Axis.YP.rotationDegrees(20.0F * i));
                matrix.mulPose(Axis.XP.rotationDegrees(-80.0F));
            } else if (swingType.is("Twist")) {
                matrix.translate(i * 0.56F, -0.36F, -0.72F);
                matrix.mulPose(Axis.YP.rotationDegrees(80 * i));
                matrix.mulPose(Axis.XP.rotationDegrees(sin2 * -90 * strength));
                matrix.mulPose(Axis.ZP.rotationDegrees((sin1 - sin2) * 60 * i * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(-30));
                matrix.translate(0, -0.1F, 0.05F);
            } else if (swingType.is("Swipe")) {
                matrix.translate(0.56F * i, -0.32F, -0.72F);
                matrix.mulPose(Axis.YP.rotationDegrees(70 * i));
                matrix.mulPose(Axis.ZP.rotationDegrees(-20 * i));
                matrix.mulPose(Axis.YP.rotationDegrees((sin2 * sin1) * -5 * i * strength));
                matrix.mulPose(Axis.XP.rotationDegrees((sin2 * sin1) * -120 * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(-70));
            } else if (swingType.is("Default")) {
                matrix.translate(i * 0.56F, -0.52F - (sin2 * 0.5F * strength), -0.72F);
                matrix.mulPose(Axis.YP.rotationDegrees(45 * i));
                matrix.mulPose(Axis.YP.rotationDegrees(-45 * i));
            } else if (swingType.is("Down")) {
                matrix.translate(i * 0.56F, -0.32F, -0.72F);
                matrix.mulPose(Axis.YP.rotationDegrees(76 * i));
                matrix.mulPose(Axis.YP.rotationDegrees(sin2 * -5 * i * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(sin2 * -155 * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(-100));
            } else if (swingType.is("Smooth")) {
                matrix.translate(i * 0.56F, -0.42F, -0.72F);
                matrix.mulPose(Axis.YP.rotationDegrees(i * (45.0F + sin1 * -20.0F * strength)));
                matrix.mulPose(Axis.ZP.rotationDegrees(i * sin2 * -20.0F * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(sin2 * -80.0F * strength));
                matrix.mulPose(Axis.YP.rotationDegrees(i * -45.0F));
                matrix.translate(0, -0.1, 0);
            } else if (swingType.is("Smooth 2")) {
                matrix.translate(i * 0.56F, -0.42F, -0.72F);
                matrix.mulPose(Axis.XP.rotationDegrees(sin2 * -80.0F * strength));
                matrix.translate(0, -0.1, 0);
            } else if (swingType.is("Power")) {
                matrix.translate(i * 0.56F, -0.32F, -0.72F);
                matrix.translate((-sinSmooth * sinSmooth * sin1) * i * strength, 0, 0);
                matrix.mulPose(Axis.YP.rotationDegrees(61 * i));
                matrix.mulPose(Axis.ZP.rotationDegrees(sin2 * i * strength));
                matrix.mulPose(Axis.YP.rotationDegrees((sin2 * sin1) * -5 * i * strength));
                matrix.mulPose(Axis.XP.rotationDegrees((sin2 * sin1) * -30 * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(-60));
                matrix.mulPose(Axis.XP.rotationDegrees(sinSmooth * -60 * strength));
            } else if (swingType.is("Feast")) {
                matrix.translate(i * 0.56F, -0.32F, -0.72F);
                matrix.mulPose(Axis.YP.rotationDegrees(30 * i));
                matrix.mulPose(Axis.YP.rotationDegrees(sin2 * 75 * i * strength));
                matrix.mulPose(Axis.XP.rotationDegrees(sin2 * -45 * strength));
                matrix.mulPose(Axis.YP.rotationDegrees(30 * i));
                matrix.mulPose(Axis.XP.rotationDegrees(-80));
                matrix.mulPose(Axis.YP.rotationDegrees(35 * i));
            }

            e.cancel();
        } else {
            float i = (e.getHand() == InteractionHand.MAIN_HAND ?
                    (mc.player.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F) :
                    (mc.player.getMainArm() == HumanoidArm.RIGHT ? -1.0F : 1.0F));
            matrix.translate(i * 0.56F, -0.52F, -0.72F);
        }
    }
}
