package dev.lookstar.client.module.registry;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.util.runtime.AnnotatedComponentLoader;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ModuleRegistry {

    private static final String MODULE_PACKAGE = "dev.lookstar.client.module.impl";
    private static final String HUD_PACKAGE = "dev.lookstar.client.hud.elements";

    private final List<ClientModule> modules;

    public ModuleRegistry() {

        List<ClientModule> loadedModules = new ArrayList<>();

        loadedModules.addAll(
                AnnotatedComponentLoader.loadAnnotatedInstances(
                        LookStarClient.MOD_ID,
                        MODULE_PACKAGE,
                        ModuleMetadata.class,
                        ClientModule.class,
                        Comparator.comparingInt((ClientModule module) -> module.getCategory().ordinal())
                                .thenComparing(ClientModule::getName, String.CASE_INSENSITIVE_ORDER)
                                .thenComparing(module -> module.getClass().getName()),
                        ClientModule::getName,
                        "modules"
                )
        );

        loadedModules.addAll(
                AnnotatedComponentLoader.loadAnnotatedInstances(
                        LookStarClient.MOD_ID,
                        HUD_PACKAGE,
                        ModuleMetadata.class,
                        ClientModule.class,
                        Comparator.comparingInt((ClientModule module) -> module.getCategory().ordinal())
                                .thenComparing(ClientModule::getName, String.CASE_INSENSITIVE_ORDER)
                                .thenComparing(module -> module.getClass().getName()),
                        ClientModule::getName,
                        "hud"
                )
        );

        this.modules = loadedModules;

        LookStarClient.LOGGER.info(
                "Auto-discovered {} LookStar modules",
                modules.size()
        );
    }

    public List<ClientModule> getModules(ModuleCategory category) {
        return modules.stream()
                .filter(module -> module.getCategory() == category)
                .toList();
    }

    public <T extends ClientModule> T getModule(Class<T> tClass) {
        return modules.stream()
                .filter(module -> module.getClass() == tClass)
                .map(tClass::cast)
                .findFirst()
                .orElse(null);
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent e) {

        if (e.getStage() != LocalPlayerTickEvent.Stage.PRE) {
            return;
        }

        for (ClientModule m : modules) {

            if (m.isState() && m.getRestriction().isVisible()) {
                m.setState(false);
            }
        }
    }

    public List<ClientModule> getModules() {
        return modules;
    }
}

//package dev.lookstar.client.module.registry;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.util.runtime.AnnotatedComponentLoader;
//
//import java.util.Comparator;
//import java.util.List;
//
//public class ModuleRegistry {
//
//    private static final String MODULE_PACKAGE = "dev.lookstar.client.module.impl";
//    private final List<ClientModule> modules;
//
//    public ModuleRegistry() {
//        modules = AnnotatedComponentLoader.loadAnnotatedInstances(
//                LookStarClient.MOD_ID,
//                MODULE_PACKAGE,
//                ModuleMetadata.class,
//                ClientModule.class,
//                Comparator.comparingInt((ClientModule module) -> module.getCategory().ordinal())
//                        .thenComparing(ClientModule::getName, String.CASE_INSENSITIVE_ORDER)
//                        .thenComparing(module -> module.getClass().getName()),
//                ClientModule::getName,
//                "modules"
//        );
//
//        LookStarClient.LOGGER.info("Auto-discovered {} LookStar modules", modules.size());
//    }
//
//    public List<ClientModule> getModules(ModuleCategory category) {
//        return modules.stream().filter(module -> module.getCategory() == category).toList();
//    }
//
//    public <T extends ClientModule> T getModule(Class<T> tClass) {
//        return modules.stream().filter(module -> module.getClass() == tClass).map(tClass::cast).findFirst().orElse(null);
//    }
//
//
//
//    @SubscribeEvent
//    public void onUpdate(LocalPlayerTickEvent e) {
//        if (e.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
//
//        for (ClientModule m : modules) {
//            if (m.isState() && m.getRestriction().isVisible()) {
//                m.setState(false);
//            }
//        }
//    }
//
//    public List<ClientModule> getModules() {
//        return this.modules;
//    }
//}
