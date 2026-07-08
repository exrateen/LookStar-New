package dev.lookstar.client.util.hand;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.HumanoidArm;

public class MainHandSwitcher {

    public static void setHand(HumanoidArm arm) {
        Minecraft mc = Minecraft.getInstance();

        mc.options.mainHand().set(arm);

        mc.options.save();
    }

    public static void toggle() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        HumanoidArm current = mc.options.mainHand().get();
        setHand(current == HumanoidArm.LEFT ? HumanoidArm.RIGHT : HumanoidArm.LEFT);
    }
}
