package dev.lookstar.client.service;

import dev.lookstar.client.module.impl.pvp.TrapCooldownsModule;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class TrapCooldownTracker {
    private static final TrapCooldownTracker INSTANCE = new TrapCooldownTracker();
    private final Minecraft mc = Minecraft.getInstance();

    private final List<Timer> timers = new ArrayList<>();

    private int prevScrap = -1, prevPrismarine = -1, prevChorus = -1, prevKelp = -1;
    private int structureCheckDelay = 0;
    private Direction structureFacing = Direction.SOUTH;
    private boolean rightClicked = false;
    private int countBeforeClick = -1;
    private int clickTimeout = 0;
    private TrapType pendingType = null;
    private boolean pendingPlast = false;
    private boolean pendingVertical = false;
    private Direction pendingFacing = Direction.SOUTH;

    public static TrapCooldownTracker getInstance() {
        return INSTANCE;
    }

    public void handleRightClick() {
        LocalPlayer player = mc.player;
        if (player == null) return;

        if (isHolding(player, Items.PRISMARINE_SHARD)) {
            setupClick(countItem(player, Items.PRISMARINE_SHARD), TrapType.EXPLOSIVE, false);
        } else if (isHolding(player, Items.CHORUS_FRUIT)) {
            setupClick(countItem(player, Items.CHORUS_FRUIT), TrapType.HOLYWORLD, false);
        } else if (isHolding(player, Items.NETHERITE_SCRAP)) {
            setupClick(countItem(player, Items.NETHERITE_SCRAP), null, false);
        } else if (isHolding(player, Items.DRIED_KELP)) {
            setupClick(countItem(player, Items.DRIED_KELP), null, true);
        }
    }

    private void setupClick(int count, TrapType type, boolean isPlast) {
        LocalPlayer player = mc.player;

        this.countBeforeClick = count;
        this.rightClicked = true;
        this.clickTimeout = 10;
        this.pendingType = type;
        this.pendingPlast = isPlast;

        Direction facing = player == null ? Direction.SOUTH : Direction.getApproximateNearest(player.getLookAngle());
        this.pendingFacing = facing;
        this.pendingVertical = isPlast && facing.getAxis() == Direction.Axis.Y;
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
        int kelp = countItem(player, Items.DRIED_KELP);

        if (clickTimeout > 0) {
            if (--clickTimeout == 0) resetClickState();
        }

        if (rightClicked && countBeforeClick >= 0) {

            boolean used = (pendingType == TrapType.EXPLOSIVE && prism < prevPrismarine)
                    || (pendingType == TrapType.HOLYWORLD && chor < prevChorus)
                    || (pendingType == null && !pendingPlast && scrap < prevScrap)
                    || (pendingPlast && kelp < prevKelp);

            if (used) {
                if (pendingPlast) {
                    startCountdown(pendingVertical ? TrapType.PLAST_LONG : TrapType.PLAST_NORMAL, player.blockPosition(), pendingFacing);
                    resetClickState();
                } else if (pendingType != null) {
                    startCountdown(pendingType, findTrapCenter(mc.level, player.blockPosition()), pendingFacing);
                    resetClickState();
                } else {
                    structureCheckDelay = 3;
                    structureFacing = pendingFacing;
                    resetClickState();
                }
            }
        }

        if (structureCheckDelay > 0 && --structureCheckDelay == 0) {
            startCountdown(detectTrap(player, mc.level),
                    findTrapCenter(mc.level, player.blockPosition()),
                    structureFacing);
        }

        prevScrap = scrap;
        prevPrismarine = prism;
        prevChorus = chor;
        prevKelp = kelp;

        long now = System.currentTimeMillis();
        timers.removeIf(t -> now - t.start >= t.type.dur);
    }

    private TrapType detectTrap(LocalPlayer p, Level w) {
        BlockPos pos = p.blockPosition();

        int big = countNetherite(w, pos, 3);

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

    private void startCountdown(TrapType t, BlockPos center, Direction facing) {
        timers.removeIf(timer -> timer.type == t);
        timers.add(new Timer(UUID.randomUUID(), t, System.currentTimeMillis(), center, facing));
    }

    public List<TimerEntry> getActiveTimers() {
        long now = System.currentTimeMillis();

        List<TimerEntry> entries = new ArrayList<>(timers.size());
        for (Timer timer : timers) {
            long elapsed = now - timer.start;
            if (elapsed >= timer.type.dur) continue;

            int rem = (int) Math.ceil((timer.type.dur - elapsed) / 1000.0);
            float progress = Mth.clamp(elapsed / (float) timer.type.dur, 0.0F, 1.0F);

            entries.add(new TimerEntry(timer.id, timer.type, timer.type.format(rem), rem, progress, timer.center, timer.facing));
        }

        entries.sort(Comparator.comparingLong((TimerEntry e) -> -e.startMillis()));
        return List.copyOf(entries);
    }

    public void reset() {
        timers.clear();
        resetClickState();
        prevScrap = prevPrismarine = prevChorus = prevKelp = -1;
        structureCheckDelay = 0;
    }

    private void resetClickState() {
        rightClicked = false;
        countBeforeClick = -1;
        pendingType = null;
        pendingPlast = false;
        pendingVertical = false;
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
        NORMAL(15000, "lookstar.service.cooldown.trap_ft", ChatFormatting.RED, TimerKind.TRAP),
        DRAGON(30000, "lookstar.service.cooldown.dragon_ft", ChatFormatting.LIGHT_PURPLE, TimerKind.TRAP),
        EXPLOSIVE(10000, "lookstar.service.cooldown.explosive_ft", ChatFormatting.BLUE, TimerKind.TRAP),
        HOLYWORLD(10000, "lookstar.service.cooldown.trap_hw", ChatFormatting.DARK_PURPLE, TimerKind.TRAP),
        PLAST_NORMAL(20000, "lookstar.service.cooldown.plast", ChatFormatting.GOLD, TimerKind.PLAST_NORMAL),
        PLAST_LONG(60000, "lookstar.service.cooldown.plast_long", ChatFormatting.GOLD, TimerKind.PLAST_LONG);

        public final long dur;
        final String key;
        public final ChatFormatting bar;
        public final TimerKind kind;

        TrapType(long d, String key, ChatFormatting bar, TimerKind kind) {
            this.dur = d;
            this.key = key;
            this.bar = bar;
            this.kind = kind;
        }

        public String format(int sec) {
            return TranslationManager.format(key, sec);
        }
    }

    public enum TimerKind {
        TRAP,
        PLAST_NORMAL,
        PLAST_LONG
    }

    private record Timer(UUID id, TrapType type, long start, BlockPos center, Direction facing) {
    }

    public record TimerEntry(UUID id, TrapType type, String text, int remSeconds, float progress, BlockPos center, Direction facing) {
        long startMillis() {
            return System.currentTimeMillis() - Math.round((1.0F - progress) * type.dur);
        }
    }

    public static Component buildActionBar(TimerEntry entry, Color color) {
        String text = entry.text();
        String bar = buildBar(entry);

        return Component.literal(text + " ")
                .withStyle(style -> style.withColor(color.getRGB()))
                .append(Component.literal(bar));
    }

    public static String buildBar(TimerEntry entry) {
        int filled = Mth.floor(entry.progress() * 10.0F);
        return "§8▌" + entry.type().bar + "█".repeat(filled) + "§8" + "░".repeat(10 - filled) + "▌";
    }
}
