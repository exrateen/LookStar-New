package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.texture.gif.GifTexture;
import dev.lookstar.client.render.texture.gif.GifTextureStorage;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public class DrawSetting implements RenderGui {

    private final CsGuiManager manager;

    public DrawSetting(CsGuiManager manager) {
        this.manager = manager;
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        if (manager.isExtraSelected()) {
            return;
        }

        float p = manager.getOpenProgress() * (1f - manager.getSettingsProgress());
        if (p <= 0.01f) return;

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

        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.settings.empty.title"), textCenterX - 35f, textStartY, 7.5f, value, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.settings.empty.line1"), textCenterX - 52f, textStartY + 14f, 6f, label, false);
        MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, TranslationManager.translate("lookstar.settings.empty.line2"), textCenterX - 55f, textStartY + 22f, 6f, label, false);
    }
}