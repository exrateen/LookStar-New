package dev.lookstar.client.module.impl.utilities;

import com.mojang.authlib.GameProfile;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ConnectionPacketEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;

import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.impl.utilities.fakeplayer.FakePlayerEntity;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.MultiBooleanSetting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;
import java.util.UUID;

@ModuleMetadata(name = "FakePlayer", description = "Фейковый игрок которого вы можите бить и проверять функции", category = ModuleCategory.UTILITIES)
public class FakePlayerModule extends ClientModule {
    private static final float INITIAL_HEALTH = 20.0f;
    private static final float MAX_HEALTH = 20.0f;
    private static final int REGEN_INTERVAL = 20;
    private static final int ATTACK_COOLDOWN = 10;
    private static final float CRIT_DAMAGE_MULTIPLIER = 1.5f;
    private static final float STRENGTH_DAMAGE_BONUS = 3.0f;
    private static final float WEAKNESS_DAMAGE_PENALTY = 4.0f;
    private static final float MIN_ATTACK_DAMAGE = 0.5f;

    private final BooleanSetting autoTotem = new BooleanSetting("Auto Totem", true);
    public final BooleanSetting regen = new BooleanSetting("Regen", true);
    public final BooleanSetting invisibility = new BooleanSetting("Invisibility", false);
    public final MultiBooleanSetting armor = new MultiBooleanSetting("Armor", "Helmet", "Chestplate", "Leggings", "Boots");

    private FakePlayerEntity fakePlayer;
    private float currentHealth = INITIAL_HEALTH;
    private int attackCooldownTicks = 0;
    private int healTickCounter = 0;

    public FakePlayerModule() {
        addSettings(autoTotem, regen, invisibility, armor);
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (mc.level == null || mc.player == null) return;
        currentHealth = INITIAL_HEALTH;
        attackCooldownTicks = 0;
        healTickCounter = 0;
        spawnFakePlayer();
    }

    @Override
    public void onDisable() {
        super.onDisable();
        destroyFakePlayer();
    }

    @SubscribeEvent
    public void onPacket(ConnectionPacketEvent event) {
        if (event.getType() != ConnectionPacketEvent.Type.SEND || fakePlayer == null || !fakePlayer.isAlive()) return;

        Packet<?> packet = event.getPacket();
        if (packet instanceof ServerboundInteractPacket) {
            int targetEntityId = ((ServerboundInteractPacket) packet).entityId;
            if (targetEntityId == fakePlayer.getId()) {
                event.cancel();
            }
        }
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (mc.level == null || mc.player == null) return;

        if (fakePlayer == null || !fakePlayer.isAlive()) {
            if (isState() && mc.player != null) {
                spawnFakePlayer();
            }
            return;
        }

        tickCooldown();
        tickRegen();
        tickAutoTotem();
        tickHealthSync();

        fakePlayer.setInvisible(invisibility.isEnabled());
        applyArmorToEntity();

        if (currentHealth <= 0.0f) {
            onFakePlayerDeath();
        }
    }

    private void tickCooldown() {
        if (attackCooldownTicks > 0) {
            --attackCooldownTicks;
        }
    }

    private void tickRegen() {
        if (!regen.isEnabled()) return;
        ++healTickCounter;
        if (healTickCounter >= REGEN_INTERVAL && currentHealth < MAX_HEALTH && currentHealth > 0.0f) {
            healTickCounter = 0;
            currentHealth = Math.min(currentHealth + 1.0f, MAX_HEALTH);
        }
    }

    private void tickAutoTotem() {
        if (autoTotem.isEnabled() && fakePlayer.getItemBySlot(EquipmentSlot.OFFHAND).getItem() != Items.TOTEM_OF_UNDYING) {
            fakePlayer.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        } else if (!autoTotem.isEnabled() && fakePlayer.getItemBySlot(EquipmentSlot.OFFHAND).getItem() == Items.TOTEM_OF_UNDYING) {
            fakePlayer.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
    }

    private void tickHealthSync() {
        if (fakePlayer.getHealth() != currentHealth) {
            fakePlayer.setHealth(currentHealth);
        }
    }

    @SubscribeEvent
    public void onAttack(dev.lookstar.client.event.payload.render.AttackEvent event) {
        if (!event.isPre()) return;
        if (fakePlayer == null || !fakePlayer.isAlive()) return;
        if (event.getTarget() != fakePlayer) return;
        if (attackCooldownTicks > 0 || currentHealth <= 0.0f || !isState()) return;

        event.cancel();

        if (mc.player == null || mc.level == null) return;

        float damage = calculateAttackDamage();
        boolean isCrit = isFallingForCrit();

        if (isCrit) {
            damage *= CRIT_DAMAGE_MULTIPLIER;
            spawnCritParticles();
            mc.level.playSound(mc.player, fakePlayer.getX(), fakePlayer.getY(), fakePlayer.getZ(),
                    SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.2f);
        } else {
            mc.level.playSound(mc.player, fakePlayer.getX(), fakePlayer.getY(), fakePlayer.getZ(),
                    SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0f, 1.0f);
        }

        applyDamage(damage);
        attackCooldownTicks = ATTACK_COOLDOWN;
        fakePlayer.hurtTime = 10;
        fakePlayer.invulnerableTime = 10;
    }

    private void spawnCritParticles() {
        if (mc.level == null) return;
        for (int i = 0; i < 15; ++i) {
            double d = (mc.level.random.nextDouble() - 0.5) * 0.8;
            double d2 = mc.level.random.nextDouble() * 0.8;
            double d3 = (mc.level.random.nextDouble() - 0.5) * 0.8;
            mc.level.addParticle(ParticleTypes.CRIT,
                    fakePlayer.getX() + d,
                    fakePlayer.getY() + fakePlayer.getBbHeight() * 0.5 + d2,
                    fakePlayer.getZ() + d3,
                    d * 0.5, d2 * 0.5 + 0.1, d3 * 0.5);
        }
    }

    private boolean isFallingForCrit() {
        if (mc.player == null) return false;
        return mc.player.fallDistance > 0.0f
                && !mc.player.onGround()
                && !mc.player.onClimbable()
                && !mc.player.isInWater()
                && !mc.player.hasEffect(MobEffects.BLINDNESS)
                && mc.player.getDeltaMovement().y < 0.0
                && !mc.player.isPassenger();
    }

    private float getItemAttackDamage(net.minecraft.world.item.Item item) {
        ItemAttributeModifiers modifiers = item.components().get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
                if (entry.attribute().value() == Attributes.ATTACK_DAMAGE.value()) {
                    return (float) entry.modifier().amount();
                }
            }
        }
        return getItemBaseDamage(item);
    }

    private float getItemBaseDamage(net.minecraft.world.item.Item item) {
        if (item == Items.NETHERITE_SWORD) return 8.0f;
        if (item == Items.DIAMOND_SWORD) return 7.0f;
        if (item == Items.IRON_SWORD) return 6.0f;
        if (item == Items.STONE_SWORD) return 5.0f;
        if (item == Items.WOODEN_SWORD || item == Items.GOLDEN_SWORD) return 4.0f;
        if (item == Items.NETHERITE_AXE) return 10.0f;
        if (item == Items.DIAMOND_AXE) return 9.0f;
        if (item == Items.IRON_AXE) return 8.0f;
        if (item == Items.STONE_AXE) return 7.0f;
        if (item == Items.WOODEN_AXE || item == Items.GOLDEN_AXE) return 6.0f;
        if (item == Items.TRIDENT) return 9.0f;
        if (item == Items.NETHERITE_PICKAXE) return 6.0f;
        if (item == Items.DIAMOND_PICKAXE) return 5.0f;
        if (item == Items.IRON_PICKAXE) return 4.0f;
        if (item == Items.STONE_PICKAXE) return 3.0f;
        if (item == Items.WOODEN_PICKAXE || item == Items.GOLDEN_PICKAXE) return 2.0f;
        return 1.0f;
    }

    private float calculateAttackDamage() {
        if (mc.player == null) return 1.0f;
        ItemStack itemStack = mc.player.getMainHandItem();
        float damage = getItemAttackDamage(itemStack.getItem());

        if (mc.player.hasEffect(MobEffects.STRENGTH)) {
            int amp = Objects.requireNonNull(mc.player.getEffect(MobEffects.STRENGTH)).getAmplifier() + 1;
            damage += STRENGTH_DAMAGE_BONUS * amp;
        }
        if (mc.player.hasEffect(MobEffects.WEAKNESS)) {
            int amp = Objects.requireNonNull(mc.player.getEffect(MobEffects.WEAKNESS)).getAmplifier() + 1;
            damage -= WEAKNESS_DAMAGE_PENALTY * amp;
        }
        return Math.max(MIN_ATTACK_DAMAGE, damage);
    }

    private void applyDamage(float damage) {
        if (fakePlayer == null || mc.level == null) return;

        ItemStack offHand = fakePlayer.getItemBySlot(EquipmentSlot.OFFHAND);
        if (offHand.getItem() == Items.TOTEM_OF_UNDYING && currentHealth - damage <= 0.0f) {
            triggerTotemPop();
            return;
        }

        mc.level.playSound(mc.player, fakePlayer.getX(), fakePlayer.getY(), fakePlayer.getZ(),
                SoundEvents.PLAYER_HURT, SoundSource.PLAYERS, 1.0f, 1.0f);
        currentHealth = Math.max(0.0f, currentHealth - damage);
        fakePlayer.setHealth(currentHealth);
    }

    private void triggerTotemPop() {
        if (fakePlayer == null || mc.level == null) return;

        ItemStack offHand = fakePlayer.getItemBySlot(EquipmentSlot.OFFHAND);
        if (offHand.getItem() == Items.TOTEM_OF_UNDYING) {
            offHand.shrink(1);
        }

        currentHealth = 1.0f;
        fakePlayer.setHealth(1.0f);
        fakePlayer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        fakePlayer.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        fakePlayer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        resetFakePlayerState();

        mc.level.playSound(mc.player, fakePlayer.getX(), fakePlayer.getY(), fakePlayer.getZ(),
                SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);

        var random = mc.level.random;
        for (int i = 0; i < 50; ++i) {
            double angleH = random.nextDouble() * Math.PI * 2.0;
            double angleV = random.nextDouble() * Math.PI * 2.0;
            double speed = 0.3 + random.nextDouble() * 0.5;
            double vx = Math.sin(angleH) * Math.cos(angleV) * speed;
            double vy = Math.sin(angleV) * speed + 0.2;
            double vz = Math.cos(angleH) * Math.cos(angleV) * speed;
            mc.level.addParticle(ParticleTypes.TOTEM_OF_UNDYING,
                    fakePlayer.getX() + (random.nextDouble() - 0.5) * 0.8,
                    fakePlayer.getY() + fakePlayer.getBbHeight() * 0.5 + (random.nextDouble() - 0.5) * 0.5,
                    fakePlayer.getZ() + (random.nextDouble() - 0.5) * 0.8,
                    vx, vy, vz);
        }
    }

    private void onFakePlayerDeath() {
        if (fakePlayer == null || mc.level == null) return;

        mc.level.playSound(mc.player, fakePlayer.getX(), fakePlayer.getY(), fakePlayer.getZ(),
                SoundEvents.PLAYER_DEATH, SoundSource.PLAYERS, 1.0f, 1.0f);

        var random = mc.level.random;
        for (int i = 0; i < 30; ++i) {
            mc.level.addParticle(ParticleTypes.POOF,
                    fakePlayer.getX() + (random.nextDouble() - 0.5) * 0.8,
                    fakePlayer.getY() + random.nextDouble() * 1.8,
                    fakePlayer.getZ() + (random.nextDouble() - 0.5) * 0.8,
                    (random.nextDouble() - 0.5) * 0.3, random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.3);
        }

        destroyFakePlayer();
    }

    private void resetFakePlayerState() {
        if (fakePlayer == null) return;

        fakePlayer.deathTime = 0;
        fakePlayer.hurtTime = 0;
        fakePlayer.invulnerableTime = 0;
        fakePlayer.fallDistance = 0.0f;
        fakePlayer.setPose(Pose.STANDING);
        fakePlayer.setInvisible(false);
        fakePlayer.setDeltaMovement(Vec3.ZERO);
    }

    private void spawnFakePlayer() {
        if (mc.level == null || mc.player == null) return;

        destroyFakePlayer();

        fakePlayer = new FakePlayerEntity(mc.level, new GameProfile(UUID.randomUUID(), "FakePlayer"));
        fakePlayer.initBoundingBox();
        fakePlayer.copyPosition(mc.player);
        fakePlayer.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
        fakePlayer.setYRot(mc.player.getYRot());
        fakePlayer.setXRot(mc.player.getXRot());
        fakePlayer.yBodyRot = mc.player.yBodyRot;
        fakePlayer.yHeadRot = mc.player.yHeadRot;
        fakePlayer.setHealth(20.0f);
        fakePlayer.setInvulnerable(false);
        fakePlayer.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        applyArmorToEntity();
        resetFakePlayerState();
        currentHealth = 20.0f;

        mc.level.addEntity(fakePlayer);
    }

    private void applyArmorToEntity() {
        if (fakePlayer == null) return;
        fakePlayer.setItemSlot(EquipmentSlot.HEAD, armor.isEnabled("Helmet") ? new ItemStack(Items.NETHERITE_HELMET) : ItemStack.EMPTY);
        fakePlayer.setItemSlot(EquipmentSlot.CHEST, armor.isEnabled("Chestplate") ? new ItemStack(Items.NETHERITE_CHESTPLATE) : ItemStack.EMPTY);
        fakePlayer.setItemSlot(EquipmentSlot.LEGS, armor.isEnabled("Leggings") ? new ItemStack(Items.NETHERITE_LEGGINGS) : ItemStack.EMPTY);
        fakePlayer.setItemSlot(EquipmentSlot.FEET, armor.isEnabled("Boots") ? new ItemStack(Items.NETHERITE_BOOTS) : ItemStack.EMPTY);
    }

    private void destroyFakePlayer() {
        if (fakePlayer != null) {
            fakePlayer.discard();
            fakePlayer = null;
        }
        currentHealth = INITIAL_HEALTH;
        attackCooldownTicks = 0;
    }
}
