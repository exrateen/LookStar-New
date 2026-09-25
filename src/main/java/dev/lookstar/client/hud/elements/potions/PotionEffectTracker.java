package dev.lookstar.client.hud.elements.potions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Holder;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.service.PotionEffectService;
import dev.lookstar.client.service.PotionEffectService.PotionEffectInfo;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class PotionEffectTracker {

    private final Map<String, Animation> effectAnimations = new LinkedHashMap<>();
    private final Map<String, MobEffectInstance> cachedEffects = new LinkedHashMap<>();
    private final Map<String, AnimatedEffectItem> animatedItems = new HashMap<>();
    private final Set<String> activeEffectIds = new HashSet<>();
    private final Map<String, AnimatedEffectItem> donatItems = new HashMap<>();
    private final Map<String, PotionEffectInfo> donatInfos = new HashMap<>();
    private final Set<String> donatIds = new HashSet<>();

    private long lastChange = 0;
    private String currentFakeIcon = "speed";

    private final Minecraft mc = Minecraft.getInstance();

    public void update() {
        activeEffectIds.clear();
        donatIds.clear();
        if (mc.player == null) return;
        boolean isChat = mc.screen instanceof ChatScreen;

        if (isChat && mc.player.getActiveEffects().isEmpty()) {
            activeEffectIds.add("fake");
            if (System.currentTimeMillis() - lastChange > 1000) {
                List<String> icons = List.of("speed", "strength", "regeneration", "fire_resistance");
                currentFakeIcon = icons.get(new Random().nextInt(icons.size()));
                lastChange = System.currentTimeMillis();
            }
            initItem("fake", "00:05");
        } else {
            for (MobEffectInstance effect : mc.player.getActiveEffects()) {
                String id = getEffectId(effect) + "_" + effect.getAmplifier();
                activeEffectIds.add(id);
                cachedEffects.put(id, effect);
                initItem(id, formatDuration(effect.getDuration()));
                animatedItems.get(id).update(formatDuration(effect.getDuration()));
            }
        }

        PotionEffectService service = LookStarClient.getInstance().getPotionEffectService();
        for (PotionEffectInfo info : service.getInfos()) {
            String id = "donat_" + info.getName();
            donatIds.add(id);
            donatInfos.put(info.getName(), info);
            initItem(id, info.getFormattedTime());
            donatItems.computeIfAbsent(id, k -> new AnimatedEffectItem(info.getFormattedTime())).update(info.getFormattedTime());
        }

        Map<String, Animation> snapshot = new LinkedHashMap<>(effectAnimations);
        for (Map.Entry<String, Animation> entry : snapshot.entrySet()) {
            String id = entry.getKey();
            Animation anim = entry.getValue();
            boolean active = activeEffectIds.contains(id) || donatIds.contains(id);
            if (active) {
                anim.start();
            } else {
                anim.reverse();
                if (anim.isFinished() && anim.getOutput() <= 0.01f) {
                    effectAnimations.remove(id);
                    animatedItems.remove(id);
                    cachedEffects.remove(id);
                    if (id.startsWith("donat_")) donatInfos.remove(id.substring("donat_".length()));
                }
            }
        }
    }

    public boolean hasContent() {
        return !activeEffectIds.isEmpty() || !donatIds.isEmpty();
    }

    public boolean isChatOpen() {
        return mc.screen instanceof ChatScreen;
    }

    public void initItem(String id, String time) {
        if (effectAnimations.containsKey(id)) {
            return;
        }
        Animation anim = new Animation(250, Easing.CUBIC_IN_OUT);
        anim.start();
        effectAnimations.put(id, anim);
        animatedItems.put(id, new AnimatedEffectItem(time));
    }

    public List<String> getVisibleIds() {
        List<String> visible = new ArrayList<>();
        for (String id : activeEffectIds) {
            if (getAnimation(id) > 0.01f) visible.add(id);
        }
        for (Map.Entry<String, Animation> entry : effectAnimations.entrySet()) {
            String id = entry.getKey();
            if (id.startsWith("donat_")) continue;
            if (!activeEffectIds.contains(id) && entry.getValue().getOutput() > 0.01f) {
                visible.add(id);
            }
        }
        for (String id : donatIds) {
            if (getAnimation(id) > 0.01f) visible.add(id);
        }
        for (Map.Entry<String, Animation> entry : effectAnimations.entrySet()) {
            String id = entry.getKey();
            if (!id.startsWith("donat_")) continue;
            if (!donatIds.contains(id) && entry.getValue().getOutput() > 0.01f) {
                visible.add(id);
            }
        }
        return visible;
    }

    public float getAnimation(String id) {
        Animation anim = effectAnimations.get(id);
        return anim == null ? 0f : (float) anim.getOutput();
    }

    public MobEffectInstance getCachedEffect(String id) {
        return cachedEffects.get(id);
    }

    public AnimatedEffectItem getAnimatedItem(String id) {
        return animatedItems.get(id);
    }

    public PotionEffectInfo getDonatInfo(String name) {
        return donatInfos.get(name);
    }

    public AnimatedEffectItem getDonatItem(String id) {
        return donatItems.get(id);
    }

    public String getCurrentFakeIcon() {
        return currentFakeIcon;
    }

    private String getEffectId(MobEffectInstance e) {
        return e.getEffect().unwrapKey().map(k -> k.identifier().toString()).orElse("?");
    }

    public String formatDuration(int ticks) {
        if (ticks < 0 || ticks == 32767 || ticks > 1000000) {
            return "inf";
        }
        return String.format("%d:%02d", (ticks / 20) / 60, (ticks / 20) % 60);
    }

    public static String getEffectName(MobEffectInstance e) {
        String name = e.getEffect().value().getDisplayName().getString();
        int amplifier = e.getAmplifier();
        return amplifier > 0 ? name + " " + getRomanNumeral(amplifier + 1) : name;
    }

    public static String getRomanNumeral(int n) {
        return switch (n) {
            case 1 -> "I"; case 2 -> "II"; case 3 -> "III"; case 4 -> "IV";
            case 5 -> "V"; case 6 -> "VI"; case 7 -> "VII"; case 8 -> "VIII";
            case 9 -> "IX"; case 10 -> "X"; default -> String.valueOf(n);
        };
    }

    public static Identifier getEffectTexture(Holder<MobEffect> e) {
        return e.unwrapKey().map(k -> Identifier.fromNamespaceAndPath(k.identifier().getNamespace(), "textures/mob_effect/" + k.identifier().getPath() + ".png")).orElse(Identifier.withDefaultNamespace("textures/mob_effect/speed.png"));
    }
}