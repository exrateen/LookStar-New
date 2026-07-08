package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.item.HeldItemTransformEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;


@ModuleMetadata(name = "ViewModel", description = "Настраивает позицию, поворот и масштаб рук от первого лица", category = ModuleCategory.VISUAL)
public class ViewModelModule extends ClientModule {

    public NumberSetting mainX = new NumberSetting("Main X", -2.0, 0.0, 2.0);
    public NumberSetting mainY = new NumberSetting("Main Y", -2.0, 0.0, 2.0);
    public NumberSetting mainZ = new NumberSetting("Main Z", -2.0, 0.0, 2.0);
    public NumberSetting mainScale = new NumberSetting("Main Scale", 0.2, 1.0, 3.0);

    public NumberSetting offX = new NumberSetting("Off X", -2.0, 0.0, 2.0);
    public NumberSetting offY = new NumberSetting("Off Y", -2.0, 0.0, 2.0);
    public NumberSetting offZ = new NumberSetting("Off Z", -2.0, 0.0, 2.0);
    public NumberSetting offScale = new NumberSetting("Off Scale", 0.2, 1.0, 3.0);


    public ViewModelModule() {
        addSettings(mainX, mainY, mainZ, mainScale, offX, offY, offZ, offScale);
    }

    @SubscribeEvent
    public void onHandOffset(HeldItemTransformEvent e) {
        if (mc.player == null) return;

        PoseStack matrix = e.getMatrices();
        boolean isMain = e.getHand() == InteractionHand.MAIN_HAND;

        if (isMain && e.getStack().getItem() instanceof CrossbowItem) return;

        float scale = isMain ? mainScale.getValue() : offScale.getValue();

        float compensationX = isMain ? (1.0f - scale) * 0.5f : (scale - 1.0f) * 0.5f;
        float compensationY = (1.0f - scale) * 0.5f;
        float compensationZ = (scale - 1.0f) * 0.5f;

        float finalX = (isMain ? mainX.getValue() : offX.getValue()) + compensationX;
        float finalY = (isMain ? mainY.getValue() : offY.getValue()) - compensationY;
        float finalZ = (isMain ? mainZ.getValue() : offZ.getValue()) + compensationZ;

        matrix.translate(finalX, finalY, finalZ);
        matrix.scale(scale, scale, scale);

        e.setScale(scale);
    }
}
