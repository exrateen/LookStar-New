package dev.lookstar.client.mixin;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.*;

 
public final class LookStarMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("LookStarMixinPlugin");

    private static final Set<String> LUNAR_TOKENS = Set.of(
            "lunar",
            "lunarclient",
            "lunar-client",
            "lunar client",
            "apollo",
            "ichor",
            "genesis",
            "moonsworth"
    );

    private static final Set<String> LABYMOD_TOKENS = Set.of(
            "laby",
            "laby-mod",
            "labymod",
            "labymod4",
            "labymod-4",
            "labyfabric",
            "labymod-neo",
            "labymod-api",
            "labymedia"
    );

    private static final Set<String> DETECTION_PROPERTY_NAMES = Set.of(
            "minecraft.launcher.brand",
            "minecraft.launcher.version",
            "fabric.loader.launcher",
            "fabric.dli.env",
            "fabric.dli.main",
            "sun.java.command"
    );

    private static final Set<String> LUNAR_CLASSES = Set.of(
            "com.moonsworth.lunar.genesis.Genesis",
            "com.moonsworth.lunar.ichor.Ichor",
            "com.moonsworth.lunar.client.LunarClient"
    );

    private static final Set<String> LABYMOD_CLASSES = Set.of(
            "net.labymod.api.Laby",
            "net.labymod.main.LabyMod"
    );

    private static final Map<String, MixinRule> MIXIN_RULES = Map.of(
            "MouseHandlerMixin", new MixinRule(Set.of(ClientProfile.LUNAR
                    , ClientProfile.LABYMOD
            ), "Lunar/LabyMod can patch mouse input handling"),
            "TitleScreenMixin", new MixinRule(Set.of(ClientProfile.LUNAR, ClientProfile.LABYMOD), "Lunar/LabyMod can patch mouse input handling"),
            "LivingEntityRendererMixin", new MixinRule(Set.of(ClientProfile.LUNAR), "Lunar can patch living entity render state extraction"));

    private static volatile CompatibilityState compatibilityState = CompatibilityState.empty();

    private static CompatibilityState detectState() {
        Set<String> signals = new TreeSet<>();
        Set<ClientProfile> profiles = LookStarMixinPlugin.detectProfiles(signals);

        return new CompatibilityState(
                profiles,
                Collections.unmodifiableSet(signals)
        );
    }

    private static Set<ClientProfile> detectProfiles(Set<String> signals) {
        EnumSet<ClientProfile> profiles = EnumSet.noneOf(ClientProfile.class);

        if (LookStarMixinPlugin.detectLunar(signals)) {
            profiles.add(ClientProfile.LUNAR);
        }

        if (LookStarMixinPlugin.detectLabyMod(signals)) {
            profiles.add(ClientProfile.LABYMOD);
        }

        if (profiles.isEmpty()) {
            profiles.add(ClientProfile.VANILLA);
            signals.add("profile:vanilla");
        }

        return Collections.unmodifiableSet(profiles);
    }

    private static boolean detectLunar(Set<String> signals) {
        return LookStarMixinPlugin.hasFabricSignal(LUNAR_TOKENS, signals)
                | LookStarMixinPlugin.hasClassSignal(LUNAR_CLASSES, signals)
                | LookStarMixinPlugin.hasClassPathSignal(LUNAR_TOKENS, signals)
                | LookStarMixinPlugin.hasLaunchArgumentSignal(LUNAR_TOKENS, signals)
                | LookStarMixinPlugin.hasSystemPropertySignal(LUNAR_TOKENS, signals);
    }

    private static boolean detectLabyMod(Set<String> signals) {
        return LookStarMixinPlugin.hasFabricSignal(LABYMOD_TOKENS, signals)
                | LookStarMixinPlugin.hasClassSignal(LABYMOD_CLASSES, signals)
                | LookStarMixinPlugin.hasClassPathSignal(LABYMOD_TOKENS, signals)
                | LookStarMixinPlugin.hasLaunchArgumentSignal(LABYMOD_TOKENS, signals)
                | LookStarMixinPlugin.hasSystemPropertySignal(LABYMOD_TOKENS, signals);
    }

    private static boolean hasFabricSignal(Set<String> tokens, Set<String> signals) {
        try {
            FabricLoader loader = FabricLoader.getInstance();
            boolean detected = false;

            for (String token : tokens) {
                if (loader.isModLoaded(token)) {
                    signals.add("fabric:id:" + token);
                    detected = true;
                }
            }

            for (ModContainer modContainer : loader.getAllMods()) {
                String id = LookStarMixinPlugin.lower(modContainer.getMetadata().getId());
                String name = LookStarMixinPlugin.lower(modContainer.getMetadata().getName());

                if (LookStarMixinPlugin.containsAnyToken(id, tokens) || LookStarMixinPlugin.containsAnyToken(name, tokens)) {
                    signals.add("fabric:metadata:" + id + "/" + name);
                    detected = true;
                }
            }

            return detected;
        } catch (Throwable exception) {
            signals.add("fabric:unavailable:" + exception.getClass().getSimpleName());
            return false;
        }
    }

    private static boolean hasClassSignal(Set<String> classNames, Set<String> signals) {
        boolean detected = false;
        ClassLoader classLoader = LookStarMixinPlugin.class.getClassLoader();

        for (String className : classNames) {
            try {
                Class.forName(className, false, classLoader);
                signals.add("class:" + className);
                detected = true;
            } catch (Throwable ignored) {
            }
        }

        return detected;
    }

    private static boolean hasClassPathSignal(Set<String> tokens, Set<String> signals) {
        try {
            String classPath = LookStarMixinPlugin.lower(System.getProperty("java.class.path", ""));
            boolean detected = false;

            for (String token : tokens) {
                if (classPath.contains(token)) {
                    signals.add("classpath:" + token);
                    detected = true;
                }
            }

            return detected;
        } catch (Throwable exception) {
            signals.add("classpath:unavailable:" + exception.getClass().getSimpleName());
            return false;
        }
    }

    private static boolean hasLaunchArgumentSignal(Set<String> tokens, Set<String> signals) {
        try {
            boolean detected = false;

            for (String argument : FabricLoader.getInstance().getLaunchArguments(true)) {
                String lowerArgument = LookStarMixinPlugin.lower(argument);

                for (String token : tokens) {
                    if (lowerArgument.contains(token)) {
                        signals.add("launchArg:" + token);
                        detected = true;
                    }
                }
            }

            return detected;
        } catch (Throwable exception) {
            signals.add("launchArg:unavailable:" + exception.getClass().getSimpleName());
            return false;
        }
    }

    private static boolean hasSystemPropertySignal(Set<String> tokens, Set<String> signals) {
        boolean detected = false;

        for (String propertyName : DETECTION_PROPERTY_NAMES) {
            try {
                String propertyValue = LookStarMixinPlugin.lower(System.getProperty(propertyName, ""));

                for (String token : tokens) {
                    if (propertyValue.contains(token)) {
                        signals.add("property:" + propertyName + ":" + token);
                        detected = true;
                    }
                }
            } catch (Throwable exception) {
                signals.add("property:" + propertyName + ":unavailable:" + exception.getClass().getSimpleName());
            }
        }

        return detected;
    }

    private static MixinDecision decideMixin(String simpleName, CompatibilityState state) {
        MixinRule rule = MIXIN_RULES.get(simpleName);
        if (rule != null && rule.matches(state.profiles())) {
            return MixinDecision.deny(
                    "disabled for " + rule.matchedProfiles(state.profiles()) + " compatibility: " + rule.reason()
            );
        }

        return MixinDecision.apply("no compatibility rule matched");
    }

    private static String simpleMixinName(String mixinClassName) {
        if (mixinClassName == null || mixinClassName.isBlank()) {
            return "";
        }

        int packageSeparator = mixinClassName.lastIndexOf('.');
        return packageSeparator == -1 ? mixinClassName : mixinClassName.substring(packageSeparator + 1);
    }

    private static boolean containsAnyToken(String value, Set<String> tokens) {
        for (String token : tokens) {
            if (value.contains(token)) {
                return true;
            }
        }

        return false;
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    @Override
    public void onLoad(String mixinPackage) {
        CompatibilityState detectedState = LookStarMixinPlugin.detectState();
        compatibilityState = detectedState;

        if (detectedState.hasCompatibilityProfile()) {
            LOGGER.info(
                    "[LookStarMixinPlugin] Loaded {} with profiles={}, signals={}",
                    mixinPackage,
                    detectedState.profiles(),
                    detectedState.signals()
            );
        }
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        CompatibilityState state = compatibilityState;
        String simpleName = LookStarMixinPlugin.simpleMixinName(mixinClassName);
        MixinDecision decision = LookStarMixinPlugin.decideMixin(simpleName, state);

        if (!decision.apply()) {
            LOGGER.warn(
                    "[LookStarMixinPlugin] Disabling {} for {}: {}",
                    simpleName,
                    targetClassName,
                    decision.reason()
            );
        }

        return decision.apply();
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    private enum ClientProfile {
        VANILLA("vanilla"),
        LUNAR("lunar"),
        LABYMOD("labymod");

        private final String id;

        ClientProfile(String id) {
            this.id = id;
        }

        @Override
        public String toString() {
            return id;
        }
    }

    private record CompatibilityState(
            Set<ClientProfile> profiles,
            Set<String> signals
    ) {
        private static CompatibilityState empty() {
            return new CompatibilityState(
                    Set.of(ClientProfile.VANILLA),
                    Set.of()
            );
        }

        private boolean hasCompatibilityProfile() {
            return profiles.contains(ClientProfile.LUNAR) || profiles.contains(ClientProfile.LABYMOD);
        }
    }

    private record MixinRule(Set<ClientProfile> disabledProfiles, String reason) {
        private boolean matches(Set<ClientProfile> profiles) {
            for (ClientProfile profile : profiles) {
                if (disabledProfiles.contains(profile)) {
                    return true;
                }
            }

            return false;
        }

        private String matchedProfiles(Set<ClientProfile> profiles) {
            Set<String> matched = new TreeSet<>();

            for (ClientProfile profile : profiles) {
                if (disabledProfiles.contains(profile)) {
                    matched.add(profile.toString());
                }
            }

            return String.join("+", matched);
        }
    }

    private record MixinDecision(boolean apply, String reason) {
        private static MixinDecision apply(String reason) {
            return new MixinDecision(true, reason);
        }

        private static MixinDecision deny(String reason) {
            return new MixinDecision(false, reason);
        }
    }
}
