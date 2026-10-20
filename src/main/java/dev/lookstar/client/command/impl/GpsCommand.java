package dev.lookstar.client.command.impl;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.command.api.Command;
import dev.lookstar.client.command.api.CommandInfo;
import dev.lookstar.client.command.api.CommandParameter;
import dev.lookstar.client.module.impl.visual.WaypointModule;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.world.phys.Vec3;

@CommandInfo(name = "gps", description = "Устанавливает точку назначения с названием", syntax = ",gps <name> <x> <y> <z> | ,gps off")
public class GpsCommand extends Command {

    CommandParameter off = new CommandParameter("off",this);

    @Override
    public void execute(String[] args) {

        WaypointModule gps = LookStarClient.getInstance().getModuleRegistry().getModule(WaypointModule.class);

        if (gps == null) {
            error(TranslationManager.translatePresent("lookstar.cmd.gps.module_missing", "Модуль GPS не найден!"));
            return;
        }

        if (args[0].equalsIgnoreCase("off")) {
            gps.targetPos = null;
            gps.targetName = "Target";

            sendMessage(TranslationManager.translatePresent("lookstar.cmd.gps.removed", "GPS точка §cудалена"));
            return;
        }

        if (args.length < 4) {
            error(TranslationManager.translatePresent("lookstar.cmd.gps.args_needed", "Нужно указать: <название> <x> <y> <z>"));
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

            sendMessage(TranslationManager.format("lookstar.cmd.gps.set", name, x, y, z));
            sendMessage(TranslationManager.translatePresent("lookstar.cmd.gps.off_hint", "§eЧтобы выключить, напиши: §f,gps off"));

        } catch (NumberFormatException e) {
            error(TranslationManager.translatePresent("lookstar.cmd.gps.not_number", "Координаты должны быть числами!"));
        }
    }
}