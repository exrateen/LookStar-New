package dev.lookstar.client.util.sound;

import dev.lookstar.client.module.impl.client.ClickGuiModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sound.sampled.*;
import java.io.BufferedInputStream;
import java.io.InputStream;

public class GuiSoundPlayer {

    private static final Logger LOGGER = LoggerFactory.getLogger(GuiSoundPlayer.class);

    public static void playToggleSound(boolean enabled) {
        if (ClickGuiModule.INSTANCE == null || !ClickGuiModule.INSTANCE.toggleSounds.isEnabled()) return;

        // Передаем громкость модулей
        double vol = ClickGuiModule.INSTANCE.moduleVolume.getValue();
        playSound(getToggleSoundFileName(enabled), vol);
    }

    public static void playGuiSound(boolean open) {
        if (ClickGuiModule.INSTANCE == null || !ClickGuiModule.INSTANCE.guiSounds.isEnabled()) return;

        // Передаем громкость GUI
        double vol = ClickGuiModule.INSTANCE.guiVolume.getValue();
        playSound(open ? "gui_open.wav" : "gui_close.wav", vol);
    }

    private static String getToggleSoundFileName(boolean enabled) {
        if (ClickGuiModule.INSTANCE == null) return enabled ? "celon.wav" : "celoff.wav";

        String currentMode = ClickGuiModule.INSTANCE.soundMode.getCurrentMode();
        return switch (currentMode) {
            case "sound" -> enabled ? "akron.wav" : "akroff.wav";
            case "sound2" -> enabled ? "nuron.wav" : "nuroff.wav";
            case "sound3" -> enabled ? "enableold.wav" : "disableold.wav";
            case "sound4"  -> enabled ? "default_on.wav" : "default_off.wav";
            case "sound5" -> enabled ? "Function_ON.wav" : "Function_OFF.wav";
            case "sound6"   -> enabled ? "module_enable.wav" : "module_disable.wav";
            case "sound7"   -> enabled ? "enable.wav" : "disable.wav";
            default -> enabled ? "celon.wav" : "celoff.wav";
        };
    }

    private static void playSound(String soundPath, double volumePercent) {
        new Thread(() -> {
            try (InputStream is = GuiSoundPlayer.class.getResourceAsStream("/assets/lookstar/sounds/gui_sounds/" + soundPath)) {
                if (is == null) return;

                try (InputStream bufferedIn = new BufferedInputStream(is);
                     AudioInputStream audioIn = AudioSystem.getAudioInputStream(bufferedIn)) {

                    Clip clip = AudioSystem.getClip();
                    clip.open(audioIn);

                    if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl gainControl = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);

                        // Конвертация из 0-100% в Децибелы
                        float dB = (volumePercent <= 0) ? -80.0f : (float) (Math.log10(volumePercent / 100.0) * 20.0);
                        gainControl.setValue(dB);
                    }

                    clip.start();
                    clip.addLineListener(event -> {
                        if (event.getType() == LineEvent.Type.STOP) clip.close();
                    });
                }
            } catch (Exception e) {
                LOGGER.error("Failed to play sound: {}", soundPath, e);
            }
        }, "GuiSoundThread").start();
    }
}

//package dev.lookstar.client.util.sound;
//
//import dev.lookstar.client.module.impl.client.ClickGuiModule;
//import org.slf4j.Logger;
//import org.slf4j.LoggerFactory;
//
//import javax.sound.sampled.AudioInputStream;
//import javax.sound.sampled.AudioSystem;
//import javax.sound.sampled.Clip;
//import javax.sound.sampled.LineEvent;
//import java.io.BufferedInputStream;
//import java.io.InputStream;
//
//public class GuiSoundPlayer {
//
//    private static final Logger LOGGER = LoggerFactory.getLogger(GuiSoundPlayer.class);
//
//    public static void playToggleSound(boolean enabled) {
//        playSound(getToggleSoundFileName(enabled));
//    }
//
//    public static void playGuiSound(boolean open) {
//        playSound(open ? "gui_open.wav" : "gui_close.wav");
//    }
//
//    private static String getToggleSoundFileName(boolean enabled) {
//        if (ClickGuiModule.INSTANCE == null) {
//            return enabled ? "celon.wav" : "celoff.wav";
//        }
//
//        String currentMode = ClickGuiModule.INSTANCE.soundMode.getCurrentMode();
//
//        return switch (currentMode) {
//            case "sound" -> enabled ? "akron.wav" : "akroff.wav";
//            case "sound2" -> enabled ? "nuron.wav" : "nuroff.wav";
//            case "sound3" -> enabled ? "enableold.wav" : "disableold.wav";
//            default -> enabled ? "celon.wav" : "celoff.wav";
//        };
//    }
//
//    private static void playSound(String soundPath) {
//        new Thread(() -> {
//            try (InputStream is = GuiSoundPlayer.class.getResourceAsStream("/assets/lookstar/sounds/gui_sounds/" + soundPath)) {
//                if (is == null) {
//                    LOGGER.warn("Sound file not found: {}", soundPath);
//                    return;
//                }
//
//                try (InputStream bufferedIn = new BufferedInputStream(is);
//                     AudioInputStream audioIn = AudioSystem.getAudioInputStream(bufferedIn)) {
//
//                    Clip clip = AudioSystem.getClip();
//                    clip.open(audioIn);
//                    clip.start();
//
//                    clip.addLineListener(event -> {
//                        if (event.getType() == LineEvent.Type.STOP) {
//                            clip.close();
//                        }
//                    });
//                }
//            } catch (Exception e) {
//                LOGGER.error("Failed to play sound: {}", soundPath, e);
//            }
//        }, "GuiSoundThread").start();
//    }
//}
//
////package dev.lookstar.client.util.sound;
////
////import dev.lookstar.client.module.impl.client.ClickGuiModule;
////import org.slf4j.Logger;
////import org.slf4j.LoggerFactory;
////
////import javax.sound.sampled.AudioInputStream;
////import javax.sound.sampled.AudioSystem;
////import javax.sound.sampled.Clip;
////import javax.sound.sampled.LineEvent;
////import java.io.BufferedInputStream;
////import java.io.InputStream;
////
////public class GuiSoundPlayer {
////
////    private static final Logger LOGGER = LoggerFactory.getLogger(GuiSoundPlayer.class);
////
////    public static void playToggleSound(boolean enabled) {
////        playSound(getFileNameByMode(enabled));
////    }
////
////    private static String getFileNameByMode(boolean enabled) {
////        if (ClickGuiModule.INSTANCE == null) {
////            return enabled ? "celon.wav" : "celoff.wav";
////        }
////
////        String currentMode = ClickGuiModule.INSTANCE.soundMode.getCurrentMode();
////
////        return switch (currentMode) {
////            case "sound" -> enabled ? "akron.wav" : "akroff.wav";
////            case "sound2" -> enabled ? "nuron.wav" : "nuroff.wav";
////            case "sound3" -> enabled ? "enableold.wav" : "disableold.wav";
////            default -> enabled ? "celon.wav" : "celoff.wav";
////        };
////    }
////
////    private static void playSound(String soundPath) {
////        new Thread(() -> {
////            try (InputStream is = GuiSoundPlayer.class.getResourceAsStream("/assets/lookstar/sounds/gui_sounds/" + soundPath)) {
////                if (is == null) {
////                    LOGGER.warn("Sound file not found: {}", soundPath);
////                    return;
////                }
////
////                // Используем try-with-resources для потоков
////                try (InputStream bufferedIn = new BufferedInputStream(is);
////                     AudioInputStream audioIn = AudioSystem.getAudioInputStream(bufferedIn)) {
////
////                    Clip clip = AudioSystem.getClip();
////                    clip.open(audioIn);
////                    clip.start();
////
////                    clip.addLineListener(event -> {
////                        if (event.getType() == LineEvent.Type.STOP) {
////                            clip.close();
////                        }
////                    });
////                }
////            } catch (Exception e) {
////                LOGGER.error("Failed to play sound: {}", soundPath, e);
////            }
////        }, "GuiSoundThread").start();
////    }
////}
