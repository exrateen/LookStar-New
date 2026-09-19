package dev.lookstar.client.mixin.common;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.payload.render.ScoreboardTitleEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Автор exrateen
 * Дата создания: 02.07.2026, в 22:26
 */
 
@Mixin(Objective.class)
public class ObjectiveMixin {

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void onGetDisplayName(CallbackInfoReturnable<Component> cir) {
        Objective objective = (Objective) (Object) this;
        Scoreboard scoreboard = objective.getScoreboard();

        if (scoreboard != null) {
            if (scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR) == objective || scoreboard.getDisplayObjective(DisplaySlot.LIST) == objective) {

                ScoreboardTitleEvent event = new ScoreboardTitleEvent(cir.getReturnValue());
                LookStarClient.getInstance().getEventBus().post(event);
                cir.setReturnValue(event.getTitle());
            }
        }
    }
}