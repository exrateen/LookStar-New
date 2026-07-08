//package dev.lookstar.client.module.impl.utilities;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.render.TextTransformEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.StringSetting;
//
//@ModuleMetadata(name = "NameProtect", description = "Подменяет ваш ник в интерфейсе и рендере", category = ModuleCategory.UTILITIES)
//public class NameProtectModule extends ClientModule {
//
//    public final StringSetting replacement = new StringSetting("Имя", "LookStar");
//
//    public NameProtectModule() {
//        addSettings(replacement);
//    }
//
//    @SubscribeEvent
//    public void onTextTransform(TextTransformEvent event) {
//        if (event.getContext() == TextTransformEvent.Context.EDIT_BOX) {
//            return;
//        }
//
//        String text = event.getText();
//        if (text == null || text.isEmpty()) return;
//
//        String myName = mc.getUser().getName();
//        String replaceTo = replacement.getText();
//
//        event.setText(text.replace(myName, replaceTo));
//    }
//}
