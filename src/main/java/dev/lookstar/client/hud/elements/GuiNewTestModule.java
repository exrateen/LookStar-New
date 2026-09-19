//package dev.lookstar.client.hud.elements;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.render.gui.GuiRenderer;
//import dev.lookstar.client.render.texture.gif.GifTexture;
//import dev.lookstar.client.render.texture.gif.GifTextureStorage;
//import net.minecraft.client.gui.GuiGraphics;
//
//import java.awt.*;
//
///**
// * Автор exrateen
// * Дата создания: 24.08.2026, в 22:17
// */
//
//@ModuleMetadata(name = "GuiNewTest", description = "ТЕСТ", category = ModuleCategory.HUD)
//public class GuiNewTestModule extends ClientModule {
//
//    private final int COLOR_BG = new Color(19, 17, 17, 255).getRGB();
//    private final int COLOR_OUTLINE = new Color(38, 33, 33, 255).getRGB();
//    private final int COLOR_SIDEBAR_BG = new Color(19, 17, 31, 255).getRGB();
//
//    private final int COLOR_LABEL = new Color(164, 164, 164, 255).getRGB();
//    private final int COLOR_VALUE = new Color(224, 224, 224, 224).getRGB();
//    private final int COLOR_LOGO_ICON = new Color(132, 123, 217, 255).getRGB();
//    private final int COLOR_LOGO_TEXT = new Color(200, 195, 200, 255).getRGB();
//
//    int x = 220;
//    int y = 100;
//    boolean hui = false;
//
//    @SubscribeEvent
//    public void onRender(HudRenderEvent event) {
//        GuiGraphics graphics = event.getContext();
//
//        drawBackground(graphics);
//        drawSidebarCategory(graphics);
//        drawLogo(graphics);
//        drawSearch(graphics);
//        drawUserInfo(graphics);
//        drawPanelSetting(graphics);
//        drawModule(graphics);
//        drawCategory(graphics);
//        drawSetting(graphics);
//    }
//
//    private void drawBackground(GuiGraphics graphics) {
//        GuiRenderer.drawRoundedRect(graphics, x, y, (float) 1013 / 2, (float) 602 / 2, (float) 23 / 2, COLOR_BG, hui);
//        GuiRenderer.drawOutline(graphics, x, y, (float) 1013 / 2, (float) 602 / 2, (float) 23 / 2, 1.0f, COLOR_OUTLINE, hui);
//    }
//
//    private void drawSidebarCategory(GuiGraphics graphics) {
//        GuiRenderer.drawRoundedRect(graphics, x, y, (float) 245 / 2, (float) 602 / 2, (float) 23 / 2, 0, 0, (float) 23 / 2, hui, COLOR_SIDEBAR_BG);
//        GuiRenderer.drawOutline(graphics, x, y, (float) 245 / 2, (float) 602 / 2, (float) 23 / 2, 0, 0, (float) 23 / 2, 1.0f, COLOR_OUTLINE, hui);
//    }
//
//    private void drawCategory(GuiGraphics graphics) {
//        GuiRenderer.drawRoundedRect(graphics, x + 5, y + 71.5f, (float) 224 / 2, (float) 380 / 2, (float) 23 / 2, COLOR_BG, hui);
//        GuiRenderer.drawOutline(graphics, x + 5, y + 71.5f, (float) 224 / 2, (float) 380 / 2, (float) 23 / 2, 1.0f, COLOR_OUTLINE, hui);
//
//        ModuleCategory[] categories = ModuleCategory.values();
//
//        float startY = y + 83f;
//        float spacingY = 22f;
//
//        float[] iconXOffsets = {
//                15f, // VISUAL
//                15f, // UTILITIES
//                15f, // HUD
//                15f, // PVP
//                15f  // CLIENT
//        };
//
//        float[] textXOffsets = {
//                45f, // VISUAL
//                53f, // UTILITIES
//                51f, // HUD
//                51f, // PVP
//                46f  // CLIENT
//        };
//
//        for (int i = 0; i < categories.length; i++) {
//            ModuleCategory category = categories[i];
//            float currentY = startY + (i * spacingY);
//
//            float iconX = x + iconXOffsets[i];
//            float textX = x + textXOffsets[i];
//
//            MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, category.getIcon(), iconX, currentY, 10, COLOR_LABEL, hui);
//            MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, category.getName(), textX, currentY, 10, COLOR_VALUE, hui);
//
//        }
//            GuiRenderer.drawRoundedRect(graphics, x + 5, y + 95.5f * 2, (float) 224 / 2, 1, 0, COLOR_OUTLINE, hui);
//
//
//
//            String[][] extraItems = {
//                    { "S", "Events" },
//                    { "P", "Theme" },
//                    { "C", "Configs" }
//            };
//
//            float extraStartY = startY + (categories.length * spacingY) + 3f;
//            float extraSpacingY = 22f;
//
//            float[] extraTextXOffsets = {
//                    45f, // для "Events"
//                    45f, // для "Theme"
//                    43f  // для "Configs"
//            };
//
//            for (int extraI = 0; extraI < extraItems.length; extraI++) {
//                float extraCurrentY = extraStartY + (extraI * extraSpacingY);
//
//                float extraIconX = x + 15f;
//                float extraTextX = x + extraTextXOffsets[extraI];
//
//                String icon = extraItems[extraI][0];
//                String name = extraItems[extraI][1];
//
//                MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, icon, extraIconX, extraCurrentY, 10, COLOR_LABEL, hui);
//                MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, name, extraTextX, extraCurrentY, 10, COLOR_VALUE, hui);
//        }
//    }
////    private void drawCategory(GuiGraphics graphics) {
////        GuiRenderer.drawRoundedRect(graphics, x + 5, y + 71.5f, (float) 224 / 2, (float) 380 / 2, (float) 23 / 2, COLOR_BG, hui);
////        GuiRenderer.drawOutline(graphics, x + 5, y + 71.5f, (float) 224 / 2, (float) 380 / 2, (float) 23 / 2, 1.0f, COLOR_OUTLINE, hui);
////    }
//
//    private void drawLogo(GuiGraphics graphics) {
//        GuiRenderer.drawRoundedRect(graphics, x + 5, y + 5, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, COLOR_BG, hui);
//        GuiRenderer.drawOutline(graphics, x + 5, y + 5, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, 1.0f, COLOR_OUTLINE, hui);
//
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.HUDICONSNEW, "h", x + 12, y + 10, 20, COLOR_LOGO_ICON, hui);
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, "LookStar", x + 37, y + 10, 15, COLOR_LOGO_TEXT, hui);
//    }
//
//    private void drawSearch(GuiGraphics graphics) {
//        GuiRenderer.drawRoundedRect(graphics, x + 5, y + 38, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, COLOR_BG, hui);
//        GuiRenderer.drawOutline(graphics, x + 5, y + 38, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, 1.0f, COLOR_OUTLINE, hui);
//
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.HUDICONS, "S", x + 13, y + 46, 13, COLOR_LABEL, hui);
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, "Search modules", x + 36, y + 48, 7.5f, COLOR_LOGO_TEXT, hui);
//    }
//
//    private void drawUserInfo(GuiGraphics graphics) {
//        GuiRenderer.drawRoundedRect(graphics, x + 5, y + 265, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, COLOR_BG, hui);
//        GuiRenderer.drawOutline(graphics, x + 5, y + 265, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, 1.0f, COLOR_OUTLINE, hui);
//
//
//        GuiRenderer.drawRoundedRect(graphics, x + 9, y + 269, (float) 45 / 2, (float) 45 / 2, 11, COLOR_BG, hui);
//        GuiRenderer.drawOutline(graphics, x + 9, y + 269, (float) 45 / 2, (float) 45 / 2, 11, 1.0f, COLOR_OUTLINE, hui);
//
//        drawTwoPartText(graphics, "Developer: ", "exrateen", x + 35, y + 273, COLOR_LABEL, COLOR_VALUE);
//        drawTwoPartText(graphics, "Build: ", "24.08.2026", x + 35, y + 279, COLOR_LABEL, COLOR_VALUE);
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, "H", x + 50 * 2, y + 275, 6.5f, COLOR_LOGO_TEXT, hui);
//
//    }
//
//    private void drawPanelSetting(GuiGraphics graphics) {
//        GuiRenderer.drawRoundedRect(graphics, x + 350, y,1, (float) 602 / 2,0, COLOR_OUTLINE, hui);
//
//    }
//
//    private void drawSetting(GuiGraphics graphics) {
//        GifTexture settingGif = ls.getGifStorageService().getGif(GifTextureStorage.SETTING_GIF);
//
//        float offsetX = 380f; // Смещение по X относительно главного окна (x)
//        float offsetY = 70f;  // Смещение по Y относительно главного окна (y)
//        float gifWidth  = (float) 200 / 2; // 100 пикселей
//        float gifHeight = (float) 200 / 2; // 100 пикселей
//
//        float gifX = x + offsetX;
//        float gifY = y + offsetY;
//
//        if (settingGif != null && settingGif.isLoaded()) {
//            settingGif.draw(gifX, gifY, gifWidth, gifHeight, 1.0f);
//        }
//
//        float textCenterX = gifX + (gifWidth / 2f);
//        float textStartY = gifY + gifHeight + 12f; // Сразу под гифкой с отступом в 12 пикселей
//
//        String line1 = "Ничего не открыто";
//        String line2 = "После того как вы откроете модуль";
//        String line3 = "здесь будут отображаться настройки";
//
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, line1, textCenterX - 35f, textStartY, 7.5f, COLOR_VALUE, hui);
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, line2, textCenterX - 52f, textStartY + 14f, 6f, COLOR_LABEL, hui);
//        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, line3, textCenterX - 55f, textStartY + 22f, 6f, COLOR_LABEL, hui);
//    }
////    private void drawSetting(GuiGraphics graphics) {
////        if (settingGif == null) {
////            try {
////                Identifier gifLocation = Identifier.fromNamespaceAndPath(LookStarClient.MOD_ID, "textures/gif/m.gif");
////                var resourceOptional = Minecraft.getInstance().getResourceManager().getResource(gifLocation);
////                if (resourceOptional.isPresent()) {
////                    InputStream inputStream = resourceOptional.get().open();
////                    settingGif = new GifTexture(inputStream);
////                } else {
////                    LookStarClient.LOGGER.error("Gif resource not found: {}", gifLocation);
////                }
////            } catch (Exception e) {
////                LookStarClient.LOGGER.error("Failed to load setting gif texture", e);
////            }
////        }
////
////        float offsetX = 380f; // Смещение по X относительно главного окна (x)
////        float offsetY = 70f;  // Смещение по Y относительно главного окна (y)
////        float gifWidth  = (float) 200 / 2; // 100 пикселей
////        float gifHeight = (float) 200 / 2; // 100 пикселей
////
////        float gifX = x + offsetX;
////        float gifY = y + offsetY;
////
////        if (settingGif != null && settingGif.isLoaded()) {
////            settingGif.draw(gifX, gifY, gifWidth, gifHeight, 1.0f);
////        }
////
////
////        float textCenterX = gifX + (gifWidth / 2f);
////        float textStartY = gifY + gifHeight + 12f; // Сразу под гифкой с отступом в 12 пикселей
////
////        String line1 = "Ничего не открыто";
////        String line2 = "После того как вы откроете модуль";
////        String line3 = "здесь будут отображаться настройки";
////
////        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, line1, textCenterX - 35f, textStartY, 7.5f, COLOR_VALUE, hui);
////        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, line2, textCenterX - 52f, textStartY + 14f, 6f, COLOR_LABEL, hui);
////        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, line3, textCenterX - 55f, textStartY + 22f, 6f, COLOR_LABEL, hui);
////    }
//
//    private void drawModule(GuiGraphics graphics) {
//    }
//
//    private void drawTwoPartText(GuiGraphics graphics, String prefix, String value, float textX, float textY, int prefixColor, int valueColor) {
//        String fullText = prefix + value;
//        int[] colors = new int[fullText.length()];
//
//        for (int i = 0; i < fullText.length(); i++) {
//            colors[i] = (i < prefix.length()) ? prefixColor : valueColor;
//        }
//
//        MsdfTextRenderer.textColored(graphics, MsdfTextRenderer.ROUNDBOLD, fullText, textX, textY, 6, hui, colors);
//    }
//}
//
////package dev.lookstar.client.hud.elements;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.render.HudRenderEvent;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.render.font.MsdfTextRenderer;
////import dev.lookstar.client.render.gui.GuiRenderer;
////import net.minecraft.client.gui.GuiGraphics;
////
////import java.awt.*;
////
/////**
//// * Автор exrateen
//// * Дата создания: 24.08.2026, в 22:17
//// */
////
////@ModuleMetadata(name = "GuiNewTest",description = "ТЕСТ", category = ModuleCategory.HUD)
////public class GuiNewTestModule extends ClientModule {
////
////    int colorbg = new Color(19,17,17,255).getRGB();
////    int coloroutline = new Color(164, 164, 164, 255).getRGB();
////
////
////    int color = new Color(164, 164, 164, 255).getRGB();
////    int colorName = new Color(224, 224, 224, 224).getRGB();
////    int x = 220;
////    int y = 100;
////    boolean hui = false;
////
////    @SubscribeEvent
////    public void onRender(HudRenderEvent event) {
////        GuiGraphics graphics = event.getContext();
////
////        drawBackground(graphics);
////        drawSidebarCategory(graphics);
////        drawLogo(graphics);
////        drawUserInfo(graphics);
////    }
////
////    private void drawBackground(GuiGraphics graphics) {
////        GuiRenderer.drawRoundedRect(graphics, x,y, (float) 1013 / 2, (float) 602 / 2, (float) 23 / 2, new Color(19,17,17,255).getRGB(),false);
////        GuiRenderer.drawOutline(graphics, x,y, (float) 1013 / 2, (float) 602 / 2, (float) 23 / 2, 1.0f,new Color(38,33,33,255).getRGB(),false);
////    }
////
////    private void drawSidebarCategory(GuiGraphics graphics) {
////        GuiRenderer.drawRoundedRect(graphics, x,y, (float) 245 / 2, (float) 602 / 2, (float) 23 / 2,0,0, (float) 23 / 2, false, new Color(19,17,31,255).getRGB());
////        GuiRenderer.drawOutline(graphics, x,y, (float) 245 / 2, (float) 602 / 2, (float) 23 / 2,0,0, (float) 23 / 2, 1.0f,new Color(38,33,33,255).getRGB(),false);
////    }
////
////    private void drawLogo(GuiGraphics graphics) {
////        GuiRenderer.drawRoundedRect(graphics, x + 5,y + 5, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, new Color(19,17,17,255).getRGB(),false);
////        GuiRenderer.drawOutline(graphics, x + 5,y + 5, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, 1.0f,new Color(38,33,33,255).getRGB(),false);
////        MsdfTextRenderer.text(graphics, MsdfTextRenderer.HUDICONSNEW, "h" , x + 10,y + 10, 20, new Color(132,123,217,255).getRGB(), false);
////        MsdfTextRenderer.text(graphics, MsdfTextRenderer.ROUNDBOLD, "LookStar" , x + 35,y + 11, 15, new Color(200,195,200,255).getRGB(), false);
////    }
////
////    private void drawUserInfo(GuiGraphics graphics) {
////        GuiRenderer.drawRoundedRect(graphics, x + 5,y + 265, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, new Color(19,17,17,255).getRGB(),false);
////        GuiRenderer.drawOutline(graphics, x + 5,y + 265, (float) 224 / 2, (float) 60 / 2, (float) 23 / 2, 1.0f,new Color(38,33,33,255).getRGB(),false);
////
////        drawTwoPartText(graphics, "Developer: ", "exrateen", x + 35, y + 275, color, colorName);
////        drawTwoPartText(graphics, "Build: ", "24.08.2026", x + 35,y + 280, color, colorName);
////
////    }
////    private void drawTwoPartText(GuiGraphics graphics, String prefix, String value, float x, float y, int prefixColor, int valueColor) {
////        String fullText = prefix + value;
////        int[] colors = new int[fullText.length()];
////
////        for (int i = 0; i < fullText.length(); i++) {
////            colors[i] = (i < prefix.length()) ? prefixColor : valueColor;
////        }
////
////        MsdfTextRenderer.textColored(graphics, MsdfTextRenderer.ROUNDBOLD, fullText, x, y, 5, false, colors);
////    }
////}
