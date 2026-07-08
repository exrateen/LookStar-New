//package dev.lookstar.client.module.impl.pvp;
//
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.util.math.ElapsedTimer;
//import net.minecraft.client.Minecraft;
//import net.minecraft.world.InteractionHand;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//
//@ModuleMetadata(
//        name = "FastExp",
//        category = ModuleCategory.PVP,
//        description = "modules.descriptions.fast_exp"
//)
//public class FastExpModule extends ClientModule {
//
//    // delay in ms
//    private final NumberSetting delay = new NumberSetting("Delay", 0, 0, 1000);
//
//    private final ElapsedTimer timer = new ElapsedTimer();
//    private boolean active = false;
//
//    public void onRightClickPress() {
//        Minecraft mc = Minecraft.getInstance();
//
//        if (mc.player != null &&
//                mc.player.getMainHandItem().getItem() == Items.EXPERIENCE_BOTTLE) {
//
//            active = true;
//            timer.reset();
//        }
//    }
//
//    public void onRightClickRelease() {
//        active = false;
//    }
//
//    @Override
//    public void onDisable() {
//        active = false;
//    }
//
//    public void onTick() {
//        Minecraft mc = Minecraft.getInstance();
//
//        Player player = mc.player;
//        if (player == null || mc.screen != null) return;
//        if (!active) return;
//
//        ItemStack stack = player.getMainHandItem();
//        if (stack.getItem() != Items.EXPERIENCE_BOTTLE) return;
//
//        long delayMs = (long) delay.getValue();
//
//        if (timer.passedMs(delayMs)) {
//            if (mc.gameMode != null) {
//                mc.gameMode.useItem(player, InteractionHand.MAIN_HAND);
//            }
//            timer.reset();
//        }
//    }
//}