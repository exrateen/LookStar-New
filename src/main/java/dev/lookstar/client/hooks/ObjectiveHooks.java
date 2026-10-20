package dev.lookstar.client.hooks;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ScoreboardTitleEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.NonNull;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

public final class ObjectiveHooks {

    private ObjectiveHooks() {
    }

    public static void getDisplayNameEnd(@NonNull Objective objective, @NonNull CallbackInfoReturnable<Component> cir) {
        Scoreboard scoreboard = objective.getScoreboard();

        if (!LookStarClient.isInitialized()) {
            return;
        }

        if (scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR) != objective && scoreboard.getDisplayObjective(DisplaySlot.LIST) != objective) {
            return;
        }

        ScoreboardTitleEvent event = new ScoreboardTitleEvent(cir.getReturnValue());
        LookStarClient.getInstance().getEventBus().post(event);
        cir.setReturnValue(event.getTitle());
    }
}
