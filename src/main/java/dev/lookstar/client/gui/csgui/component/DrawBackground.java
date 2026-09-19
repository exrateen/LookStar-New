package dev.lookstar.client.gui.csgui.component;

import dev.lookstar.client.gui.csgui.CsGuiManager;
import dev.lookstar.client.gui.csgui.CsGuiStyle;
import dev.lookstar.client.gui.csgui.RenderGui;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class DrawBackground implements RenderGui {

    private static final int CLIENT_COLOR = CsGuiStyle.COL_DESIGN_LOGO_ICON;

    private final CsGuiManager manager;

    public DrawBackground(CsGuiManager manager) {
        this.manager = manager;
    }


    private static final class GuiParticle {
        final float x, y;
        final float maxRadius;
        final float lifeMs;
        final float drift;
        final long born = System.currentTimeMillis();

        GuiParticle(float x, float y) {
            this.x = x;
            this.y = y;
            this.maxRadius = 10F + (float) Math.random() * 7F;
            this.lifeMs = 1400F + (float) Math.random() * 700F;
            this.drift = 4F + (float) Math.random() * 6F;
        }

        float progress() {
            return (System.currentTimeMillis() - born) / lifeMs;
        }
    }

    private final List<GuiParticle> particles = new ArrayList<>();
    private long lastParticle;
    private long particleDelay = 90;

    private void spawnParticle(int screenWidth, int screenHeight) {
        if (System.currentTimeMillis() - lastParticle < particleDelay) return;
        lastParticle = System.currentTimeMillis();
        particleDelay = 70 + (long) (Math.random() * 90);
        if (particles.size() > 60) return;
        particles.add(new GuiParticle((float) (Math.random() * screenWidth), (float) (Math.random() * screenHeight)));
    }

    private static float smoothstep(float edge0, float edge1, float value) {
        float t = Math.max(0F, Math.min(1F, (value - edge0) / (edge1 - edge0)));
        return t * t * (3F - 2F * t);
    }

    private void renderParticles(Matrix4f projection, float globalAnim) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            GuiParticle particle = particles.get(i);
            float t = particle.progress();
            if (t >= 1F) {
                particles.remove(i);
                continue;
            }
            float grow = 1F - (1F - t) * (1F - t) * (1F - t);
            float radius = particle.maxRadius * grow;
            if (radius < 0.4F) continue;
            float fade = smoothstep(0F, 0.18F, t) * (1F - smoothstep(0.45F, 1F, t));
            float alpha = fade * globalAnim * 0.75F;
            if (alpha < 0.004F) continue;
            float thickness = 1.1F + 2.6F * (1F - grow);
            float py = particle.y - particle.drift * grow;
            int color = CsGuiStyle.withAlpha(CLIENT_COLOR, alpha);
            GuiRenderer.drawOutline(projection, particle.x - radius, py - radius, radius * 2, radius * 2, radius, thickness, color, false);
        }
    }

    @Override
    public void render(GuiGraphics context, Matrix4f projection, float mouseX, float mouseY, float delta) {
        // мягкий отдельный прогресс: фон проявляется медленнее окна
        float globalAnim = manager.getBackgroundProgress();
        if (globalAnim <= 0.001f) return;

        int screenWidth = GuiRenderer.getFixedScaledWidth();
        int screenHeight = GuiRenderer.getFixedScaledHeight();

        float shaderMouseX = GuiRenderer.mouseFixedX();
        float shaderMouseY = GuiRenderer.mouseFixedY();

        // Серый фон

        GuiRenderer.drawHalftoneDots(screenWidth, screenHeight, shaderMouseX, shaderMouseY, globalAnim * 0.1F, ColorUtil.getColor(255), 6, 0.7F, 3, 100);

        // Скан линии
        GuiRenderer.drawScanLines(screenWidth, screenHeight, globalAnim * 0.18F, ColorUtil.getColor(255), 4F, 1F, 50F, 3000F, 100F);


        int rayDark = ColorUtil.multDark(CLIENT_COLOR, 0.5F);
        GuiRenderer.drawMenuRays(globalAnim, CsGuiStyle.withAlpha(rayDark, 0.9F * globalAnim), CsGuiStyle.withAlpha(CLIENT_COLOR, 0.9F * globalAnim), 0.1F, 0.08F, 0.26F);

        // Частицы
        spawnParticle(screenWidth, screenHeight);
        renderParticles(projection, globalAnim);

    }

}
