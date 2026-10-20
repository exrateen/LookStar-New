package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.GammaEvent;
import net.minecraft.client.OptionInstance;
import org.jspecify.annotations.Nullable;

public final class OptionsHooks {

    private static boolean updatingGamma;

    private OptionsHooks() {
    }

    public static void gammaEnd(@Nullable OptionInstance<Double> gamma) {
        if (updatingGamma) {
            return;
        }

        if (gamma == null) {
            return;
        }

        double baseGamma = gamma.get();

        GammaEvent event = new GammaEvent(baseGamma);
        LookStarClient.getInstance().getEventBus().post(event);

        double targetGamma = event.getGammaValue();

        if (baseGamma == targetGamma) {
            return;
        }

        updatingGamma = true;

        gamma.set(targetGamma);

        updatingGamma = false;
    }
}
