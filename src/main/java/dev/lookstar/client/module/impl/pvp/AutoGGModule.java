package dev.lookstar.client.module.impl.pvp;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.player.PlayerAttackEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


@ModuleMetadata(name = "AutoGG", description = "Автоматически отправляет сообщение после окончания боя", category = ModuleCategory.PVP)
public class AutoGGModule extends ClientModule {

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    public ModeSetting chatMode = new ModeSetting("Chat Mode", "Глобал", "Глобал", "Локал");
    public BooleanSetting deathGg = new BooleanSetting("GG при смерти", true);
    public NumberSetting delay = new NumberSetting("Задержка (ms)", 500, 1000, 3000);
    private int hitsDealt = 0;
    private int hitsTaken = 0;
    private long lastAttackTime = 0;
    private int lastTargetId = -1;
    private boolean ggSent = false;
    private long lastGgTime = 0;

    public AutoGGModule() {
        addSettings(chatMode, deathGg, delay);
    }

    @SubscribeEvent
    public void onAttack(PlayerAttackEvent event) {
        if (event.getStage() != PlayerAttackEvent.Stage.POST) return;

        Entity target = event.getTarget();
        if (target instanceof Player) {
            hitsDealt++;
            lastAttackTime = System.currentTimeMillis();
            lastTargetId = target.getId();
        }
    }

    @SubscribeEvent
    public void onUpdate(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (mc.player == null || mc.level == null) return;

        Player player = mc.player;

        if (player.hurtTime == 9) {
            hitsTaken++;
        }

        if (System.currentTimeMillis() - lastGgTime < 3000) return;

        if (player.isDeadOrDying() || player.getHealth() <= 0) {
            if (deathGg.isEnabled() && !ggSent) {
                ggSent = true;
                sendFinalMessage("gg");
                markGgSent();
            }
            reset();
            return;
        }

        Entity lastTarget = mc.level.getEntity(lastTargetId);

        if (lastTarget instanceof Player targetPlayer) {

            if (targetPlayer.isDeadOrDying() || targetPlayer.getHealth() <= 0) {

                long timeSinceLastHit = System.currentTimeMillis() - lastAttackTime;

                if (timeSinceLastHit < 7000 && !ggSent) {
                    ggSent = true;
                    analyzeAndSend(player);
                    markGgSent();
                }
            }
        }
    }

    private void analyzeAndSend(Player player) {
        String result = predict(hitsDealt, hitsTaken, player.getHealth());
        sendFinalMessage(result);
        reset();
    }

    private void sendFinalMessage(String content) {

        String prefix = chatMode.is("Global") ? "!" : "";
        sendWithDelay(prefix + content);
    }

    private void sendWithDelay(String message) {
        scheduler.schedule(() -> {
            if (mc.player != null && mc.getConnection() != null) {
                mc.player.connection.sendChat(message);
            }
        }, (long) delay.getCurrent(), TimeUnit.MILLISECONDS);
    }

    private String predict(int deals, int takes, float health) {

        double score = (deals * 0.4) + (takes * -0.6) + (health * 0.5) + 0.1;

        if (score > 8.0) return "ez";
        if (score > 3.0) return "gg";
        return "gf";
    }

    private void markGgSent() {
        lastGgTime = System.currentTimeMillis();
    }

    private void reset() {
        hitsDealt = 0;
        hitsTaken = 0;
        lastAttackTime = 0;
        lastTargetId = -1;
        ggSent = false;
    }

    @Override
    public void onDisable() {
        reset();
        super.onDisable();
    }
}

