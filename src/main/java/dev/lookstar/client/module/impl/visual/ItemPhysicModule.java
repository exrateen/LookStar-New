package dev.lookstar.client.module.impl.visual;

import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;

@ModuleMetadata(name = "ItemPhysic", description = "Physics for dropped items", category = ModuleCategory.VISUAL)
public class ItemPhysicModule extends ClientModule {
    private static ItemPhysicModule instance;

    public ItemPhysicModule() {
        instance = this;
    }

    public static ItemPhysicModule getInstance() {
        return ItemPhysicModule.instance;
    }
}
