package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.ArmorOverlayEvent;
import dev.lookstar.client.event.payload.render.ArmorRenderTypeEvent;
import dev.lookstar.client.event.payload.render.DamageOverlayColorEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;

import java.awt.*;

@ModuleMetadata(name = "HitColor", description = "Меняет цвет вспышки у сущностей при получении урона", category = ModuleCategory.VISUAL)
public class HitColorModule extends ClientModule {

    public ColorSetting color = new ColorSetting("Цвет", new Color(255, 0, 0, 77));
    public BooleanSetting colorArmor = new BooleanSetting("Менять цвет брони", true);

    public HitColorModule() {
        addSettings(color, colorArmor);
    }

    public static int toMcFormat(Color color) {
        return (0xFF - color.getAlpha()) << 24 |
                color.getRed() << 16 |
                color.getGreen() << 8 |
                color.getBlue();
    }

    @SubscribeEvent
    public void onDamageOverlayColor(DamageOverlayColorEvent event) {
        event.setColor(toMcFormat(color.getColor()));
    }

    @SubscribeEvent
    public void onArmorOverlay(ArmorOverlayEvent event) {
        if (colorArmor.isEnabled() && event.isTakingDamage()) {
            event.setOverlay(OverlayTexture.pack(0, 3));
        }
    }

    @SubscribeEvent
    public void onArmorRenderType(ArmorRenderTypeEvent event) {
        if (colorArmor.isEnabled() && event.isTakingDamage()) {
            event.setRenderType(RenderTypes.entityCutoutNoCull(event.getIdentifier()));
        }
    }
}
