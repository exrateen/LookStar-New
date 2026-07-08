package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.AttackEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata; // Убедитесь, что импорт правильный
import dev.lookstar.client.module.impl.utilities.fakeplayer.FakePlayerEntity;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

// Обязательно добавьте метаданные, иначе будет NullPointerException при вызове super()
@ModuleMetadata(name = "FakePlayer", description = "Spawns a dummy player", category = ModuleCategory.UTILITIES)
public class FakePlayerModule extends ClientModule {

    public static FakePlayerEntity fakePlayer;
    private boolean isInitialized = false;
    private int deathTime;
    private int regenTicks = 0;
    private boolean wasAttackKeyPressed = false;
    private static FakePlayerModule instance;

    public final BooleanSetting autoTotem = new BooleanSetting("Auto Totem", false);
    public final BooleanSetting regen = new BooleanSetting("Regen", true);
    public final BooleanSetting invisibility = new BooleanSetting("Invisibility", false);
    public final ModeSetting armor = new ModeSetting("Armor", "None", "Helmet", "Chestplate", "Leggings", "Boots");

    public FakePlayerModule() {
        addSettings(autoTotem, regen, invisibility, armor);
        instance = this;
    }

    public static FakePlayerModule getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (mc.level == null || mc.player == null) return;
        summonFakePlayer();
    }

    private void summonFakePlayer() {
        destroyFakePlayer();
        if (mc.player != null) {
            fakePlayer = new FakePlayerEntity(mc.level, mc.player.getGameProfile());
        }
        if (mc.player != null) {
            fakePlayer.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        }
        if (mc.level != null) {
            mc.level.addEntity(fakePlayer); // Правильный метод добавления сущности в 1.21+
        }
        isInitialized = true;
    }

    private void destroyFakePlayer() {
        if (fakePlayer != null) {
            fakePlayer.discard(); // Удаление сущности
            fakePlayer = null;
        }
        isInitialized = false;
    }

    @Override
    public void onDisable() {
        super.onDisable();
        destroyFakePlayer();
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (fakePlayer == null || !isInitialized || mc.level == null) return;

        // Использование .get() (если в вашем классе Setting метод называется так)
        if (autoTotem.isEnabled()) {
            if (fakePlayer.getOffhandItem().isEmpty()) {
                fakePlayer.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            }
        }

        if (regen.isEnabled()) {
            if (++regenTicks >= 10) {
                regenTicks = 0;
                fakePlayer.setHealth(Math.min(fakePlayer.getHealth() + 10.0f, 20.0f));
            }
        }

        fakePlayer.setInvisible(invisibility.isEnabled());
        fakePlayer.applyArmor();

        // Логика атаки
        if (mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == fakePlayer) {
            boolean isAttackDown = mc.options.keyAttack.isDown();
            if (isAttackDown && !wasAttackKeyPressed && fakePlayer.hurtTime == 0) {
                // Безопасный вызов damageSources()
                if (mc.player != null) {
                    fakePlayer.handleAttack(mc.player.damageSources().playerAttack(mc.player), 5.0f);
                }
            }
            wasAttackKeyPressed = isAttackDown;
        }

        if (!fakePlayer.isAlive()) {
            if (++deathTime > 10) setState(false);
        }
    }
    @SubscribeEvent
    public void onPacket(AttackEvent event) {
        // Packet handling removed
    }
}
//package dev.lookstar.client.module.impl.utilities;
//
//import com.mojang.authlib.GameProfile;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//import dev.lookstar.client.module.api.*;
//import dev.lookstar.client.module.setting.impl.*;
//import net.minecraft.world.entity.EquipmentSlot;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//
//import java.util.UUID;
//
//@ModuleMetadata(
//        name = "FakePlayer",
//        description = "Training dummy",
//        category = ModuleCategory.UTILITIES
//)
//public class FakePlayerModule extends ClientModule {
//
//    public final BooleanSetting armor = new BooleanSetting("Armor", true);
//    public final BooleanSetting totem = new BooleanSetting("Totem", true);
//
//    public final ModeSetting armorType =
//            new ModeSetting("ArmorType", "Netherite",
//                    "Iron", "Gold", "Diamond", "Netherite");
//
//    private FakePlayerEntity fake;
//
//    @Override
//    public void onEnable() {
//
//        if (mc.player == null || mc.level == null) return;
//
//        fake = new FakePlayerEntity(
//                mc.level,
//                new GameProfile(UUID.randomUUID(), "FakePlayer")
//        );
//
//        fake.copyPosition(mc.player);
//        fake.setHealth(20f);
//
//        mc.level.addEntity(fake); // НЕ addFreshEntity
//
//        applyArmor();
//    }
//
//    public void hit(float dmg) {
//        if (fake != null) {
//            fake.handleAttack(dmg);
//        }
//    }
//
//    private void applyArmor() {
//
//        if (fake == null || !armor.isEnabled()) return;
//
//        switch (armorType.getCurrentMode()) {
//
//            case "Iron" -> {
//                fake.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
//                fake.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
//                fake.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
//                fake.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
//            }
//
//            case "Gold" -> {
//                fake.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
//                fake.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
//                fake.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
//                fake.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
//            }
//
//            case "Diamond" -> {
//                fake.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
//                fake.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
//                fake.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
//                fake.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
//            }
//
//            default -> {
//                fake.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
//                fake.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
//                fake.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
//                fake.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
//            }
//        }
//
//        if (totem.isEnabled()) {
//            fake.setItemSlot(EquipmentSlot.OFFHAND,
//                    new ItemStack(Items.TOTEM_OF_UNDYING));
//        }
//    }
//
//    @SubscribeEvent
//    public void onUpdate(LocalPlayerTickEvent event) {
//        if (fake != null) {
//            // Запрещаем манекену двигаться под действием физики
//            fake.setDeltaMovement(0, 0, 0);
//            fake.xo = fake.getX();
//            fake.yo = fake.getY();
//            fake.zo = fake.getZ();
//        }
//    }
//
//    @Override
//    public void onDisable() {
//        if (fake != null) {
//            fake.discard();
//            fake = null;
//        }
//    }
//}