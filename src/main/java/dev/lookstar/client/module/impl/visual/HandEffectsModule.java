package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.HandGlowEvent;
import dev.lookstar.client.util.color.ColorUtil;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.hand.HandGlowRenderer;
import dev.lookstar.client.render.hand.HandsFlameRenderer;

import java.awt.Color;

@ModuleMetadata(name = "HandEffects", description = "Эффекты на руках", category = ModuleCategory.VISUAL)
public class HandEffectsModule extends ClientModule {

    // --- Effect selector ---
    public ModeSetting effect = new ModeSetting("Effect", "Glow", "Glow", "Flame");

    // --- Glow settings ---
    public ModeSetting mode = new ModeSetting("Тип", "Glow", "Glow", "Smoke", "Stripes", "Snow", "Solid", "Chroma", "Glass", "Network", "Blend", "Balatro");
    public NumberSetting intensity = new NumberSetting("Сила", 0.01, 0.55, 2.0);

    // Glow sub
    public NumberSetting radius = new NumberSetting("Радиус", 18.0, 1.0, 60.0);
    public NumberSetting fillMode = new NumberSetting("Заливка", 0.0, 1.0, 1.0);
    public NumberSetting dispersion = new NumberSetting("Размах", 1.0, 3.0, 20.0);

    public NumberSetting stripesSpeed = new NumberSetting("Скорость", 0.0, 0.5, 2.0);
    public NumberSetting stripesWidth = new NumberSetting("Ширина", 0.01, 0.02, 0.5);

    public NumberSetting snowSpeed = new NumberSetting("Скорость", 0.0, 1.0, 3.0);

    public NumberSetting chromaSpeed = new NumberSetting("Скорость", 0.0, 0.5, 3.0);
    public NumberSetting chromaSaturation = new NumberSetting("Насыщенность", 0.0, 1.0, 2.0);

    public NumberSetting glassBlur = new NumberSetting("Размытие", 0.5, 2.0, 5.0);
    public NumberSetting glassRefraction = new NumberSetting("Рефракция", 0.0, 1.0, 3.0);
    public BooleanSetting glassChromatic = new BooleanSetting("Хроматизм", true);
    public BooleanSetting glassDistortion = new BooleanSetting("Искажение", true);

    public BooleanSetting networkShowBase = new BooleanSetting("Основа", true);

    public NumberSetting blendMode = new NumberSetting("Режим", 0.0, 0.0, 5.0);
    public NumberSetting blendIntensity = new NumberSetting("Интенсивность", 0.0, 0.5, 1.0);
    public NumberSetting shader1Strength = new NumberSetting("Шейдер 1", 0.0, 1.0, 1.0);
    public NumberSetting shader2Strength = new NumberSetting("Шейдер 2", 0.0, 1.0, 1.0);

    public ColorSetting balatroColor3 = new ColorSetting("Цвет 3", new Color(255, 100, 100, 255));
    public NumberSetting balatroContrast = new NumberSetting("Контраст", 0.0, 0.3, 1.0);
    public NumberSetting balatroLighting = new NumberSetting("Освещение", 0.0, 0.5, 1.0);

    public ColorSetting customColor = new ColorSetting("Цвет 1", new Color(100, 100, 255, 255));
    public ColorSetting customColor2 = new ColorSetting("Цвет 2", new Color(255, 255, 255, 255));

    // --- Flame settings ---
    public BooleanSetting onlyItems = new BooleanSetting("Only Items", false);
    public ModeSetting colorMode = new ModeSetting("Color Mode", "Item", "Item", "Custom", "Rainbow");
    public ColorSetting color = new ColorSetting("Color", new Color(255, 255, 255, 230));
    public NumberSetting strength = new NumberSetting("Strength", 0.0, 0.85, 2.0);
    public NumberSetting riseSpeed = new NumberSetting("Rise Speed", 0.0, 0.0, 2.0);
    public NumberSetting wobble = new NumberSetting("Wobble", 0.0, 0.65, 2.0);
    public NumberSetting length = new NumberSetting("Length", 0.1, 0.95, 2.5);
    public NumberSetting brightness = new NumberSetting("Brightness", 0.0, 0.9, 2.0);

    public HandEffectsModule() {
        addSettings(effect, mode, intensity,
                radius, fillMode, dispersion,
                stripesSpeed, stripesWidth,
                snowSpeed,
                chromaSpeed, chromaSaturation,
                glassBlur, glassRefraction, glassChromatic, glassDistortion,
                networkShowBase,
                blendMode, blendIntensity, shader1Strength, shader2Strength,
                balatroColor3, balatroContrast, balatroLighting,
                customColor, customColor2,
                onlyItems, colorMode, color, strength, riseSpeed, wobble, length, brightness);

        // --- Glow visibility ---
        mode.setVisible(() -> effect.is("Glow"));
        intensity.setVisible(() -> effect.is("Glow"));

        radius.setVisible(() -> effect.is("Glow") && mode.is("Glow"));
        fillMode.setVisible(() -> effect.is("Glow") && mode.is("Glow"));
        dispersion.setVisible(() -> effect.is("Glow") && mode.is("Glow"));

        stripesSpeed.setVisible(() -> effect.is("Glow") && mode.is("Stripes"));
        stripesWidth.setVisible(() -> effect.is("Glow") && mode.is("Stripes"));

        snowSpeed.setVisible(() -> effect.is("Glow") && mode.is("Snow"));

        chromaSpeed.setVisible(() -> effect.is("Glow") && mode.is("Chroma"));
        chromaSaturation.setVisible(() -> effect.is("Glow") && mode.is("Chroma"));

        glassBlur.setVisible(() -> effect.is("Glow") && mode.is("Glass"));
        glassRefraction.setVisible(() -> effect.is("Glow") && mode.is("Glass"));
        glassChromatic.setVisible(() -> effect.is("Glow") && mode.is("Glass"));
        glassDistortion.setVisible(() -> effect.is("Glow") && mode.is("Glass"));

        networkShowBase.setVisible(() -> effect.is("Glow") && mode.is("Network"));

        blendMode.setVisible(() -> effect.is("Glow") && mode.is("Blend"));
        blendIntensity.setVisible(() -> effect.is("Glow") && mode.is("Blend"));
        shader1Strength.setVisible(() -> effect.is("Glow") && mode.is("Blend"));
        shader2Strength.setVisible(() -> effect.is("Glow") && mode.is("Blend"));

        balatroColor3.setVisible(() -> effect.is("Glow") && mode.is("Balatro"));
        balatroContrast.setVisible(() -> effect.is("Glow") && mode.is("Balatro"));
        balatroLighting.setVisible(() -> effect.is("Glow") && mode.is("Balatro"));

        customColor.setVisible(() -> effect.is("Glow") && !mode.is("Chroma") && !mode.is("Glass") && !mode.is("Blend"));
        customColor2.setVisible(() -> effect.is("Glow") && (mode.is("Stripes") || mode.is("Solid") || mode.is("Balatro")));

        // --- Flame visibility ---
        onlyItems.setVisible(() -> effect.is("Flame"));
        colorMode.setVisible(() -> effect.is("Flame"));
        strength.setVisible(() -> effect.is("Flame"));
        riseSpeed.setVisible(() -> effect.is("Flame"));
        wobble.setVisible(() -> effect.is("Flame"));
        length.setVisible(() -> effect.is("Flame"));
        brightness.setVisible(() -> effect.is("Flame"));
        color.setVisible(() -> effect.is("Flame") && colorMode.is("Custom"));
    }

    @Override
    public void onEnable() {
        super.onEnable();
        if (effect.is("Flame")) {
            HandsFlameRenderer.setFlameEnabled(true);
            syncFlame();
        } else {
            HandsFlameRenderer.setFlameEnabled(false);
        }
    }

    @Override
    public void onDisable() {
        super.onDisable();
        HandsFlameRenderer.setFlameEnabled(false);
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent e) {
        if (!isState()) return;

        if (effect.is("Flame")) {
            HandsFlameRenderer.setFlameEnabled(true);
            syncFlame();
        } else {
            HandsFlameRenderer.setFlameEnabled(false);
        }
    }

    @SubscribeEvent
    public void onHandGlow(HandGlowEvent event) {
        if (!isState()) return;
        if (!effect.is("Glow")) return;

        switch (event.getStage()) {
            case PRE_CAPTURE -> HandGlowRenderer.preHandCapture();
            case POST_CAPTURE -> HandGlowRenderer.postHandCapture();
            case RENDER -> {
                if (!HandGlowRenderer.needsPost()) return;

                int rgb1 = customColor.getColor().getRGB();
                int rgb2 = customColor2.getColor().getRGB();

                float r1 = ColorUtil.redf(rgb1);
                float g1 = ColorUtil.greenf(rgb1);
                float b1 = ColorUtil.bluef(rgb1);

                float r2 = ColorUtil.redf(rgb2);
                float g2 = ColorUtil.greenf(rgb2);
                float b2 = ColorUtil.bluef(rgb2);

                int rgb3 = balatroColor3.getColor().getRGB();
                float r3 = ColorUtil.redf(rgb3);
                float g3 = ColorUtil.greenf(rgb3);
                float b3 = ColorUtil.bluef(rgb3);

                String modeName = mode.getCurrentMode();
                int modeIdx;
                float p1, p2;

                switch (modeName) {
                    case "Smoke":
                        modeIdx = 1; p1 = 0; p2 = 0;
                        break;
                    case "Stripes":
                        modeIdx = 2; p1 = stripesSpeed.getValue(); p2 = stripesWidth.getValue();
                        break;
                    case "Snow":
                        modeIdx = 3; p1 = snowSpeed.getValue(); p2 = 0;
                        break;
                    case "Solid":
                        modeIdx = 4; p1 = 0; p2 = 0;
                        break;
                    case "Chroma":
                        modeIdx = 5; p1 = chromaSpeed.getValue(); p2 = chromaSaturation.getValue();
                        break;
                    case "Glass":
                        modeIdx = 6; p1 = glassBlur.getValue(); p2 = glassRefraction.getValue();
                        break;
                    case "Network":
                        modeIdx = 7; p1 = networkShowBase.isEnabled() ? 1f : 0f; p2 = 0;
                        break;
                    case "Blend":
                        modeIdx = 8;
                        p1 = shader1Strength.getValue();
                        p2 = shader2Strength.getValue();
                        break;
                    case "Balatro":
                        modeIdx = 9; p1 = balatroContrast.getValue(); p2 = balatroLighting.getValue();
                        break;
                    default:
                        modeIdx = 0; p1 = fillMode.getValue(); p2 = dispersion.getValue();
                        break;
                }

                float extra1 = 0f, extra2 = 0f;
                if (modeName.equals("Glass")) {
                    extra1 = glassChromatic.isEnabled() ? 1f : 0f;
                    extra2 = glassDistortion.isEnabled() ? 1f : 0f;
                } else if (modeName.equals("Blend")) {
                    extra1 = blendMode.getValue();
                    extra2 = blendIntensity.getValue();
                }

                HandGlowRenderer.setColor3(r3, g3, b3);
                HandGlowRenderer.postHandsRender(
                        intensity.getValue(),
                        radius.getValue(),
                        p1, p2,
                        r1, g1, b1,
                        r2, g2, b2,
                        modeIdx,
                        extra1,
                        extra2
                );
            }
        }
    }

    private void syncFlame() {
        int colorModeId = colorMode.is("Item") ? 0 : 1;
        HandsFlameRenderer.configure(
                strength.getValue(),
                riseSpeed.getValue(),
                wobble.getValue(),
                length.getValue(),
                brightness.getValue(),
                colorModeId,
                resolveColor(),
                onlyItems.isEnabled()
        );
    }

    private int resolveColor() {
        if (colorMode.is("Custom")) {
            return color.getColor().getRGB();
        }
        if (colorMode.is("Rainbow")) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000.0F;
            return ColorUtil.withAlpha(Color.HSBtoRGB(hue, 0.72F, 1F), 230);
        }
        return color.getColor().getRGB();
    }
}