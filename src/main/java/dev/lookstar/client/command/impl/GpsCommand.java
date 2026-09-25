package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.module.impl.visual.WaypointModule;
import net.minecraft.world.phys.Vec3;

@CommandInfo(name = "gps", description = "Устанавливает точку назначения с названием", syntax = ",gps <name> <x> <y> <z> | ,gps off")
public class GpsCommand extends Command {

    CommandParameter off = new CommandParameter("off",this);

    @Override
    public void execute(String[] args) {

        WaypointModule gps = LookStarClient.getInstance().getModuleRegistry().getModule(WaypointModule.class);

        if (gps == null) {
            error("Модуль GPS не найден!");
            return;
        }

        if (args[0].equalsIgnoreCase("off")) {
            gps.targetPos = null;
            gps.targetName = "Target";

            sendMessage("GPS точка §cудалена");
            return;
        }

        if (args.length < 4) {
            error("Нужно указать: <название> <x> <y> <z>");
            return;
        }

        try {
            String name = args[0];

            double x = Double.parseDouble(args[1]);
            double y = Double.parseDouble(args[2]);
            double z = Double.parseDouble(args[3]);

            gps.targetName = name;
            gps.targetPos = new Vec3(x, y, z);

            if (!gps.isState()) {
                gps.setState(true);
            }

            sendMessage(String.format("GPS [§b%s§f] установлен на: §b%.1f %.1f %.1f", name, x, y, z));
            sendMessage("§eЧтобы выключить, напиши: §f,gps off");

        } catch (NumberFormatException e) {
            error("Координаты должны быть числами!");
        }
    }
}