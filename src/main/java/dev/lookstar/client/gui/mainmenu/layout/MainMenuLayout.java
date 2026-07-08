package dev.lookstar.client.gui.mainmenu.layout;

import dev.lookstar.client.gui.mainmenu.actions.ExitGameAction;
import dev.lookstar.client.gui.mainmenu.actions.OpenChildScreenAction;
import dev.lookstar.client.gui.mainmenu.actions.OpenLinkAction;
import dev.lookstar.client.gui.mainmenu.actions.OpenModMenuScreenAction;
import dev.lookstar.client.gui.mainmenu.components.ExitMenuButton;
import dev.lookstar.client.gui.mainmenu.components.MainMenuButton;
import dev.lookstar.client.gui.mainmenu.components.SocialLinkButton;
import dev.lookstar.client.gui.mainmenu.data.MainMenuIcons;
import dev.lookstar.client.gui.mainmenu.data.SocialLinks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

import java.util.ArrayList;
import java.util.List;

public class MainMenuLayout {

    private static final String MULTIPLAYER_LABEL = "Multiplayer";
    private static final String SINGLEPLAYER_LABEL = "Singleplayer";
    private static final String MODS_LABEL = "Mods";
    private static final String OPTIONS_LABEL = "Options";

    private static final String DISCORD_LABEL = "Discord";
    private static final String TELEGRAM_LABEL = "Telegram";
    private static final String YOUTUBE_LABEL = "YouTube";
    private static final String DONATE_LABEL = "Donate";

    private static final float NAVIGATION_OFFSET_Y = -60.0f;

    // расстояние от кнопок меню до соц. панели
    private static final float SOCIAL_PADDING = 5.0f;

    private static final float SOCIAL_GAP = 8.0f;

    private static final float MENU_SHIFT_Y = 0.0f;
    private static final float MENU_SHIFT_X = 0.0f;

    private static final int NAVIGATION_BUTTON_WIDTH = 200;
    private static final int NAVIGATION_BUTTON_HEIGHT = 26;
    private static final int BUTTON_GAP = 5;
    private static final int EXIT_BUTTON_WIDTH = 26;

    private static final float SOCIAL_BUTTON_SIZE = 22.0f;

    private final boolean modMenuAvailable;

    private final List<MainMenuButton> navigationButtons = new ArrayList<>();
    private final List<SocialLinkButton> socialButtons = new ArrayList<>();
    private final ExitMenuButton exitButton;

    public MainMenuLayout(boolean modMenuAvailable) {
        this.modMenuAvailable = modMenuAvailable;

        addNavigationButtons();
        this.exitButton = new ExitMenuButton(EXIT_BUTTON_WIDTH, NAVIGATION_BUTTON_HEIGHT, new ExitGameAction());
        addSocialButtons();
    }

    private void addNavigationButtons() {
        navigationButtons.add(new MainMenuButton(
                SINGLEPLAYER_LABEL,
                MainMenuIcons.SINGLEPLAYER,
                NAVIGATION_BUTTON_WIDTH,
                NAVIGATION_BUTTON_HEIGHT,
                new OpenChildScreenAction(SelectWorldScreen::new)
        ));

        navigationButtons.add(new MainMenuButton(
                MULTIPLAYER_LABEL,
                MainMenuIcons.MULTIPLAYER,
                NAVIGATION_BUTTON_WIDTH,
                NAVIGATION_BUTTON_HEIGHT,
                new OpenChildScreenAction(JoinMultiplayerScreen::new)
        ));

        if (modMenuAvailable) {
            navigationButtons.add(new MainMenuButton(
                    MODS_LABEL,
                    MainMenuIcons.MODS,
                    NAVIGATION_BUTTON_WIDTH,
                    NAVIGATION_BUTTON_HEIGHT,
                    new OpenModMenuScreenAction()
            ));
        }

        navigationButtons.add(new MainMenuButton(
                OPTIONS_LABEL,
                MainMenuIcons.OPTIONS,
                NAVIGATION_BUTTON_WIDTH - (EXIT_BUTTON_WIDTH + BUTTON_GAP),
                NAVIGATION_BUTTON_HEIGHT,
                new OpenChildScreenAction(parent -> new OptionsScreen(parent, Minecraft.getInstance().options))
        ));
    }

    private void addSocialButtons() {
        socialButtons.add(new SocialLinkButton(DISCORD_LABEL, MainMenuIcons.DISCORD, SOCIAL_BUTTON_SIZE,
                new OpenLinkAction(SocialLinks.DISCORD)));

        socialButtons.add(new SocialLinkButton(TELEGRAM_LABEL, MainMenuIcons.TELEGRAM, SOCIAL_BUTTON_SIZE,
                new OpenLinkAction(SocialLinks.TELEGRAM)));

        socialButtons.add(new SocialLinkButton(YOUTUBE_LABEL, MainMenuIcons.YOUTUBE, SOCIAL_BUTTON_SIZE,
                new OpenLinkAction(SocialLinks.YOUTUBE)));

        socialButtons.add(new SocialLinkButton(DONATE_LABEL, MainMenuIcons.DONATE, SOCIAL_BUTTON_SIZE,
                new OpenLinkAction(SocialLinks.DONATE)));
    }

    private float getFixedMouseX(float mouseX, float fixedSw) {
        return mouseX * (fixedSw / Minecraft.getInstance().getWindow().getGuiScaledWidth());
    }

    private float getFixedMouseY(float mouseY, float fixedSh) {
        return mouseY * (fixedSh / Minecraft.getInstance().getWindow().getGuiScaledHeight());
    }

    private float getNavStartY(float centerY) {
        return centerY + NAVIGATION_OFFSET_Y + MENU_SHIFT_Y;
    }

    private float getNavX(float sw) {
        return (sw / 2f - NAVIGATION_BUTTON_WIDTH / 2f) + MENU_SHIFT_X;
    }

    private float getNavBlockBottomY(float centerY) {
        float startY = getNavStartY(centerY);
        int count = navigationButtons.size();

        // последняя кнопка + её высота
        return startY + (count - 1) * (NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP)
                + NAVIGATION_BUTTON_HEIGHT;
    }

    private float getSocialStartX(float sw) {
        float total = socialButtons.size() * SOCIAL_BUTTON_SIZE
                + (socialButtons.size() - 1) * SOCIAL_GAP;

        return (sw / 2f) - (total / 2f) + MENU_SHIFT_X;
    }

    private float getSocialY(float centerY) {
        return getNavBlockBottomY(centerY) + SOCIAL_PADDING;
    }

    public void render(GuiGraphics context, float sw, float sh, float centerY, int mouseX, int mouseY) {

        float navStartY = getNavStartY(centerY);
        float navX = getNavX(sw);

        int fx = (int) getFixedMouseX(mouseX, sw);
        int fy = (int) getFixedMouseY(mouseY, sh);

        // --- NAV BUTTONS ---
        float y = navStartY;
        for (MainMenuButton btn : navigationButtons) {
            btn.draw(context, navX, y, fx, fy);
            y += NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP;
        }

        // --- EXIT BUTTON ---
        exitButton.draw(
                context,
                navX + NAVIGATION_BUTTON_WIDTH - EXIT_BUTTON_WIDTH,
                y - (NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP),
                fx,
                fy
        );

        // --- SOCIAL BUTTONS (ЖЁСТКО ПОД МЕНЮ) ---
        float socialX = getSocialStartX(sw);
        float socialY = getSocialY(centerY);

        for (int i = 0; i < socialButtons.size(); i++) {
            float x = socialX + i * (SOCIAL_BUTTON_SIZE + SOCIAL_GAP);
            socialButtons.get(i).draw(context, x, socialY, fx, fy);
        }
    }

    public boolean mouseClicked(float mouseX, float mouseY, float sw, float sh, float centerY, Screen screen) {

        float fx = getFixedMouseX(mouseX, sw);
        float fy = getFixedMouseY(mouseY, sh);

        float navStartY = getNavStartY(centerY);
        float navX = getNavX(sw);

        // exit
        float exitY = navStartY + (navigationButtons.size() - 1)
                * (NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP);

        if (exitButton.contains(navX + NAVIGATION_BUTTON_WIDTH - EXIT_BUTTON_WIDTH, exitY, fx, fy)) {
            exitButton.trigger(screen);
            return true;
        }

        // nav buttons
        float y = navStartY;
        for (MainMenuButton btn : navigationButtons) {
            if (btn.contains(navX, y, fx, fy)) {
                btn.trigger(screen);
                return true;
            }
            y += NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP;
        }

        // social
        float socialX = getSocialStartX(sw);
        float socialY = getSocialY(centerY);

        for (int i = 0; i < socialButtons.size(); i++) {
            float x = socialX + i * (SOCIAL_BUTTON_SIZE + SOCIAL_GAP);

            if (socialButtons.get(i).contains(x, socialY, fx, fy)) {
                socialButtons.get(i).trigger(screen);
                return true;
            }
        }

        return false;
    }
}

//package dev.lookstar.client.gui.mainmenu.layout;
//
//import dev.lookstar.client.gui.mainmenu.actions.ExitGameAction;
//import dev.lookstar.client.gui.mainmenu.actions.OpenChildScreenAction;
//import dev.lookstar.client.gui.mainmenu.actions.OpenLinkAction;
//import dev.lookstar.client.gui.mainmenu.actions.OpenModMenuScreenAction;
//import dev.lookstar.client.gui.mainmenu.components.ExitMenuButton;
//import dev.lookstar.client.gui.mainmenu.components.MainMenuButton;
//import dev.lookstar.client.gui.mainmenu.components.SocialLinkButton;
//import dev.lookstar.client.gui.mainmenu.data.MainMenuIcons;
//import dev.lookstar.client.gui.mainmenu.data.SocialLinks;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.client.gui.screens.Screen;
//import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
//import net.minecraft.client.gui.screens.options.OptionsScreen;
//import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
//
//import java.util.ArrayList;
//import java.util.List;
//
//public class MainMenuLayout {
//
//    private static final String MULTIPLAYER_LABEL = "Multiplayer";
//    private static final String SINGLEPLAYER_LABEL = "Singleplayer";
//    private static final String MODS_LABEL = "Mods";
//    private static final String OPTIONS_LABEL = "Options";
//
//    private static final String DISCORD_LABEL = "Discord";
//    private static final String TELEGRAM_LABEL = "Telegram";
//    private static final String YOUTUBE_LABEL = "YouTube";
//    private static final String DONATE_LABEL = "Donate";
//
//    private static final float NAVIGATION_OFFSET_Y = -60.0f;
//    private static final float SOCIAL_BOTTOM_OFFSET = 185.0f;
//    private static final float SOCIAL_GAP = 8.0f;
//    private static final float MENU_SHIFT_Y = 0.0f;
//    private static final float MENU_SHIFT_X = 0.0f;
//
//    private static final int NAVIGATION_BUTTON_WIDTH = 200;
//    private static final int NAVIGATION_BUTTON_HEIGHT = 26;
//    private static final int BUTTON_GAP = 5;
//    private static final int EXIT_BUTTON_WIDTH = 26;
//    private static final float SOCIAL_BUTTON_SIZE = 22.0f;
//
//    private final boolean modMenuAvailable;
//    private final List<MainMenuButton> navigationButtons = new ArrayList<>();
//    private final List<SocialLinkButton> socialButtons = new ArrayList<>();
//    private final ExitMenuButton exitButton;
//
//    public MainMenuLayout(boolean modMenuAvailable) {
//        this.modMenuAvailable = modMenuAvailable;
//
//        addNavigationButtons();
//        this.exitButton = new ExitMenuButton(EXIT_BUTTON_WIDTH, NAVIGATION_BUTTON_HEIGHT, new ExitGameAction());
//        addSocialButtons();
//    }
//
//    private void addNavigationButtons() {
//        navigationButtons.add(new MainMenuButton(SINGLEPLAYER_LABEL, MainMenuIcons.SINGLEPLAYER, NAVIGATION_BUTTON_WIDTH, NAVIGATION_BUTTON_HEIGHT, new OpenChildScreenAction(SelectWorldScreen::new)));
//        navigationButtons.add(new MainMenuButton(MULTIPLAYER_LABEL, MainMenuIcons.MULTIPLAYER, NAVIGATION_BUTTON_WIDTH, NAVIGATION_BUTTON_HEIGHT, new OpenChildScreenAction(JoinMultiplayerScreen::new)));
//        if (modMenuAvailable) {
//            navigationButtons.add(new MainMenuButton(MODS_LABEL, MainMenuIcons.MODS, NAVIGATION_BUTTON_WIDTH, NAVIGATION_BUTTON_HEIGHT, new OpenModMenuScreenAction()));
//        }
//        navigationButtons.add(new MainMenuButton(OPTIONS_LABEL, MainMenuIcons.OPTIONS, NAVIGATION_BUTTON_WIDTH - (EXIT_BUTTON_WIDTH + BUTTON_GAP), NAVIGATION_BUTTON_HEIGHT, new OpenChildScreenAction(parent -> new OptionsScreen(parent, Minecraft.getInstance().options))));
//    }
//
//    private void addSocialButtons() {
//        socialButtons.add(new SocialLinkButton(DISCORD_LABEL, MainMenuIcons.DISCORD, SOCIAL_BUTTON_SIZE, new OpenLinkAction(SocialLinks.DISCORD)));
//        socialButtons.add(new SocialLinkButton(TELEGRAM_LABEL, MainMenuIcons.TELEGRAM, SOCIAL_BUTTON_SIZE, new OpenLinkAction(SocialLinks.TELEGRAM)));
//        socialButtons.add(new SocialLinkButton(YOUTUBE_LABEL, MainMenuIcons.YOUTUBE, SOCIAL_BUTTON_SIZE, new OpenLinkAction(SocialLinks.YOUTUBE)));
//        socialButtons.add(new SocialLinkButton(DONATE_LABEL, MainMenuIcons.DONATE, SOCIAL_BUTTON_SIZE, new OpenLinkAction(SocialLinks.DONATE)));
//    }
//
//    private float getFixedMouseX(float mouseX, float fixedSw) {
//        return mouseX * (fixedSw / Minecraft.getInstance().getWindow().getGuiScaledWidth());
//    }
//
//    private float getFixedMouseY(float mouseY, float fixedSh) {
//        return mouseY * (fixedSh / Minecraft.getInstance().getWindow().getGuiScaledHeight());
//    }
//
//    private float getStartSocialX(float sw) {
//        // Общая ширина = сумма размеров кнопок + сумма зазоров между ними
//        float totalSocialWidth = (socialButtons.size() * SOCIAL_BUTTON_SIZE) + ((socialButtons.size() - 1) * SOCIAL_GAP);
//        return (sw / 2f) - (totalSocialWidth / 2f) + MENU_SHIFT_X;
//    }
//
//    public void render(GuiGraphics context, float sw, float sh, float centerY, int mouseX, int mouseY) {
//        float navigationStartY = centerY + NAVIGATION_OFFSET_Y + MENU_SHIFT_Y;
//        float navigationX = (sw / 2f - NAVIGATION_BUTTON_WIDTH / 2f) + MENU_SHIFT_X;
//
//        int fixedMouseX = (int) getFixedMouseX((float) mouseX, sw);
//        int fixedMouseY = (int) getFixedMouseY((float) mouseY, sh);
//
//        float buttonY = navigationStartY;
//        for (MainMenuButton navigationButton : navigationButtons) {
//            navigationButton.draw(context, navigationX, buttonY, fixedMouseX, fixedMouseY);
//            buttonY += NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP;
//        }
//
//        exitButton.draw(context, navigationX + NAVIGATION_BUTTON_WIDTH - EXIT_BUTTON_WIDTH, getExitButtonY(navigationStartY), fixedMouseX, fixedMouseY);
//
//        float startSocialX = getStartSocialX(sw);
//        float socialY = sh - SOCIAL_BOTTOM_OFFSET + (modMenuAvailable ? 0 : -32);
//
//        for (int i = 0; i < socialButtons.size(); i++) {
//            // Расстояние между иконками теперь чисто SOCIAL_GAP
//            float socialX = startSocialX + (i * (SOCIAL_BUTTON_SIZE + SOCIAL_GAP));
//            socialButtons.get(i).draw(context, socialX, socialY, fixedMouseX, fixedMouseY);
//        }
//    }
//
//    public boolean mouseClicked(float mouseX, float mouseY, float sw, float sh, float centerY, Screen screen) {
//        float fixedMouseX = getFixedMouseX(mouseX, sw);
//        float fixedMouseY = getFixedMouseY(mouseY, sh);
//
//        float navigationStartY = centerY + NAVIGATION_OFFSET_Y + MENU_SHIFT_Y;
//        float navigationX = (sw / 2f - NAVIGATION_BUTTON_WIDTH / 2f) + MENU_SHIFT_X;
//
//        if (exitButton.contains(navigationX + NAVIGATION_BUTTON_WIDTH - EXIT_BUTTON_WIDTH, getExitButtonY(navigationStartY), fixedMouseX, fixedMouseY)) {
//            exitButton.trigger(screen);
//            return true;
//        }
//
//        float buttonY = navigationStartY;
//        for (MainMenuButton navButton : navigationButtons) {
//            if (navButton.contains(navigationX, buttonY, fixedMouseX, fixedMouseY)) {
//                navButton.trigger(screen);
//                return true;
//            }
//            buttonY += NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP;
//        }
//
//        float startSocialX = getStartSocialX(sw);
//        float socialY = sh - SOCIAL_BOTTOM_OFFSET + (modMenuAvailable ? 0 : -32);
//        for (int i = 0; i < socialButtons.size(); i++) {
//            float socialX = startSocialX + (i * (SOCIAL_BUTTON_SIZE + SOCIAL_GAP));
//            if (socialButtons.get(i).contains(socialX, socialY, fixedMouseX, fixedMouseY)) {
//                socialButtons.get(i).trigger(screen);
//                return true;
//            }
//        }
//        return false;
//    }
//
//    private float getExitButtonY(float navigationStartY) {
//        return navigationStartY + (NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP) * (navigationButtons.size() - 1);
//    }
//}
//
////package dev.lookstar.client.gui.mainmenu.layout;
////
////import dev.lookstar.client.gui.mainmenu.actions.ExitGameAction;
////import dev.lookstar.client.gui.mainmenu.actions.OpenChildScreenAction;
////import dev.lookstar.client.gui.mainmenu.actions.OpenLinkAction;
////import dev.lookstar.client.gui.mainmenu.actions.OpenModMenuScreenAction;
////import dev.lookstar.client.gui.mainmenu.components.ExitMenuButton;
////import dev.lookstar.client.gui.mainmenu.components.MainMenuButton;
////import dev.lookstar.client.gui.mainmenu.components.SocialLinkButton;
////import dev.lookstar.client.gui.mainmenu.data.MainMenuIcons;
////import dev.lookstar.client.gui.mainmenu.data.SocialLinks;
////import net.minecraft.client.Minecraft;
////import net.minecraft.client.gui.GuiGraphics;
////import net.minecraft.client.gui.screens.Screen;
////import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
////import net.minecraft.client.gui.screens.options.OptionsScreen;
////import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
////
////import java.util.ArrayList;
////import java.util.List;
////
////public class MainMenuLayout {
////
////    private static final String MULTIPLAYER_LABEL = "Multiplayer";
////    private static final String SINGLEPLAYER_LABEL = "Singleplayer";
////    private static final String MODS_LABEL = "Mods";
////    private static final String OPTIONS_LABEL = "Options";
////
////    private static final String DISCORD_LABEL = "Discord";
////    private static final String TELEGRAM_LABEL = "Telegram";
////    private static final String YOUTUBE_LABEL = "YouTube";
////    private static final String DONATE_LABEL = "Donate";
////
////    private static final float NAVIGATION_OFFSET_Y = -60.0f;
////    private static final float SOCIAL_BOTTOM_OFFSET = 185.0f;
////    private static final float SOCIAL_LEFT_OFFSET = 430.0f;
////    private static final float SOCIAL_GAP = 30.0f;
////    private static final float MENU_SHIFT_Y = 0.0f;
////    private static final float MENU_SHIFT_X = 0.0f;
////
////    private static final int NAVIGATION_BUTTON_WIDTH = 200;
////    private static final int NAVIGATION_BUTTON_HEIGHT = 26;
////    private static final int BUTTON_GAP = 5;
////    private static final int EXIT_BUTTON_WIDTH = 26;
////    private static final float SOCIAL_BUTTON_SIZE = 22.0f;
////
////    private final boolean modMenuAvailable;
////    private final List<MainMenuButton> navigationButtons = new ArrayList<>();
////    private final List<SocialLinkButton> socialButtons = new ArrayList<>();
////    private final ExitMenuButton exitButton;
////
////    public MainMenuLayout(boolean modMenuAvailable) {
////        this.modMenuAvailable = modMenuAvailable;
////
////        addNavigationButtons();
////        this.exitButton = new ExitMenuButton(EXIT_BUTTON_WIDTH, NAVIGATION_BUTTON_HEIGHT, new ExitGameAction());
////        addSocialButtons();
////    }
////
////    private void addNavigationButtons() {
////        navigationButtons.add(new MainMenuButton(
////                SINGLEPLAYER_LABEL,
////                MainMenuIcons.SINGLEPLAYER,
////                NAVIGATION_BUTTON_WIDTH,
////                NAVIGATION_BUTTON_HEIGHT,
////                new OpenChildScreenAction(SelectWorldScreen::new)
////        ));
////        navigationButtons.add(new MainMenuButton(
////                MULTIPLAYER_LABEL,
////                MainMenuIcons.MULTIPLAYER,
////                NAVIGATION_BUTTON_WIDTH,
////                NAVIGATION_BUTTON_HEIGHT,
////                new OpenChildScreenAction(JoinMultiplayerScreen::new)
////        ));
////        if (modMenuAvailable) {
////            navigationButtons.add(new MainMenuButton(
////                    MODS_LABEL,
////                    MainMenuIcons.MODS,
////                    NAVIGATION_BUTTON_WIDTH,
////                    NAVIGATION_BUTTON_HEIGHT,
////                    new OpenModMenuScreenAction()
////            ));
////        }
////        navigationButtons.add(new MainMenuButton(
////                OPTIONS_LABEL,
////                MainMenuIcons.OPTIONS,
////                NAVIGATION_BUTTON_WIDTH - (EXIT_BUTTON_WIDTH + BUTTON_GAP),
////                NAVIGATION_BUTTON_HEIGHT,
////                new OpenChildScreenAction(parent -> new OptionsScreen(parent, Minecraft.getInstance().options))
////        ));
////    }
////
////    private void addSocialButtons() {
////        socialButtons.add(new SocialLinkButton(
////                DISCORD_LABEL,
////                MainMenuIcons.DISCORD,
////                SOCIAL_BUTTON_SIZE,
////                new OpenLinkAction(SocialLinks.DISCORD)
////        ));
////        socialButtons.add(new SocialLinkButton(
////                TELEGRAM_LABEL,
////                MainMenuIcons.TELEGRAM,
////                SOCIAL_BUTTON_SIZE,
////                new OpenLinkAction(SocialLinks.TELEGRAM)
////        ));
////        socialButtons.add(new SocialLinkButton(
////                YOUTUBE_LABEL,
////                MainMenuIcons.YOUTUBE,
////                SOCIAL_BUTTON_SIZE,
////                new OpenLinkAction(SocialLinks.YOUTUBE)
////        ));
////        socialButtons.add(new SocialLinkButton(
////                DONATE_LABEL,
////                MainMenuIcons.DONATE,
////                SOCIAL_BUTTON_SIZE,
////                new OpenLinkAction(SocialLinks.DONATE)
////        ));
////    }
////
////    private float getFixedMouseX(float mouseX, float fixedSw) {
////        float vanillaWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
////        return mouseX * (fixedSw / vanillaWidth);
////    }
////
////    private float getFixedMouseY(float mouseY, float fixedSh) {
////        float vanillaHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
////        return mouseY * (fixedSh / vanillaHeight);
////    }
////
////    public void render(GuiGraphics context, float sw, float sh, float centerY, int mouseX, int mouseY) {
////        float navigationStartY = centerY + NAVIGATION_OFFSET_Y + MENU_SHIFT_Y;
////        float navigationX = (sw / 2f - NAVIGATION_BUTTON_WIDTH / 2f) + MENU_SHIFT_X;
////
////        int fixedMouseX = (int) getFixedMouseX((float) mouseX, sw);
////        int fixedMouseY = (int) getFixedMouseY((float) mouseY, sh);
////
////        float buttonY = navigationStartY;
////        for (MainMenuButton navigationButton : navigationButtons) {
////            navigationButton.draw(context, navigationX, buttonY, fixedMouseX, fixedMouseY);
////            buttonY += NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP;
////        }
////
////        exitButton.draw(
////                context,
////                navigationX + NAVIGATION_BUTTON_WIDTH - EXIT_BUTTON_WIDTH,
////                getExitButtonY(navigationStartY),
////                fixedMouseX,
////                fixedMouseY
////        );
////
////        float socialY = sh - SOCIAL_BOTTOM_OFFSET + (modMenuAvailable ? 0 : -32);
////        for (int socialIndex = 0; socialIndex < socialButtons.size(); socialIndex++) {
////            SocialLinkButton socialButton = socialButtons.get(socialIndex);
////            float socialX = SOCIAL_LEFT_OFFSET + (socialIndex * SOCIAL_GAP) + MENU_SHIFT_X;
////            socialButton.draw(context, socialX, socialY, fixedMouseX, fixedMouseY);
////        }
////    }
////
////    public boolean mouseClicked(float mouseX, float mouseY, float sw, float sh, float centerY, Screen screen) {
////        float fixedMouseX = getFixedMouseX(mouseX, sw);
////        float fixedMouseY = getFixedMouseY(mouseY, sh);
////
////        float navigationStartY = centerY + NAVIGATION_OFFSET_Y + MENU_SHIFT_Y;
////        float navigationX = (sw / 2f - NAVIGATION_BUTTON_WIDTH / 2f) + MENU_SHIFT_X;
////        float exitButtonX = navigationX + NAVIGATION_BUTTON_WIDTH - EXIT_BUTTON_WIDTH;
////        float exitButtonY = getExitButtonY(navigationStartY);
////
////        if (exitButton.contains(exitButtonX, exitButtonY, fixedMouseX, fixedMouseY)) {
////            exitButton.trigger(screen);
////            return true;
////        }
////
////        float buttonY = navigationStartY;
////        for (MainMenuButton navigationButton : navigationButtons) {
////            if (navigationButton.contains(navigationX, buttonY, fixedMouseX, fixedMouseY)) {
////                navigationButton.trigger(screen);
////                return true;
////            }
////            buttonY += NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP;
////        }
////
////        float socialY = sh - SOCIAL_BOTTOM_OFFSET + (modMenuAvailable ? 0 : -32);
////        for (int socialIndex = 0; socialIndex < socialButtons.size(); socialIndex++) {
////            SocialLinkButton socialButton = socialButtons.get(socialIndex);
////            float socialX = SOCIAL_LEFT_OFFSET + (socialIndex * SOCIAL_GAP) + MENU_SHIFT_X;
////            if (socialButton.contains(socialX, socialY, fixedMouseX, fixedMouseY)) {
////                socialButton.trigger(screen);
////                return true;
////            }
////        }
////
////        return false;
////    }
////
////    private float getExitButtonY(float navigationStartY) {
////        return navigationStartY + (NAVIGATION_BUTTON_HEIGHT + BUTTON_GAP) * (navigationButtons.size() - 1);
////    }
////}
