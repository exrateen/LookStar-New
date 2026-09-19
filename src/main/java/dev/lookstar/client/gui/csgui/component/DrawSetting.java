package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.texture.gif.GifTexture;
import dev.lookstar.client.render.texture.gif.GifTextureStorage;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public class DrawSetting implements RenderGui {

    private final CsGuiManager manager;

    public DrawSetting(CsGuiManager manager) {
        this.manager = manager;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        // ИЗМЕНЕНИЕ: Если выбрана дополнительная вкладка (Events, Theme, Configs), настройки модуля не отображаем
        if (manager.isExtraSelected()) {
            return;
        }

        float p = manager.getOpenProgress();

        GifTexture settingGif = LookStarClient.getInstance().getGifStorageService().getGif(GifTextureStorage.SETTING_GIF);

        float gifX = CsGuiLayout.x + 380f;
        float gifY = CsGuiLayout.y + 70f;
        float gifW = 200f / 2f;
        float gifH = 200f / 2f;

        if (settingGif != null && settingGif.isLoaded()) {
            settingGif.draw(gifX, gifY, gifW, gifH, p);
        }

        float textCenterX = gifX + (gifW / 2f);
        float textStartY = gifY + gifH + 12f;

        int value = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, p);
        int label = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LABEL, p);

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "Ничего не открыто", textCenterX - 35f, textStartY, 7.5f, value, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "После того как вы откроете модуль", textCenterX - 52f, textStartY + 14f, 6f, label, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "здесь будут отображаться настройки", textCenterX - 55f, textStartY + 22f, 6f, label, false);
    }
}

//package dev.lookstar.client.gui.csgui.component;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.gui.csgui.CsGuiLayout;
//import dev.lookstar.client.gui.csgui.CsGuiManager;
//import dev.lookstar.client.gui.csgui.CsGuiStyle;
//import dev.lookstar.client.gui.csgui.RenderGui;
//import dev.lookstar.client.render.font.MsdfTextRenderer;
//import dev.lookstar.client.render.texture.gif.GifTexture;
//import dev.lookstar.client.render.texture.gif.GifTextureStorage;
//import net.minecraft.client.gui.GuiGraphics;
//import org.joml.Matrix4f;
//
//
//public class DrawSetting implements RenderGui {
//
//    private final CsGuiManager manager;
//
//    public DrawSetting(CsGuiManager manager) {
//        this.manager = manager;
//    }
//
//    @Override
//    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
//        float p = manager.getOpenProgress();
//
//        GifTexture settingGif = LookStarClient.getInstance().getGifStorageService()
//                .getGif(GifTextureStorage.SETTING_GIF);
//
//        float baseX = CsGuiLayout.x + 380f;
//        float baseY = CsGuiLayout.y + 70f;
//        float baseW = 200f / 2f;
//        float baseH = 200f / 2f;
//
//        // TexturePipeline рисует в собственных координатах и не использует
//        // матрицу проекции — зум из центра применяем к гифке вручную
//        float centerX = CsGuiLayout.x + CsGuiLayout.w / 2f;
//        float centerY = CsGuiLayout.y + CsGuiLayout.h / 2f;
//        float gifX = centerX + (baseX - centerX) * p;
//        float gifY = centerY + (baseY - centerY) * p;
//        float gifW = baseW * p;
//        float gifH = baseH * p;
//
//        if (settingGif != null && settingGif.isLoaded()) {
//            settingGif.draw(gifX, gifY, gifW, gifH, p);
//        }
//
//        // текст позиционируется от базовых координат: он рендерится через
//        // MsdfTextRenderer и уже масштабируется матрицей проекции
//        float textCenterX = baseX + (baseW / 2f);
//        float textStartY = baseY + baseH + 12f;
//
//        int value = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_VALUE, p);
//        int label = CsGuiStyle.withAlpha(CsGuiStyle.COL_DESIGN_LABEL, p);
//
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "Ничего не открыто",
//                textCenterX - 35f, textStartY, 7.5f, value, false);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "После того как вы откроете модуль",
//                textCenterX - 52f, textStartY + 14f, 6f, label, false);
//        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, "здесь будут отображаться настройки",
//                textCenterX - 55f, textStartY + 22f, 6f, label, false);
//    }
//}
