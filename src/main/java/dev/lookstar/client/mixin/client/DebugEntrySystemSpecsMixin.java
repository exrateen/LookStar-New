package dev.lookstar.client.mixin.client;

import dev.lookstar.client.hooks.DebugEntrySystemSpecsHooks;
import net.minecraft.client.gui.components.debug.DebugEntrySystemSpecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(DebugEntrySystemSpecs.class)
public class DebugEntrySystemSpecsMixin {

    @ModifyArg(method = "display", at = @At(value = "INVOKE", target = "Ljava/util/List;of(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/List;"), index = 0)
    private Object lookstar$replaceJavaLine(Object javaLine) {
        return DebugEntrySystemSpecsHooks.display(javaLine);
    }
}
