package dev.lookstar.client.module.impl.utilities;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.render.world.WorldRenderQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.awt.*;


@ModuleMetadata(name = "BurHelper", description = "Рендер радиуса буров с углублением от игрока", category = ModuleCategory.UTILITIES)
public class BurHelperModule extends ClientModule {

    public final ColorSetting megaBulldozerColor = new ColorSetting("Цвет Мега-Бульдозер", new Color(255, 85, 85));
    public final ColorSetting bulldozer2Color = new ColorSetting("Цвет Бульдозер II", new Color(0, 170, 255));
    public final ColorSetting bulldozer1Color = new ColorSetting("Цвет Бульдозер I", new Color(0, 255, 0));

    public BurHelperModule() {
        addSettings(megaBulldozerColor, bulldozer2Color, bulldozer1Color);
    }

    @SubscribeEvent
    public void onRender(WorldRenderEvent e) {
        if (mc.player == null || mc.level == null) return;

        if (!(mc.hitResult instanceof BlockHitResult hit)) return;

        if (mc.level.getBlockState(hit.getBlockPos()).isAir()) return;

        ItemStack stack = mc.player.getMainHandItem();
        if (stack.isEmpty()) return;

        BlockPos pos = hit.getBlockPos();
        Direction face = hit.getDirection();
        String itemData = getStackData(stack);

        AABB box = null;
        int color = 0x55FFFFFF;

        if (itemData.contains("Мега-Бульдозер")) {
            box = createShiftedBox(pos, face, 9, 9, 9, -8);
            color = (megaBulldozerColor.getColor().getRGB() & 0x00FFFFFF) | (0x55 << 24);
        } else if (itemData.contains("Бульдозер II")) {
            box = createShiftedBox(pos, face, 3, 3, 2, -1);
            color = (bulldozer2Color.getColor().getRGB() & 0x00FFFFFF) | (0x55 << 24);
        } else if (itemData.contains("Бульдозер I")) {
            box = createShiftedBox(pos, face, 3, 3, 1, -1);
            color = (bulldozer1Color.getColor().getRGB() & 0x00FFFFFF) | (0x55 << 24);
        }
           else if (itemData.contains("Бур I")) {
            box = createShiftedBox(pos, face, 3, 3, 1, -1);
            color = (bulldozer1Color.getColor().getRGB() & 0x00FFFFFF) | (0x55 << 24);
        } else if (itemData.contains("Бур II")) {
            box = createShiftedBox(pos, face, 3, 3, 2, -1);
            color = (bulldozer2Color.getColor().getRGB() & 0x00FFFFFF) | (0x55 << 24);
        } else if (itemData.contains("Мега-Бур I")) {
            box = createShiftedBox(pos, face, 5, 5, 2, -1);
            color = (megaBulldozerColor.getColor().getRGB() & 0x00FFFFFF) | (0x55 << 24);
        }

        if (box != null) {
            WorldRenderQueue.drawBox(box, color, 2f, true, true, false);
        }
    }

    private AABB createShiftedBox(BlockPos pos, Direction face, int w, int h, int d, int shift) {
        double innerOffset = 0.00;
        int hw = (w - 1) / 2;
        int hh = (h - 1) / 2;

        double cx = pos.getX() + 0.5 + (face.getStepX() * (shift + (double) (d - 1) / 2));
        double cy = pos.getY() + 0.5 + (face.getStepY() * (shift + (double) (d - 1) / 2));
        double cz = pos.getZ() + 0.5 + (face.getStepZ() * (shift + (double) (d - 1) / 2));

        double x1, x2, y1, y2, z1, z2;

        if (face.getAxis() == Direction.Axis.Y) {
            y1 = cy - (double) d / 2;
            y2 = cy + (double) d / 2;
            x1 = pos.getX() - hw;
            x2 = pos.getX() + hw + 1;
            z1 = pos.getZ() - hw;
            z2 = pos.getZ() + hw + 1;
        } else if (face.getAxis() == Direction.Axis.Z) {
            z1 = cz - (double) d / 2;
            z2 = cz + (double) d / 2;
            x1 = pos.getX() - hw;
            x2 = pos.getX() + hw + 1;
            y1 = pos.getY() - hh;
            y2 = pos.getY() + hh + 1;
        } else {
            x1 = cx - (double) d / 2;
            x2 = cx + (double) d / 2;
            y1 = pos.getY() - hh;
            y2 = pos.getY() + hh + 1;
            z1 = pos.getZ() - hw;
            z2 = pos.getZ() + hw + 1;
        }

        return new AABB(x1 + innerOffset, y1 + innerOffset, z1 + innerOffset, x2 - innerOffset, y2 - innerOffset, z2 - innerOffset);
    }

    private String getStackData(ItemStack stack) {
        StringBuilder text = new StringBuilder(stack.getHoverName().getString());
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null) lore.lines().forEach(line -> text.append(" ").append(line.getString()));
        return text.toString();
    }
}