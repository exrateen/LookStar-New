package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiLayout;
import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.sound.GuiSoundPlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.joml.Matrix4f;

/**
 * Логотип нового дизайна.
 * Автор exrateen
 */
public class DrawLogo implements RenderGui {


    private static boolean isPlaying = false;
    private static SoundInstance currentSoundInstance = null;
    private static long lastClickTime = 0L;

    private final CsGuiManager manager;

    public DrawLogo(CsGuiManager manager) {
        this.manager = manager;
    }

    private int al(int color) {
        return CsGuiStyle.withAlpha(color, manager.getOpenProgress());
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        float x = CsGuiLayout.x + 5f;
        float y = CsGuiLayout.y + 5f;
        float w = 224f / 2f;
        float h = 60f / 2f;

        GuiRenderer.drawRoundedRect(projection, x, y, w, h, 0f, 0f, 8f, 8f, false, al(CsGuiStyle.COL_DESIGN_BG));
        GuiRenderer.drawOutline(projection, x, y, w, h, 0f, 0f, 8f, 8f, 1.0f, al(CsGuiStyle.COL_DESIGN_OUTLINE), false);

        MsdfTextRenderer.text(context, MsdfTextRenderer.HUDICONSNEW, "h", x + 47f, y + 5f, 20, al(CsGuiStyle.COL_DESIGN_LOGO_ICON), false);

    }


    @Override
    public void mouseClicked(float mouseX, float mouseY, int button) {
        if (button != 0) return; // Только левая кнопка мыши
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastClickTime < 300L) return;
        lastClickTime = currentTime;

        float x = CsGuiLayout.x + 5f;
        float y = CsGuiLayout.y + 5f;

        float btnX = x + 44f;
        float btnY = y + 3f;
        float btnW = 24f;
        float btnH = 24f;

        if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
            Minecraft mc = Minecraft.getInstance();

            if (isPlaying) {
                if (currentSoundInstance != null) {
                    mc.getSoundManager().stop(currentSoundInstance);
                    currentSoundInstance = null;
                }
                isPlaying = false;
            } else {
                double roll = Math.random() * 100.0;

                if (roll < 55.0) {
                    // 55% шанс: ничего не происходит (тишина)
                    return;
                }

                Identifier soundId;
                if (roll < 75.0) {
                    // 1 трек: ровно 20% шанс (от 55 до 75)
                    soundId = Identifier.fromNamespaceAndPath("lookstar", "track_common");
                } else if (roll < 95.0) {
                    // 2 трек: ровно 20% шанс (от 75 до 95)
                    soundId = Identifier.fromNamespaceAndPath("lookstar", "track_rare");
                } else {
                    // 3 трек: ровно 5% шанс (от 95 до 100)
                    soundId = Identifier.fromNamespaceAndPath("lookstar", "track_secret");
                }

                currentSoundInstance = SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(soundId), 1.0f, 25);
                mc.getSoundManager().play(currentSoundInstance);
                isPlaying = true;
            }
        }
    }
}
