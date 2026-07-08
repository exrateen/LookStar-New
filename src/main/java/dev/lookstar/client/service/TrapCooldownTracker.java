package dev.lookstar.client.service;

import dev.lookstar.client.module.impl.pvp.TrapCooldownsModule;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.awt.*;
import java.util.Locale;

public class TrapCooldownTracker {
    private static final TrapCooldownTracker INSTANCE = new TrapCooldownTracker();
    private final Minecraft mc = Minecraft.getInstance();

    private TrapCountdown activeCountdown;
    private BlockPos activeTrapCenter;
    private int prevScrap = -1, prevPrismarine = -1, prevChorus = -1;
    private int structureCheckDelay = 0;
    private boolean rightClicked = false;
    private int countBeforeClick = -1;
    private int clickTimeout = 0;
    private TrapType pendingType = null;

    public static TrapCooldownTracker getInstance() {
        return INSTANCE;
    }

    public void handleRightClick() {
        LocalPlayer player = mc.player;
        if (player == null) return;


        if (isHolding(player, Items.PRISMARINE_SHARD)) {
            setupClick(countItem(player, Items.PRISMARINE_SHARD), TrapType.EXPLOSIVE);
        } else if (isHolding(player, Items.CHORUS_FRUIT)) {
            setupClick(countItem(player, Items.CHORUS_FRUIT), TrapType.HOLYWORLD);
        } else if (isHolding(player, Items.NETHERITE_SCRAP)) {
            setupClick(countItem(player, Items.NETHERITE_SCRAP), null);
        }
    }

    private void setupClick(int count, TrapType type) {
        this.countBeforeClick = count;
        this.rightClicked = true;
        this.clickTimeout = 10;
        this.pendingType = type;
    }

    public void clientTick(TrapCooldownsModule module) {
        if (module == null || !module.isState()) {
            reset();
            return;
        }

        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        int scrap = countItem(player, Items.NETHERITE_SCRAP);
        int prism = countItem(player, Items.PRISMARINE_SHARD);
        int chor = countItem(player, Items.CHORUS_FRUIT);

        if (clickTimeout > 0) {
            if (--clickTimeout == 0) resetClickState();
        }

        if (rightClicked && countBeforeClick >= 0) {

            boolean used = (pendingType == TrapType.EXPLOSIVE && prism < prevPrismarine) ||
                    (pendingType == TrapType.HOLYWORLD && chor < prevChorus) ||
                    (pendingType == null && scrap < prevScrap);

            if (used) {
                if (pendingType != null) startCountdown(pendingType, findTrapCenter(mc.level, player.blockPosition()));
                else structureCheckDelay = 3;
                resetClickState();
            }
        }

        if (structureCheckDelay > 0 && --structureCheckDelay == 0) {
            startCountdown(detectTrap(player, mc.level), findTrapCenter(mc.level, player.blockPosition()));
        }

        prevScrap = scrap;
        prevPrismarine = prism;
        prevChorus = chor;

        if (activeCountdown != null) {
            boolean isAllowed = switch (activeCountdown.type) {
                case NORMAL -> module.ftNormal.isEnabled();
                case DRAGON -> module.ftDragon.isEnabled();
                case EXPLOSIVE -> module.ftExplosive.isEnabled();
                case HOLYWORLD -> module.hwTrap.isEnabled();
            };

            if (isAllowed && module.displayMode.is("ActionBar")) {
                sendActionBar(player, module.barColor.getColor());
            }

            if (activeCountdown.isFinished()) {
                activeCountdown = null;
                activeTrapCenter = null;
            }
        }
    }

    private void sendActionBar(LocalPlayer player, Color color) {
        String text = activeCountdown.type.format(activeCountdown.getRemSeconds());
        String bar = buildBar(activeCountdown.getProgress());
        player.displayClientMessage(Component.literal(text + " ")
                .withStyle(style -> style.withColor(color.getRGB()))
                .append(Component.literal(bar)), true);
    }

    private String buildBar(float progress) {
        int filled = Mth.floor(progress * 10.0F);

        ChatFormatting colorCode = switch (activeCountdown.type) {
            case DRAGON -> ChatFormatting.LIGHT_PURPLE;
            case EXPLOSIVE -> ChatFormatting.BLUE;
            case HOLYWORLD -> ChatFormatting.DARK_PURPLE;
            default -> ChatFormatting.RED;
        };

        return "§8▌" + colorCode + "█".repeat(filled) +
                "§8" + "░".repeat(10 - filled) +
                "▌";
    }

    private TrapType detectTrap(LocalPlayer p, Level w) {
        BlockPos pos = p.blockPosition();

        int small = countNetherite(w, pos, 1); // 3x3
        int big = countNetherite(w, pos, 3);   // 7x7

        if (big == 0) return TrapType.NORMAL;

        if (big >= 12) {
            return TrapType.DRAGON;
        }

        return TrapType.NORMAL;
    }

    private int countNetherite(Level w, BlockPos pos, int r) {
        int count = 0;

        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-r, -r, -r), pos.offset(r, r, r))) {
            if (w.getBlockState(check).is(Blocks.NETHERITE_BLOCK)) {
                count++;
            }
        }

        return count;
    }

    private BlockPos findTrapCenter(Level w, BlockPos pos) {
        long count = 0;
        long sumX = 0;
        long sumY = 0;
        long sumZ = 0;

        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-3, -3, -3), pos.offset(3, 3, 3))) {
            if (w.getBlockState(check).is(Blocks.NETHERITE_BLOCK)) {
                sumX += check.getX();
                sumY += check.getY();
                sumZ += check.getZ();
                count++;
            }
        }

        if (count == 0) {
            return pos;
        }

        int centerX = (int) Math.round((double) sumX / count);
        int centerY = (int) Math.round((double) sumY / count);
        int centerZ = (int) Math.round((double) sumZ / count);

        return new BlockPos(centerX, centerY, centerZ);
    }

    private void startCountdown(TrapType t, BlockPos center) {
        activeCountdown = new TrapCountdown(t);
        activeTrapCenter = center;
    }

    public boolean hasActiveCountdown() {
        return activeCountdown != null;
    }

    public TrapType getActiveTrapType() {
        return activeCountdown == null ? null : activeCountdown.type;
    }

    public int getRemSeconds() {
        return activeCountdown == null ? 0 : activeCountdown.getRemSeconds();
    }

    public float getProgress() {
        return activeCountdown == null ? 0f : activeCountdown.getProgress();
    }

    public String getActiveCountdownText() {
        if (activeCountdown == null) return "";
        return String.format(Locale.ROOT, "%dс", activeCountdown.getRemSeconds());
    }

    public BlockPos getActiveTrapCenter() {
        return activeTrapCenter;
    }

    public void reset() {
        activeCountdown = null;
        activeTrapCenter = null;
        resetClickState();
        prevScrap = prevPrismarine = prevChorus = -1;
    }

    private void resetClickState() {
        rightClicked = false;
        countBeforeClick = -1;
        pendingType = null;
    }

    private boolean isHolding(LocalPlayer p, net.minecraft.world.item.Item item) {
        return p.getMainHandItem().is(item) || p.getOffhandItem().is(item);
    }

    private int countItem(LocalPlayer p, net.minecraft.world.item.Item item) {
        int total = 0;

        for (ItemStack stack : p.getInventory().getNonEquipmentItems()) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }

        ItemStack offhandStack = p.getInventory().getItem(40);
        if (offhandStack.is(item)) {
            total += offhandStack.getCount();
        }
        return total;
    }

    public enum TrapType {
        NORMAL(15000, "§a▶ §7Трапка (FT): §f%dс"),
        DRAGON(30000, "§d▶ §7Драконья (FT): §f%dс"),
        EXPLOSIVE(10000, "§9▶ §7Взрывная (FT): §f%dс"),
        HOLYWORLD(10000, "§5▶ §7Трапка (HW): §f%dс");

        final long dur;
        final String msg;

        TrapType(long d, String m) {
            this.dur = d;
            this.msg = m;
        }

        public String format(int sec) {
            return String.format(Locale.ROOT, msg, sec);
        }
    }

    private static class TrapCountdown {
        final TrapType type;
        final long start = System.currentTimeMillis();

        TrapCountdown(TrapType t) {
            this.type = t;
        }

        boolean isFinished() {
            return System.currentTimeMillis() - start >= type.dur;
        }

        float getProgress() {
            return Math.min(1f, (float) (System.currentTimeMillis() - start) / type.dur);
        }

        int getRemSeconds() {
            return (int) Math.ceil((type.dur - (System.currentTimeMillis() - start)) / 1000.0);
        }
    }
}
