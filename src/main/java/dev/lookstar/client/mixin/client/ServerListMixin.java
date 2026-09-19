package dev.lookstar.client.mixin.client;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

 
@Mixin(ServerList.class)
public abstract class ServerListMixin {

    @Unique
    private static final String DARKTIME_NAME = "§x§3§D§5§E§2§8T§x§4§1§6§9§3§5e§x§4§4§7§3§4§2s§x§4§8§7§E§4§Ft §x§4§F§9§3§6§AS§x§5§3§9§D§7§7e§x§5§7§A§8§8§4r§x§5§A§B§2§9§1v§x§5§E§B§D§9§Ee§x§6§1§C§7§A§Br §x§6§9§D§C§C§6R§x§6§C§E§7§D§3G§x§7§0§F§1§E§0B";
    @Unique
    private static final String DARKTIME_IP = "нет";

    @Final
    @Shadow
    private List<ServerData> serverList;

    @Inject(method = "load", at = @At("TAIL"))
    private void onLoad(CallbackInfo ci) {
        boolean exists = serverList.stream().anyMatch(s -> s.ip.equals(DARKTIME_IP));
        if (!exists) {
            ServerData server = new ServerData(DARKTIME_NAME, DARKTIME_IP, ServerData.Type.OTHER);
            serverList.addFirst(server);
        }
    }

    @Inject(method = "remove", at = @At("HEAD"), cancellable = true)
    private void onRemove(ServerData serverData, CallbackInfo ci) {
        if (serverData.ip.equals(DARKTIME_IP)) {
            ci.cancel();
        }
    }
}
