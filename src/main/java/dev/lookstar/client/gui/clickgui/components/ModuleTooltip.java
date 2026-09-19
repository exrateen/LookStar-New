package dev.lookstar.client.gui.clickgui.components;

import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.render.font.MsdfTextRenderer;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import static dev.lookstar.client.gui.clickgui.ClickGuiStyle.*;

public class ModuleTooltip {
    private final Animation anim = new Animation(300, Easing.CUBIC_OUT);
    private ClientModule target;
    private float screenCenterX, y;

    public void updateHover(ClientModule module) {
        if (module == target) return;
        target = module;
        if (module != null) {
            anim.reset();
            anim.start();
        } else {
            anim.reverse();
        }
    }

    public void updatePosition(float screenCenterX, float y) {
        this.screenCenterX = screenCenterX;
        this.y = y;
    }

    public void draw(GuiGraphics context, Matrix4f matrix) {
        double alpha = anim.getOutput();
        if (alpha <= 0.01 || target == null) return;

        String desc = target.getDesc();
        if (desc == null || desc.isEmpty()) return;

        float tw = MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, desc, 7f);
        float dw = Math.max(tw + 24, 80);
        float dh = 20;
        float x = screenCenterX - dw / 2f;

        int a = (int) (255 * alpha);
        int bg = (COLOR_BG_PANEL & 0xFFFFFF) | (Math.min(255, a) << 24);
        int border = (COLOR_OUTLINE & 0xFFFFFF) | (Math.min(255, a) << 24);
        int tc = (TEXT_DIM & 0xFFFFFF) | (Math.min(255, a) << 24);

        GuiRenderer.drawRoundedRect(matrix, x, y, dw, dh, 6, bg, false);
        GuiRenderer.drawOutline(matrix, x, y, dw, dh, 6, 1f, border, false);

        long elapsed = System.currentTimeMillis() - anim.getStartTime();
        long textElapsed = anim.isReversed() ? elapsed : elapsed - 150;
        if (textElapsed > 0) {
            float charDelay = 15f;
            float cx = x + 12;
            for (int i = 0; i < desc.length(); i++) {
                float t = Math.max(0, Math.min(1, (textElapsed - i * charDelay) / 50f));
                float charAlpha = t;
                float offsetY = (1f - t) * -8f;
                int ca = (tc & 0xFFFFFF) | (Math.min(255, (int) (a * charAlpha)) << 24);
                char c = desc.charAt(i);
                String cs = String.valueOf(c);
                MsdfTextRenderer.text(context, MsdfTextRenderer.ROUNDBOLD, cs, cx, y + 6 + offsetY, 7f, ca, false);
                cx += MsdfTextRenderer.width(MsdfTextRenderer.ROUNDBOLD, cs, 7f);
            }
        }
    }

    public ClientModule getTarget() {
        return target;
    }
}
