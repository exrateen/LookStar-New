package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.FogEvent;
import dev.lookstar.client.event.payload.render.MobEffectBlockSkyEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector4f;

import java.awt.*;

@ModuleMetadata(name = "Fog", description = "Controls fog color and distance", category = ModuleCategory.VISUAL)
public class FogModule extends ClientModule {

    public static FogModule INSTANCE;

    public final ColorSetting color = new ColorSetting("Color", new Color(200, 120, 90, 255));
    public final NumberSetting distance = new NumberSetting("Distance", 0.5, 200.0, 200.0);

    public FogModule() {
        INSTANCE = this;
        addSettings(color, distance);
    }

    public Vector4f getFogVectorColor() {
        Color c = color.getColor();
        return new Vector4f(
                c.getRed() / 255f,
                c.getGreen() / 255f,
                c.getBlue() / 255f,
                1f
        );
    }


    public float getFogDistanceValue() {
        return distance.getValue();
    }

    public int getFogPackedColor() {
        Color c = color.getColor();
        return (255 << 24) |
                (c.getRed() << 16) |
                (c.getGreen() << 8) |
                c.getBlue();
    }

    @SubscribeEvent
    public void onFog(FogEvent e) {

        if (!isState()) return;

        var attr = e.getAttribute();

        /*
         * COLOR
         */
        if (attr == EnvironmentAttributes.FOG_COLOR) {
            e.setValue(getFogPackedColor());
            e.cancel();
            return;
        }

        float dist = getFogDistanceValue();

        /*
         * START
         */
        if (attr == EnvironmentAttributes.FOG_START_DISTANCE) {
            e.setValue(dist * 0.25f);
            e.cancel();
            return;
        }

        /*
         * END
         */
        if (attr == EnvironmentAttributes.FOG_END_DISTANCE) {
            e.setValue(dist);
            e.cancel();
        }
    }

    @SubscribeEvent
    public void onMobEffectBlockSky(MobEffectBlockSkyEvent e) {

        if (!isState()) return;

        Entity entity = e.getEntity();

        if (!(entity instanceof LivingEntity livingEntity)) return;

        boolean hasBlindness = livingEntity.hasEffect(MobEffects.BLINDNESS);
        boolean hasDarkness = livingEntity.hasEffect(MobEffects.DARKNESS);

        if (hasBlindness || hasDarkness) {
            e.cancel();
        }
    }
}
