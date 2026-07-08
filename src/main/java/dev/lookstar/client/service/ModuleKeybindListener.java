package dev.lookstar.client.service;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.input.KeyInputEvent;
import dev.lookstar.client.event.payload.input.MouseButtonEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.setting.ModuleSetting;
import dev.lookstar.client.module.setting.impl.KeyBindSetting;
import dev.lookstar.client.module.registry.ModuleRegistry;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public final class ModuleKeybindListener {

    private final ModuleRegistry moduleRegistry;

    public ModuleKeybindListener(ModuleRegistry moduleRegistry) {
        this.moduleRegistry = moduleRegistry;
    }

    @SubscribeEvent
    public void onKeyInput(KeyInputEvent event) {

        if (event.getAction() != GLFW.GLFW_PRESS || Minecraft.getInstance().screen != null) {
            return;
        }

        toggleMatching(event.getKeyCode());
    }

    @SubscribeEvent
    public void onMouseButton(MouseButtonEvent event) {

        if (!event.isPressed() || Minecraft.getInstance().screen != null) {
            return;
        }

        toggleMatching(KeyBindSetting.mouseButtonToKeyCode(event.getButton()));
    }

    private void toggleMatching(int bindCode) {

        for (ClientModule module : moduleRegistry.getModules()) {

            for (ModuleSetting setting : module.getSettings()) {

                if (!(setting instanceof KeyBindSetting bind)) {
                    continue;
                }

                if (bind.getKeyCode() != bindCode) {
                    continue;
                }

                if (bind.isToggleModule()) {
                    module.toggle();
                } else {
                    module.onEnable();
                }

                return;
            }
        }
    }
}

//package dev.lookstar.client.service;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.input.KeyInputEvent;
//import dev.lookstar.client.event.payload.input.MouseButtonEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.registry.ModuleRegistry;
//import dev.lookstar.client.module.setting.ModuleSetting;
//import dev.lookstar.client.module.setting.impl.KeyBindSetting;
//import net.minecraft.client.Minecraft;
//import org.lwjgl.glfw.GLFW;
//
//public final class ModuleKeybindListener {
//    private final ModuleRegistry moduleRegistry;
//
//    public ModuleKeybindListener(ModuleRegistry moduleRegistry) {
//        this.moduleRegistry = moduleRegistry;
//    }
//
//    @SubscribeEvent
//    public void onKeyInput(KeyInputEvent event) {
//        if (event.getAction() != GLFW.GLFW_PRESS || Minecraft.getInstance().screen != null) {
//            return;
//        }
//
//        toggleMatching(event.getKeyCode());
//    }
//
//    @SubscribeEvent
//    public void onMouseButton(MouseButtonEvent event) {
//        if (!event.isPressed() || Minecraft.getInstance().screen != null) {
//            return;
//        }
//
//        toggleMatching(KeyBindSetting.mouseButtonToKeyCode(event.getButton()));
//    }
//    private void toggleMatching(int bindCode) {
//        for (ClientModule module : moduleRegistry.getModules()) {
//
//            for (ModuleSetting setting : module.getSettings()) {
//                if (!(setting instanceof KeyBindSetting bind)) {
//                    continue;
//                }
//
//                if (bind.getKeyCode() != bindCode) {
//                    continue;
//                }
//
//                if (bind.isToggleModule()) {
//                    module.toggle();
//                } else {
//                    module.onEnable();
//                }
//
//                return;
//            }
//        }
////    private void toggleMatching(int bindCode) {
////        for (ClientModule module : moduleRegistry.getModules()) {
////            int keyCode = module.getKeyCode();
////            if (keyCode != 0 && keyCode == bindCode) {
////                module.toggle();
////            }
////        }
//    }
//}
