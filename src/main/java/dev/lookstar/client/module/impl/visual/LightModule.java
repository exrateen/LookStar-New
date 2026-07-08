package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.LightColorEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

import java.awt.*;

@ModuleMetadata(name = "Light", description = "Меняет оттенок освещения мира", category = ModuleCategory.VISUAL)
public class LightModule extends ClientModule {

    public ColorSetting lightColor = new ColorSetting("Цвет света", new Color(255, 255, 255));
    public NumberSetting intensity = new NumberSetting("насыщенность", 0.0, 0.5, 1.0);


    public LightModule() {
        addSettings(lightColor, intensity);
    }

    @SubscribeEvent
    public void onLightColor(LightColorEvent event) {
        Color c = lightColor.getColor();
        float factor = intensity.getValue();
        int skyColorRGB = event.getSkyColorRgb();

        float r = (float) ARGB.red(skyColorRGB) / 255.0F;
        float g = (float) ARGB.green(skyColorRGB) / 255.0F;
        float b = (float) ARGB.blue(skyColorRGB) / 255.0F;

        r = r * (1.0F - factor) + (c.getRed() / 255.0F) * factor;
        g = g * (1.0F - factor) + (c.getGreen() / 255.0F) * factor;
        b = b * (1.0F - factor) + (c.getBlue() / 255.0F) * factor;

        event.setColor(new Vector3f(r, g, b));
    }
}
