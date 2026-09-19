package dev.lookstar.client.gui.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class WastedScreen extends Screen {
    private static final Identifier WASTED_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/wasred/wasted2.png");

    private static final float FLASH_START = 8.0F;
    private static final float FLASH_END = 14.0F;
    private final float TEXT_START;
    private static final float PB_START = 0.0F;
    private static final float PB_END = 70.0F;
    private static final float BAND_START = 8.0F;
    private static final float BAND_END = 40.0F;
    private static final float BUTTONS_START = 80.0F;
    private static final int BAND_HALF = 35;
    private static final int VIGNETTE_W = 80;

    private int ticksAlive = 0;
    private boolean soundPlayed = false;
    private Button respawnButton;
    private Button titleButton;
    private final boolean hardcore;
    private final float soundVolume;

    public WastedScreen(boolean hardcore, float textureDelay, float soundVolume) {
        super(Component.translatable("deathScreen.title.hardcore"));
        this.hardcore = hardcore;
        this.soundVolume = soundVolume;
        this.TEXT_START = textureDelay * 20.0f;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int btnY = this.height / 2 + 55;
        this.respawnButton = Button.builder(hardcore ? Component.translatable("deathScreen.spectate") : Component.translatable("deathScreen.respawn"), (btn) -> handleRespawn()).bounds(cx - 100, btnY, 200, 20).build();
        this.titleButton = Button.builder(Component.translatable("deathScreen.titleScreen"), (btn) -> handleTitleScreen()).bounds(cx - 100, btnY + 28, 200, 20).build();
        this.respawnButton.setAlpha(0.0F);
        this.titleButton.setAlpha(0.0F);
        this.respawnButton.active = false;
        this.titleButton.active = false;
        this.addRenderableWidget(this.respawnButton);
        this.addRenderableWidget(this.titleButton);
    }

    @Override
    public void tick() {
        ++this.ticksAlive;

        if (!this.soundPlayed && this.ticksAlive == 1) {
            this.soundPlayed = true;
            playWastedSound();
        }

        if ((float) this.ticksAlive >= BUTTONS_START && !this.respawnButton.active) {
            this.respawnButton.active = true;
            this.titleButton.active = true;
        }

        if ((float) this.ticksAlive >= BUTTONS_START) {
            float a = clamp01(((float) this.ticksAlive - BUTTONS_START) / 20.0F);
            this.respawnButton.setAlpha(a);
            this.titleButton.setAlpha(a);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float t = (float) this.ticksAlive + delta;
        int w = this.width;
        int h = this.height;
        int cx = w / 2;
        int cy = h / 2;

        float pb = clamp01((t - PB_START) / (PB_END - PB_START));
        float pbEased = pb < 0.5F ? 2.0F * pb * pb : 1.0F - 2.0F * (1.0F - pb) * (1.0F - pb);
        g.fill(0, 0, w, h, alpha(0, (int) (pbEased * 190.0F)));
        g.fill(0, 0, w, h, alpha(0x908820, (int) (pbEased * 105.0F)));

        drawVignette(g, w, h, clamp01(pb * 1.5F));

        if (t >= BAND_START) {
            float bp = clamp01((t - BAND_START) / (BAND_END - BAND_START));
            float eased = 1.0F - (1.0F - bp) * (1.0F - bp) * (1.0F - bp);
            int half = (int) (eased * BAND_HALF);
            if (half > 0) {
                g.fill(0, cy - half, w, cy + half, 0xFF000000);

                for (int i = 0; i < 8; i++) {
                    float f = 1.0F - (float) i / 8.0F;
                    f *= f;
                    g.fill(0, cy - half - i - 1, w, cy - half - i, alpha(0, (int) (f * 210.0F)));
                    g.fill(0, cy + half + i, w, cy + half + i + 1, alpha(0, (int) (f * 210.0F)));
                }

                if (half >= 6) {
                    for (int y = cy - half + 2; y < cy + half - 2; y += 3) {
                        g.fill(0, y, w, y + 1, 0x08FFFFFF);
                    }
                }
            }
        }

        if (t >= FLASH_START && t < FLASH_END) {
            float fp = (t - FLASH_START) / (FLASH_END - FLASH_START);
            float fa = (1.0F - fp) * (1.0F - fp);
            g.fill(0, 0, w, h, alpha(0xFFFFFF, (int) (fa * 255.0F)));
        }

        if (t >= TEXT_START) {

            int texW = 512;
            int texH = 96;
            float scale = Math.min((float) w * 0.4f / texW, (float) h * 0.2f / texH);
            int drawW = (int) (texW * scale);
            int drawH = (int) (texH * scale);
            int texX = cx - drawW / 2;
            int texY = cy - drawH / 2;

            g.pose().pushMatrix();
            g.pose().translate(texX, texY);
            g.pose().scale(drawW / (float) texW, drawH / (float) texH);
            g.blit(RenderPipelines.GUI_TEXTURED, WASTED_TEXTURE, 0, 0, 0, 0, texW, texH, texW, texH);
            g.pose().popMatrix();
        }

        super.render(g, mouseX, mouseY, delta);
    }

    private void drawVignette(GuiGraphics g, int w, int h, float strength) {
        for (int i = 0; i < 12; i++) {
            float f = 1.0F - (float) i / 12.0F;
            f = f * f * f;
            int a = (int) (f * strength * 220.0F);
            int px = (int) ((float) i / 12.0F * VIGNETTE_W);
            g.fill(0, 0, px + 1, h, a << 24);
            g.fill(w - px - 1, 0, w, h, a << 24);
            g.fill(0, 0, w, px + 1, a << 24);
            g.fill(0, h - px - 1, w, h, a << 24);
        }
    }

    private void playWastedSound() {
        Minecraft mc = Minecraft.getInstance();
        if (soundVolume <= 0) return;
        Identifier id = Identifier.fromNamespaceAndPath("lookstar", "wasted");
        SoundEvent sound = SoundEvent.createVariableRangeEvent(id);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, soundVolume));
    }

    private static int alpha(int rgb, int a) {
        a = Math.max(0, Math.min(255, a));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    private static float clamp01(float v) {
        return v < 0.0F ? 0.0F : Math.min(v, 1.0F);
    }

    private void handleRespawn() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.respawn();
            mc.setScreen(null);
        }
    }

    private void handleTitleScreen() {
        Minecraft mc = Minecraft.getInstance();
        mc.disconnect(new TitleScreen(), true);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
