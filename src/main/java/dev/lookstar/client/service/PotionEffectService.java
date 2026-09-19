package dev.lookstar.client.service;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PotionEffectService {

    private static final Minecraft MC = Minecraft.getInstance();
    private static final long ROTATION_INTERVAL = 1000L;

    private final List<PotionGroup> groups;
    private final Set<String> activeGroups = new HashSet<>();
    private List<PotionEffectInfo> infos = new ArrayList<>();
    private PotionEffectInfo displayed = null;
    private long lastRotation = 0L;
    private int index = 0;
    private boolean activated = false;
    private boolean deactivated = false;
    private boolean active = false;

    public PotionEffectService() {
        this.groups = Arrays.asList(
                new PotionGroup("Зелье Радиации", Arrays.asList(new EffectRequirement(MobEffects.POISON, 1), new EffectRequirement(MobEffects.SLOWNESS, 2)), MobEffects.POISON, true),
                new PotionGroup("Снотворное", Arrays.asList(new EffectRequirement(MobEffects.WEAKNESS, 1), new EffectRequirement(MobEffects.WITHER, 2)), MobEffects.WITHER, true),
                new PotionGroup("Хлопушка", List.of(new EffectRequirement(MobEffects.SPEED, 4)), MobEffects.SPEED, false),
                new PotionGroup("Святая вода", Arrays.asList(new EffectRequirement(MobEffects.REGENERATION, 2, 400), new EffectRequirement(MobEffects.INVISIBILITY, 2)), MobEffects.REGENERATION, false),
                new PotionGroup("Зелье гнева", Arrays.asList(new EffectRequirement(MobEffects.STRENGTH, 5), new EffectRequirement(MobEffects.SLOWNESS, 4)), MobEffects.STRENGTH, false),
                new PotionGroup("Зелье Палладина", List.of(new EffectRequirement(MobEffects.HEALTH_BOOST, 2)), MobEffects.HEALTH_BOOST, false),
                new PotionGroup("Зелье Ассасина", Arrays.asList(new EffectRequirement(MobEffects.STRENGTH, 4), new EffectRequirement(MobEffects.SPEED, 3)), MobEffects.STRENGTH, false)
        );
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent event) {
        if (MC.player == null || MC.level == null) {
            if (this.active) {
                this.deactivated = true;
                this.active = false;
            }
            this.infos.clear();
            this.displayed = null;
            return;
        }

        List<PotionEffectInfo> collected = this.collectActiveInfos();
        boolean anyActive = !collected.isEmpty();

        if (anyActive && !this.active) {
            this.activated = true;
        } else if (!anyActive && this.active) {
            this.deactivated = true;
        }

        this.active = anyActive;
        this.infos = collected;

        if (this.infos.isEmpty()) {
            this.displayed = null;
            return;
        }

        if (this.infos.size() == 1) {
            this.index = 0;
            this.displayed = this.infos.getFirst();
            return;
        }

        if (this.index >= this.infos.size()) {
            this.index = 0;
        }

        long now = System.currentTimeMillis();
        if (now - this.lastRotation >= ROTATION_INTERVAL) {
            this.index = (this.index + 1) % this.infos.size();
            this.lastRotation = now;
        }

        this.displayed = this.infos.get(this.index);
    }

    public boolean consumeActivated() {
        if (!this.activated) {
            return false;
        }
        this.activated = false;
        return true;
    }

    public boolean consumeDeactivated() {
        if (!this.deactivated) {
            return false;
        }
        this.deactivated = false;
        return true;
    }

    public boolean isAnyActive() {
        return !this.infos.isEmpty();
    }

    public List<PotionEffectInfo> getInfos() {
        return this.infos;
    }

    public PotionEffectInfo getDisplayed() {
        return this.displayed;
    }

    public Set<Holder<MobEffect>> getActiveDonatEffects() {
        Set<Holder<MobEffect>> result = new HashSet<>();
        LocalPlayer player = MC.player;
        if (player == null) {
            return result;
        }
        for (PotionGroup group : this.groups) {
            if (!this.isGroupActive(group, player)) {
                continue;
            }
            for (EffectRequirement requirement : group.requirements) {
                MobEffectInstance instance = player.getEffect(requirement.effect);
                if (instance != null && instance.getAmplifier() + 1 >= requirement.level) {
                    result.add(requirement.effect);
                }
            }
        }
        return result;
    }

    private List<PotionEffectInfo> collectActiveInfos() {
        List<PotionEffectInfo> result = new ArrayList<>();
        Set<String> nextActive = new HashSet<>();
        LocalPlayer player = MC.player;
        if (player != null) {
            for (PotionGroup group : this.groups) {
                if (this.isGroupActive(group, player)) {
                    nextActive.add(group.name);
                    MobEffectInstance instance = player.getEffect(group.mainEffect);
                    int remainingTicks = instance != null ? instance.getDuration() : 0;
                    result.add(new PotionEffectInfo(group.name, group.mainEffect, remainingTicks, group.isBad));
                }
            }
        }
        this.activeGroups.clear();
        this.activeGroups.addAll(nextActive);
        return result;
    }

    private boolean isGroupActive(PotionGroup group, LocalPlayer player) {
        boolean fresh = true;
        boolean anyMinRemaining = false;
        for (EffectRequirement requirement : group.requirements) {
            MobEffectInstance instance = player.getEffect(requirement.effect);
            if (instance == null || instance.getAmplifier() + 1 < requirement.level) {
                return false;
            }
            if (requirement.minRemaining > 0) {
                anyMinRemaining = true;
                if (instance.getDuration() <= requirement.minRemaining) {
                    fresh = false;
                }
            }
        }
        if (this.activeGroups.contains(group.name)) {
            return true;
        }
        return !anyMinRemaining || fresh;
    }

    private record PotionGroup(String name, List<EffectRequirement> requirements, Holder<MobEffect> mainEffect,
                               boolean isBad) {
    }

    private record EffectRequirement(Holder<MobEffect> effect, int level, int minRemaining) {

        private EffectRequirement(Holder<MobEffect> effect, int level) {
            this(effect, level, 0);
        }
    }

    public static final class PotionEffectInfo {
        private final String name;
        private final Item item;
        private final Holder<MobEffect> effect;
        private final boolean usesEffect;
        private final int remainingTicks;
        private final String formattedTime;
        private final String description;
        private final boolean isBad;

        public PotionEffectInfo(String name, Item item, int remainingTicks, boolean isBad) {
            this.name = name;
            this.item = item;
            this.effect = null;
            this.usesEffect = false;
            this.remainingTicks = remainingTicks;
            this.isBad = isBad;
            this.formattedTime = formatSeconds(remainingTicks / 20);
            this.description = name + " закончится через: " + this.formattedTime;
        }

        public PotionEffectInfo(String name, Holder<MobEffect> effect, int remainingTicks, boolean isBad) {
            this.name = name;
            this.item = null;
            this.effect = effect;
            this.usesEffect = true;
            this.remainingTicks = remainingTicks;
            this.isBad = isBad;
            this.formattedTime = formatSeconds(remainingTicks / 20);
            this.description = name + " закончится через: " + this.formattedTime;
        }

        private static String formatSeconds(int seconds) {
            return String.format("%d:%02d", seconds / 60, seconds % 60);
        }

        public String getName() {
            return this.name;
        }

        public Item getItem() {
            return this.item;
        }

        public Holder<MobEffect> getEffect() {
            return this.effect;
        }

        public boolean usesEffect() {
            return this.usesEffect;
        }

        public int getRemainingTicks() {
            return this.remainingTicks;
        }

        public String getFormattedTime() {
            return this.formattedTime;
        }

        public String getDescription() {
            return this.description;
        }

        public boolean isBad() {
            return this.isBad;
        }
    }
}

//package dev.lookstar.client.service;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.player.LocalPlayer;
//import net.minecraft.core.Holder;
//import net.minecraft.world.effect.MobEffect;
//import net.minecraft.world.effect.MobEffectInstance;
//import net.minecraft.world.effect.MobEffects;
//import net.minecraft.world.item.Item;
//
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.HashSet;
//import java.util.List;
//import java.util.Set;
//
//public class PotionEffectService {
//
//    private static final Minecraft MC = Minecraft.getInstance();
//    private static final long ROTATION_INTERVAL = 1000L;
//
//    private final List<PotionGroup> groups;
//    private final Set<String> activeGroups = new HashSet<>();
//    private List<PotionEffectInfo> infos = new ArrayList<>();
//    private PotionEffectInfo displayed = null;
//    private long lastRotation = 0L;
//    private int index = 0;
//    private boolean activated = false;
//    private boolean deactivated = false;
//    private boolean active = false;
//    private int debugTicks = 0;
//
//    public PotionEffectService() {
//        this.groups = Arrays.asList(
//                new PotionGroup("Зелье Радиации", Arrays.asList(new EffectRequirement(MobEffects.POISON, 1), new EffectRequirement(MobEffects.SLOWNESS, 2)), MobEffects.POISON, true),
//                new PotionGroup("Снотворное", Arrays.asList(new EffectRequirement(MobEffects.WEAKNESS, 1), new EffectRequirement(MobEffects.WITHER, 2)), MobEffects.WITHER, true),
//                new PotionGroup("Хлопушка", List.of(new EffectRequirement(MobEffects.SPEED, 4)), MobEffects.SPEED, false),
//                new PotionGroup("Святая вода", Arrays.asList(new EffectRequirement(MobEffects.REGENERATION, 2, 400), new EffectRequirement(MobEffects.INVISIBILITY, 2)), MobEffects.REGENERATION, false),
//                new PotionGroup("Зелье гнева", Arrays.asList(new EffectRequirement(MobEffects.STRENGTH, 5), new EffectRequirement(MobEffects.SLOWNESS, 4)), MobEffects.STRENGTH, false),
//                new PotionGroup("Зелье Палладина", List.of(new EffectRequirement(MobEffects.HEALTH_BOOST, 2)), MobEffects.HEALTH_BOOST, false),
//                new PotionGroup("Зелье Ассасина", Arrays.asList(new EffectRequirement(MobEffects.STRENGTH, 4), new EffectRequirement(MobEffects.SPEED, 3)), MobEffects.STRENGTH, false)
//        );
//    }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent event) {
//        if (MC.player == null || MC.level == null) {
//            if (this.active) {
//                this.deactivated = true;
//                this.active = false;
//            }
//            this.infos.clear();
//            this.displayed = null;
//            return;
//        }
//
//        if (++this.debugTicks % 20 == 0) {
//            StringBuilder sb = new StringBuilder("[PotionDebug] Effects: ");
//            for (MobEffectInstance effect : MC.player.getActiveEffects()) {
//                sb.append(effect.getEffect().unwrapKey().map(k -> k.identifier().toString()).orElse("?"));
//                sb.append(" Lv").append(effect.getAmplifier() + 1);
//                sb.append(" ").append(effect.getDuration() / 20).append("s, ");
//            }
//            LookStarClient.LOGGER.info(sb.toString());
//        }
//
//        List<PotionEffectInfo> collected = this.collectActiveInfos();
//        boolean anyActive = !collected.isEmpty();
//
//        if (anyActive && !this.active) {
//            this.activated = true;
//        } else if (!anyActive && this.active) {
//            this.deactivated = true;
//        }
//
//        this.active = anyActive;
//        this.infos = collected;
//
//        if (this.infos.isEmpty()) {
//            this.displayed = null;
//            return;
//        }
//
//        if (this.infos.size() == 1) {
//            this.index = 0;
//            this.displayed = this.infos.getFirst();
//            return;
//        }
//
//        if (this.index >= this.infos.size()) {
//            this.index = 0;
//        }
//
//        long now = System.currentTimeMillis();
//        if (now - this.lastRotation >= ROTATION_INTERVAL) {
//            this.index = (this.index + 1) % this.infos.size();
//            this.lastRotation = now;
//        }
//
//        this.displayed = this.infos.get(this.index);
//    }
//
//    public boolean consumeActivated() {
//        if (!this.activated) {
//            return false;
//        }
//        this.activated = false;
//        return true;
//    }
//
//    public boolean consumeDeactivated() {
//        if (!this.deactivated) {
//            return false;
//        }
//        this.deactivated = false;
//        return true;
//    }
//
//    public boolean isAnyActive() {
//        return !this.infos.isEmpty();
//    }
//
//    public List<PotionEffectInfo> getInfos() {
//        return this.infos;
//    }
//
//    public PotionEffectInfo getDisplayed() {
//        return this.displayed;
//    }
//
//    public Set<Holder<MobEffect>> getActiveDonatEffects() {
//        Set<Holder<MobEffect>> result = new HashSet<>();
//        LocalPlayer player = MC.player;
//        if (player == null) {
//            return result;
//        }
//        for (PotionGroup group : this.groups) {
//            if (!this.isGroupActive(group, player)) {
//                continue;
//            }
//            for (EffectRequirement requirement : group.requirements) {
//                MobEffectInstance instance = player.getEffect(requirement.effect);
//                if (instance != null && instance.getAmplifier() + 1 >= requirement.level) {
//                    result.add(requirement.effect);
//                }
//            }
//        }
//        return result;
//    }
//
//    private List<PotionEffectInfo> collectActiveInfos() {
//        List<PotionEffectInfo> result = new ArrayList<>();
//        Set<String> nextActive = new HashSet<>();
//        LocalPlayer player = MC.player;
//        if (player != null) {
//            for (PotionGroup group : this.groups) {
//                if (this.isGroupActive(group, player)) {
//                    nextActive.add(group.name);
//                    MobEffectInstance instance = player.getEffect(group.mainEffect);
//                    int remainingTicks = instance != null ? instance.getDuration() : 0;
//                    result.add(new PotionEffectInfo(group.name, group.mainEffect, remainingTicks, group.isBad));
//                }
//            }
//        }
//        this.activeGroups.clear();
//        this.activeGroups.addAll(nextActive);
//        return result;
//    }
//
//    private boolean isGroupActive(PotionGroup group, LocalPlayer player) {
//        boolean fresh = true;
//        boolean anyMinRemaining = false;
//        for (EffectRequirement requirement : group.requirements) {
//            MobEffectInstance instance = player.getEffect(requirement.effect);
//            if (instance == null || instance.getAmplifier() + 1 < requirement.level) {
//                return false;
//            }
//            if (requirement.minRemaining > 0) {
//                anyMinRemaining = true;
//                if (instance.getDuration() <= requirement.minRemaining) {
//                    fresh = false;
//                }
//            }
//        }
//        if (this.activeGroups.contains(group.name)) {
//            return true;
//        }
//        return !anyMinRemaining || fresh;
//    }
//
//    private record PotionGroup(String name, List<EffectRequirement> requirements, Holder<MobEffect> mainEffect,
//                               boolean isBad) {
//    }
//
//    private record EffectRequirement(Holder<MobEffect> effect, int level, int minRemaining) {
//
//        private EffectRequirement(Holder<MobEffect> effect, int level) {
//            this(effect, level, 0);
//        }
//    }
//
//    public static final class PotionEffectInfo {
//        private final String name;
//        private final Item item;
//        private final Holder<MobEffect> effect;
//        private final boolean usesEffect;
//        private final int remainingTicks;
//        private final String formattedTime;
//        private final String description;
//        private final boolean isBad;
//
//        public PotionEffectInfo(String name, Item item, int remainingTicks, boolean isBad) {
//            this.name = name;
//            this.item = item;
//            this.effect = null;
//            this.usesEffect = false;
//            this.remainingTicks = remainingTicks;
//            this.isBad = isBad;
//            this.formattedTime = formatSeconds(remainingTicks / 20);
//            this.description = name + " закончится через: " + this.formattedTime;
//        }
//
//        public PotionEffectInfo(String name, Holder<MobEffect> effect, int remainingTicks, boolean isBad) {
//            this.name = name;
//            this.item = null;
//            this.effect = effect;
//            this.usesEffect = true;
//            this.remainingTicks = remainingTicks;
//            this.isBad = isBad;
//            this.formattedTime = formatSeconds(remainingTicks / 20);
//            this.description = name + " закончится через: " + this.formattedTime;
//        }
//
//        private static String formatSeconds(int seconds) {
//            return String.format("%d:%02d", seconds / 60, seconds % 60);
//        }
//
//        public String getName() {
//            return this.name;
//        }
//
//        public Item getItem() {
//            return this.item;
//        }
//
//        public Holder<MobEffect> getEffect() {
//            return this.effect;
//        }
//
//        public boolean usesEffect() {
//            return this.usesEffect;
//        }
//
//        public int getRemainingTicks() {
//            return this.remainingTicks;
//        }
//
//        public String getFormattedTime() {
//            return this.formattedTime;
//        }
//
//        public String getDescription() {
//            return this.description;
//        }
//
//        public boolean isBad() {
//            return this.isBad;
//        }
//    }
//}
