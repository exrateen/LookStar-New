package dev.lookstar.client.gui.mainmenu;

import dev.lookstar.client.gui.mainmenu.components.DateTimeRenderer;
import dev.lookstar.client.gui.mainmenu.layout.MainMenuLayout;
import dev.lookstar.client.gui.mainmenu.service.SystemDateTimeProvider;
import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.impl.client.MainMenuModule;
import dev.lookstar.client.render.gui.GuiRenderer;
import dev.lookstar.client.render.pipeline.MainMenuBackgroundPipeline;
import dev.lookstar.client.render.pipeline.MenuBackgroundPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.NonNull;

public class MainMenuScreen extends Screen {

    private final DateTimeRenderer dateTimeRenderer;
    private final MainMenuLayout layoutManager;

    public MainMenuScreen() {
        super(Component.literal("Main Menu"));

        boolean isModMenuLoaded = FabricLoader.getInstance().isModLoaded("modmenu");

        this.dateTimeRenderer = new DateTimeRenderer(new SystemDateTimeProvider());
        this.layoutManager = new MainMenuLayout(isModMenuLoaded);
    }

    @Override
    public void render(@NonNull GuiGraphics context, int mouseX, int mouseY, float partialTicks) {
        float sw = GuiRenderer.getFixedScaledWidth();
        float sh = GuiRenderer.getFixedScaledHeight();
        float centerY = sh / 2f;

        MainMenuModule mod = LookStarClient.getInstance().getModuleRegistry().getModule(MainMenuModule.class);
        if (mod != null && mod.isState() && mod.background.is("New")) {
            int accent = mod.accentColor.getColor().getRGB();
            int c1 = mod.baseColor1.getColor().getRGB();
            int c2 = mod.baseColor2.getColor().getRGB();
            float spd = mod.speed.getValue();
            float alp = mod.alpha.getValue();
            MenuBackgroundPipeline.draw(GuiRenderer.currentProjection(), sw, sh, spd, accent, alp, c1, c2);
        } else {
            MainMenuBackgroundPipeline.draw(GuiRenderer.currentProjection(), sw, sh);
        }

        dateTimeRenderer.render(context, sw, centerY);
        layoutManager.render(context, sw, sh, centerY, mouseX, mouseY);

        GuiRenderer.renderOverrides(context);
    }

    @Override
    public void renderBackground(@NonNull GuiGraphics context, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void renderPanorama(@NonNull GuiGraphics context, float partialTick) {
    }

    @Override
    public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean bl) {
        float x = (float) event.x();
        float y = (float) event.y();

        float sw = GuiRenderer.getFixedScaledWidth();
        float sh = GuiRenderer.getFixedScaledHeight();
        float centerY = sh / 2f;

        if (layoutManager.mouseClicked(x, y, sw, sh, centerY, this)) {
            playClickSound();
            return true;
        }

        return super.mouseClicked(event, bl);
    }

    private void playClickSound() {
        Minecraft mc = Minecraft.getInstance();
        Identifier id = Identifier.fromNamespaceAndPath("lookstar", "main_menu_click");
        SoundEvent sound = SoundEvent.createVariableRangeEvent(id);
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0F, 1.0F));
    }
}
