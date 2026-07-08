package dev.lookstar.client.module.impl.utilities.fakeplayer;

import com.mojang.authlib.GameProfile;
import dev.lookstar.client.module.impl.utilities.FakePlayerModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public class FakePlayerEntity extends RemotePlayer {

    private boolean isSneaking = false;
    private AABB defaultBoundingBox;
    private final Minecraft mc = Minecraft.getInstance();

    public FakePlayerEntity(ClientLevel clientLevel, GameProfile gameProfile) {
        super(clientLevel, new GameProfile(gameProfile.id(), "FakePlayer"));
        copyDataFromLocalPlayer();
    }

    public void copyDataFromLocalPlayer() {
        LocalPlayer localPlayer = mc.player;
        if (localPlayer != null) {
            updateDataFromClientPlayer(localPlayer);
        }
    }

    public void updateDataFromClientPlayer(LocalPlayer localPlayer) {
        this.setPos(localPlayer.getX(), localPlayer.getY(), localPlayer.getZ());
        this.setRot(localPlayer.getYRot(), localPlayer.getXRot());
        this.setRemainingFireTicks(localPlayer.getRemainingFireTicks());
        this.setHealth(localPlayer.getHealth());
        this.setShiftKeyDown(localPlayer.isCrouching());
        this.setSprinting(false);
        this.noPhysics = false;

        this.walkAnimation.setSpeed(localPlayer.walkAnimation.speed());
        defaultBoundingBox = localPlayer.getBoundingBox();

        this.yBodyRot = localPlayer.yBodyRot;
        this.yHeadRot = localPlayer.yHeadRot;

        this.fallDistance = localPlayer.fallDistance;
        this.isSneaking = localPlayer.isCrouching();
        applyArmor();
    }

    public void applyArmor() {
        FakePlayerModule fakePlayerModule = FakePlayerModule.getInstance();
        if (fakePlayerModule == null) return;

        this.setItemSlot(EquipmentSlot.HEAD, fakePlayerModule.armor.is("Helmet") ? new ItemStack(Items.NETHERITE_HELMET) : ItemStack.EMPTY);
        this.setItemSlot(EquipmentSlot.CHEST, fakePlayerModule.armor.is("Chestplate") ? new ItemStack(Items.NETHERITE_CHESTPLATE) : ItemStack.EMPTY);
        this.setItemSlot(EquipmentSlot.LEGS, fakePlayerModule.armor.is("Leggings") ? new ItemStack(Items.NETHERITE_LEGGINGS) : ItemStack.EMPTY);
        this.setItemSlot(EquipmentSlot.FEET, fakePlayerModule.armor.is("Boots") ? new ItemStack(Items.NETHERITE_BOOTS) : ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        if (isSneaking) {
            Vec3 pos = this.position();
            this.setBoundingBox(new AABB(pos.x - 0.3, pos.y, pos.z - 0.3, pos.x + 0.3, pos.y + 1.5, pos.z + 0.3));
        } else if (defaultBoundingBox != null) {
            this.setBoundingBox(defaultBoundingBox);
        }
    }

    @Override
    public boolean isShiftKeyDown() {
        return isSneaking;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(@NonNull Entity entity) {
        // Ничего не делаем, чтобы фейк-игрок не толкал сущности
    }

    @Override
    protected void doPush(@NonNull Entity entity) {
        // Пустой метод отключает "отталкивание" при касании
    }

    @Override
    public boolean canCollideWith(@NonNull Entity entity) {
        return false; // Сущность не будет участвовать в расчетах коллизий
    }


    public void handleAttack(DamageSource source, float incomingDamage) {
        if (mc.level == null) return;

        System.out.println("\n=== FAKE PLAYER HIT START ===");
        System.out.println("IncomingDamage: " + incomingDamage);
        System.out.println("HP BEFORE: " + this.getHealth());
        System.out.println("Absorption BEFORE: " + this.getAbsorptionAmount());
        System.out.println("Offhand: " + this.getOffhandItem());

        float damage = Math.max(0.0F, incomingDamage);

        mc.level.playLocalSound(
                this.getX(),
                this.getY(),
                this.getZ(),
                SoundEvents.PLAYER_ATTACK_CRIT,
                SoundSource.PLAYERS,
                1f,
                1f,
                false
        );//        mc.level.playSound(null, this.getX(), this.getY(), this.getZ(),
//                SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1f, 1f);

        // --- ABSORPTION ---
        float absorption = this.getAbsorptionAmount();
        if (absorption > 0) {
            float used = Math.min(damage, absorption);
            this.setAbsorptionAmount(absorption - used);
            damage -= used;
        }

        float predictedHealth = this.getHealth() - damage;

        boolean hasTotem =
                FakePlayerModule.getInstance() != null
                        && FakePlayerModule.getInstance().autoTotem.isEnabled()
                        && this.getOffhandItem().is(Items.TOTEM_OF_UNDYING);

        System.out.println("PredictedHealth: " + predictedHealth);
        System.out.println("HasTotem: " + hasTotem);

        // =========================
        // TOTEM BLOCK
        // =========================
        if (hasTotem && predictedHealth <= 0.0F) {

            System.out.println(">>> TOTEM TRIGGERED <<<");

            this.setHealth(1.0F);
            this.setAbsorptionAmount(8.0F);

            ItemStack off = this.getOffhandItem();
            if (!off.isEmpty()) {
                ItemStack copy = off.copy();
                copy.shrink(1);
                this.setItemSlot(EquipmentSlot.OFFHAND, copy);
            }

            // --- VISUAL FIX (ВАЖНО) ---
            mc.execute(() -> {
                if (mc.player != null) {
                    mc.player.playSound(SoundEvents.TOTEM_USE, 1f, 1f);
                }
                Vec3 vel = this.getDeltaMovement();

                for (int i = 0; i < 60; i++) {

                    double rx = (mc.level.random.nextDouble() - 0.5) * 0.6;
                    double ry = mc.level.random.nextDouble() * 1.2;
                    double rz = (mc.level.random.nextDouble() - 0.5) * 0.6;

                    double vx = vel.x * 0.3 + rx * 0.2;
                    double vy = vel.y * 0.3 + ry * 0.15;
                    double vz = vel.z * 0.3 + rz * 0.2;

                    mc.level.addAlwaysVisibleParticle(
                            net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING,
                            this.getX() + rx,
                            this.getY() + 1.0 + ry,
                            this.getZ() + rz,
                            vx,
                            vy,
                            vz
                    );
                }
            });

            System.out.println("HP AFTER TOTEM: " + this.getHealth());
            System.out.println("=== FAKE PLAYER HIT END (TOTEM) ===\n");
            return;
        }

        // =========================
        // DAMAGE APPLY
        // =========================
        this.setHealth(Math.max(0.0F, this.getHealth() - damage));

        System.out.println("HP AFTER DAMAGE: " + this.getHealth());

        this.hurtTime = 10;
        this.hurtDuration = 10;
        this.invulnerableTime = 20;
        this.lastHurt = damage;

        mc.level.broadcastEntityEvent(this, (byte) 2);

        // =========================
        // SECONDARY SAFETY TOTEM
        // =========================
        if (FakePlayerModule.getInstance().autoTotem.isEnabled()
                && this.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                && this.getHealth() <= 1.0F) {

            System.out.println(">>> SECONDARY TOTEM <<<");

            this.setHealth(1.0F);
            this.setAbsorptionAmount(8.0F);


            ItemStack off2 = this.getOffhandItem();
            if (!off2.isEmpty()) {
                off2.shrink(1);
                this.setItemSlot(EquipmentSlot.OFFHAND, off2);
            }

            mc.execute(() -> {

                if (mc.player != null) {
                    mc.player.playSound(SoundEvents.TOTEM_USE, 1f, 1f);
                }

                for (int i = 0; i < 80; i++) {

                    double angle = mc.level.random.nextDouble() * Math.PI * 2;
                    double radius = 0.5 + mc.level.random.nextDouble() * 0.3;

                    double dx = Math.cos(angle) * radius;
                    double dz = Math.sin(angle) * radius;
                    double dy = mc.level.random.nextDouble() * 1.2;

                    mc.level.addParticle(
                            net.minecraft.core.particles.ParticleTypes.END_ROD,
                            this.getX() + dx,
                            this.getY() + 1.0 + dy,
                            this.getZ() + dz,
                            -dx * 0.1,
                            0.2,
                            -dz * 0.1
                    );
                }

                for (int i = 0; i < 20; i++) {
                    mc.level.addParticle(
                            net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING,
                            this.getX(),
                            this.getY() + 1.0,
                            this.getZ(),
                            (mc.level.random.nextDouble() - 0.5) * 0.2,
                            mc.level.random.nextDouble() * 0.2,
                            (mc.level.random.nextDouble() - 0.5) * 0.2
                    );
                }
            });
            System.out.println("=== FAKE PLAYER HIT END ===\n");
        }
    }

    private float calculateDamage() {
        if (mc.player == null) return 1f;
        ItemStack weapon = mc.player.getMainHandItem();
        if (weapon.isEmpty()) return 1f;

        float baseDamage = getDamageForItem(weapon.getItem());
        if (mc.player.hasEffect(MobEffects.STRENGTH)) {
            baseDamage += 3f * (Objects.requireNonNull(mc.player.getEffect(MobEffects.STRENGTH)).getAmplifier() + 1);
        }
        return Math.max(0f, baseDamage);
    }

    private float getDamageForItem(Item item) {
        // Упрощенный список для примера
        if (item == Items.NETHERITE_SWORD) return 8f;
        if (item == Items.DIAMOND_SWORD) return 7f;
        return 1f;
    }
}

//package dev.lookstar.client.module.impl.utilities;
//
//import com.mojang.authlib.GameProfile;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.multiplayer.ClientLevel;
//import net.minecraft.client.player.LocalPlayer;
//import net.minecraft.client.player.RemotePlayer;
//import net.minecraft.core.particles.ParticleTypes;
//import net.minecraft.sounds.SoundEvents;
//import net.minecraft.sounds.SoundSource;
//import net.minecraft.world.effect.MobEffects;
//import net.minecraft.world.entity.Entity;
//import net.minecraft.world.entity.EquipmentSlot;
//import net.minecraft.world.entity.player.PlayerModelPart;
//import net.minecraft.world.item.Item;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//import net.minecraft.world.phys.AABB;
//import net.minecraft.world.phys.Vec3;
//
//import static net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING;
//
//
//public class FakePlayerEntity extends RemotePlayer {
//
//    private boolean isSneaking = false;
//    private AABB defaultBoundingBox;
//    Minecraft mc = Minecraft.getInstance();
//
//    public FakePlayerEntity(ClientLevel clientLevel, GameProfile gameProfile) {
//        super(clientLevel, new GameProfile(gameProfile.id(), "[Fake]"));
//        copyDataFromLocalPlayer();
//    }
//
//    public void copyDataFromLocalPlayer() {
//        LocalPlayer localPlayer = mc.player;
//        if (localPlayer != null) {
//            updateDataFromClientPlayer(localPlayer);
//        }
//    }
//
//    public void updateDataFromClientPlayer(LocalPlayer localPlayer) {
//        this.copyPositionAndRotation(localPlayer);
//
//        this.setRemainingFireTicks(localPlayer.getRemainingFireTicks());
//        this.setHealth(localPlayer.getHealth());
//        this.setShiftKeyDown(localPlayer.isCrouching());
//        this.setSprinting(false);
//        this.noPhysics = false;
//
//        this.limbAnimator.updateLimbs(0.0f, 0.0f, 20.0f);
//        defaultBoundingBox = localPlayer.getBoundingBox();
//
//        this.bodyYaw = localPlayer.bodyYaw;
//        this.headYaw = localPlayer.headYaw;
//
//        this.capeX = localPlayer.capeX;
//        this.capeY = localPlayer.capeY;
//        this.capeZ = localPlayer.capeZ;
//        this.fallDistance = localPlayer.fallDistance;
//        isSneaking = localPlayer.isCrouching();
//        applyArmor();
//    }
//
//    public void applyArmor() {
//        FakePlayer fakePlayerModule = FakePlayer.getInstance();
//        if (fakePlayerModule == null) return;
//
//        if (fakePlayerModule.armor.is("Helmet")) {
//            this.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.NETHERITE_HELMET));
//        } else {
//            this.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
//        }
//
//        if (fakePlayerModule.armor.is("Chestplate")) {
//            this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
//        } else {
//            this.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
//        }
//
//        if (fakePlayerModule.armor.is("Leggings")) {
//            this.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
//        } else {
//            this.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
//        }
//
//        if (fakePlayerModule.armor.is("Boots")) {
//            this.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.NETHERITE_BOOTS));
//        } else {
//            this.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
//        }
//    }
//
//    @Override
//    public void tick() {
//        super.tick();
//
//        LocalPlayer localPlayer = mc.player;
//        if (localPlayer != null) {
//            if (isSneaking) {
//                Vec3 pos = this.getPos();
//                this.setBoundingBox(new AABB(
//                        pos.x - 0.3, pos.y, pos.z - 0.3,
//                        pos.x + 0.3, pos.y + 1.5, pos.z + 0.3
//                ));
//            } else {
//                if (defaultBoundingBox != null) {
//                    this.setBoundingBox(defaultBoundingBox);
//                }
//            }
//        }
//    }
//
//
//    @Override
//    public boolean isInSneakingPose() {
//        return isSneaking;
//    }
//
//    @Override
//    public boolean canBeHitByProjectile() {
//        return false;
//    }
//
//    @Override
//    public void pushAwayFrom(Entity entity) {
//    }
//
//    @Override
//    public boolean isPushable() {
//        return false;
//    }
//
//    protected void pushAway(Entity entity) {
//    }
//
//    @Override
//    public boolean isPartVisible(PlayerModelPart modelPart) {
//        LocalPlayer localPlayer = Minecraft.getInstance().player;
//        if (localPlayer != null) {
//            return localPlayer.isPartVisible(modelPart);
//        }
//        return super.isPartVisible(modelPart);
//    }
//
//    public void handleAttack() {
//        Minecraft mc = Minecraft.getInstance();
//        if (mc.level == null || mc.player == null) return;
//
//        mc.level.playSound(mc.player, this.getX(), this.getY(), this.getZ(),
//                SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1f, 1f);
//
//        this.onDamaged(mc.level.damageSources().generic());
//
//        float damage = calculateDamage();
//        boolean isCrit = mc.player.fallDistance > 0.0f &&
//                !mc.player.onGround() &&
//                !mc.player.onClimbable() &&
//                !mc.player.isInWater() &&
//                !mc.player.hasEffect(MobEffects.BLINDNESS) &&
//                mc.player.getDeltaMovement().y < 0.0 &&
//                !mc.player.isPassenger();
//
//        if (isCrit) {
//            damage *= 1.5f;
//            mc.level.playSound(mc.player, this.getX(), this.getY(), this.getZ(),
//                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1f, 1f);
//
//            for (int i = 0; i < 5; i++) {
//                double offsetX = this.getRandom().nextGaussian() * 0.02;
//                double offsetY = this.getRandom().nextGaussian() * 0.02;
//                double offsetZ = this.getRandom().nextGaussian() * 0.02;
//
//                mc.level.addParticle(ParticleTypes.CRIT,
//                        this.getX() + offsetX,
//                        this.getY() + this.getBbHeight() * 0.5 + offsetY,
//                        this.getZ() + offsetZ,
//                        offsetX,
//                        offsetY,
//                        offsetZ);
//            }
//        }
//
//        if (FakePlayer.getInstance().autoTotem.isValue() &&
//                this.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING &&
//                (this.getHealth() + this.getAbsorptionAmount()) <= damage) {
//
//            this.setHealth(1f);
//            this.setAbsorptionAmount(8f);
//            this.getOffHandStack().decrement(1);
//
//            mc.level.playSound(mc.player, this.getX(), this.getY(), this.getZ(),
//                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1f, 1f);
//
//            TotemParticles totemModule = TotemParticles.getInstance();
//            if (totemModule != null && totemModule.isEnabled()) {
//                totemModule.onTotemPop(this);
//            } else {
//                mc.particleEngine.add(this, TOTEM_OF_UNDYING, 30);
//            }
//        } else {
//            if (this.getAbsorptionAmount() > 0) {
//                float absorptionDamage = Math.min(damage, this.getAbsorptionAmount());
//                this.setAbsorptionAmount(this.getAbsorptionAmount() - absorptionDamage);
//                damage -= absorptionDamage;
//            }
//            this.setHealth(Math.max(0f, this.getHealth() - damage));
//        }
//    }
//
//    private float calculateDamage() {
//        Minecraft mc = Minecraft.getInstance();
//        ItemStack weapon = null;
//        if (mc.player != null) {
//            weapon = mc.player.getMainHandItem();
//        }
//        if (weapon.isEmpty()) return 1f;
//
//        float baseDamage = getDamageForItem(weapon.getItem());
//
//        if (mc.player.hasEffect(MobEffects.STRENGTH)) {
//            int strengthLevel = java.util.Objects.requireNonNull(mc.player.getEffect(MobEffects.STRENGTH)).getAmplifier() + 1;
//            baseDamage += 3f * strengthLevel;
//        }
//
//        if (mc.player.hasEffect(MobEffects.WEAKNESS)) {
//            int weaknessLevel = java.util.Objects.requireNonNull(mc.player.getEffect(MobEffects.WEAKNESS)).getAmplifier() + 1;
//            baseDamage -= 4f * weaknessLevel;
//        }
//
//        return Math.max(0f, baseDamage);
//    }
//
//    private float getDamageForItem(Item item) {
//        if (item == Items.NETHERITE_SWORD) return 8f;
//        if (item == Items.DIAMOND_SWORD) return 7f;
//        if (item == Items.IRON_SWORD) return 6f;
//        if (item == Items.STONE_SWORD) return 5f;
//        if (item == Items.WOODEN_SWORD || item == Items.GOLDEN_SWORD) return 4f;
//
//        if (item == Items.NETHERITE_AXE) return 10f;
//        if (item == Items.DIAMOND_AXE) return 9f;
//        if (item == Items.IRON_AXE) return 9f;
//        if (item == Items.STONE_AXE) return 9f;
//        if (item == Items.WOODEN_AXE || item == Items.GOLDEN_AXE) return 7f;
//
//        if (item == Items.TRIDENT) return 9f;
//
//        if (item == Items.NETHERITE_PICKAXE || item == Items.DIAMOND_PICKAXE) return 6f;
//        if (item == Items.IRON_PICKAXE) return 5f;
//        if (item == Items.STONE_PICKAXE) return 4f;
//        if (item == Items.WOODEN_PICKAXE || item == Items.GOLDEN_PICKAXE) return 3f;
//
//        if (item == Items.NETHERITE_SHOVEL || item == Items.DIAMOND_SHOVEL) return 5.5f;
//        if (item == Items.IRON_SHOVEL) return 4.5f;
//        if (item == Items.STONE_SHOVEL) return 3.5f;
//        if (item == Items.WOODEN_SHOVEL || item == Items.GOLDEN_SHOVEL) return 2.5f;
//
//        return 1f;
//    }
//}
//
////package dev.lookstar.client.module.impl.utilities;
////
////import com.mojang.authlib.GameProfile;
////import net.minecraft.client.Minecraft;
////import net.minecraft.client.multiplayer.ClientLevel;
////import net.minecraft.client.player.RemotePlayer;
////import net.minecraft.world.entity.EquipmentSlot;
////import net.minecraft.world.item.ItemStack;
////import net.minecraft.world.item.Items;
////
////public class FakePlayerEntity extends RemotePlayer {
////
////    private static final Minecraft mc = Minecraft.getInstance();
////
////    public FakePlayerEntity(ClientLevel level, GameProfile profile) {
////        super(level, profile);
////    }
////
////    // --- ОТКЛЮЧЕНИЕ КОЛЛИЗИИ ---
////    @Override
////    public boolean isPushable() { return false; }
////
////    @Override
////    public boolean isPickable() { return false; }
////
////
////
////
////
////    @Override
////    public void push(double x, double y, double z) { }
////    // ---------------------------
////
////    public void handleAttack(float damage) {
////        if (mc.player == null) return;
////
////        // Прямое изменение здоровья, так как hurt() на клиенте может блокироваться
////        float newHealth = this.getHealth() - damage;
////        this.setHealth(newHealth);
////
////        // Визуальный эффект получения урона (тряска)
////        this.level().broadcastEntityEvent(this, (byte) 2);
////
////        if (this.getHealth() <= 0.0f) {
////            ItemStack off = this.getItemBySlot(EquipmentSlot.OFFHAND);
////
////            if (off.is(Items.TOTEM_OF_UNDYING)) {
////                this.setHealth(1.0f);
////                this.setAbsorptionAmount(8.0f);
////                off.shrink(1);
////                // Эффект тотема
////                if (mc.level != null) {
////                    mc.level.broadcastEntityEvent(this, (byte) 35);
////                }
////            } else {
////                this.discard();
////            }
////        }
////    }
////}