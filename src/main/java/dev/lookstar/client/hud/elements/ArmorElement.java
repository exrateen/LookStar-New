package dev.lookstar.client.hud.elements;

import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
import dev.lookstar.client.event.payload.render.HudRenderEvent;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.hud.core.HudElement;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@ModuleMetadata(name = "ArmorHUD", description = "Отображает состояние брони", category = ModuleCategory.HUD)
public class ArmorElement extends HudElement {

    private static final Identifier HOTBAR_SPRITE = Identifier.withDefaultNamespace("hud/hotbar");

    private static final Identifier WARNING_TEXTURE = Identifier.fromNamespaceAndPath("lookstar", "textures/warn.png");

    private static final SoundEvent ARMOR_BREAKING_SOUND = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("lookstar", "armor_breaking"));

    private static final int SIZE = 22;
    private static final int STEP = 20;
    private static final int WARNING_SIZE = 8;

    private static final EquipmentSlot[] SLOT_IDS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final List<ItemStack> lastStacks = new ArrayList<>(Collections.nCopies(SLOT_IDS.length, ItemStack.EMPTY));

    public ModeSetting orientation = new ModeSetting("Ориентация", "Горизонтальная", "Горизонтальная", "Вертикальная");
    public ModeSetting displayMode = new ModeSetting("Режим", "Всегда", "Всегда", "Если есть", "Не пустые", "Поврежденные");
    public BooleanSetting showWarning = new BooleanSetting("Предупреждение", true);
    public BooleanSetting playSound = new BooleanSetting("Звук поломки", true);
    public BooleanSetting reversed = new BooleanSetting("Инвертировать", false);

    public NumberSetting minPercent = new NumberSetting("Мин. Процент", 20, 1, 100);

    public ArmorElement() {
        super(100f, 100f, 82f, 22f);
        addSettings(orientation, displayMode, showWarning, playSound, reversed, minPercent);
    }

    @SubscribeEvent
    public void onHudRender(HudRenderEvent event) {
        if (mc.player == null) return;

        GuiGraphics g = event.getContext();
        updateDrag(g);

        List<ItemStack> armor = getArmorItems(mc.player);
        if (armor.isEmpty()) return;

        if (reversed.isEnabled()) {
            armor = new ArrayList<>(armor);
            Collections.reverse(armor);
        }

        boolean horizontal = orientation.is("Горизонтальная");
        int count = armor.size();

        int textureWidth = SIZE + ((count - 1) * STEP);

        float w = horizontal ? textureWidth : SIZE;
        float h = horizontal ? SIZE : textureWidth;
        drag.setWidth(w);
        drag.setHeight(h);

        int x0 = (int) drag.getX();
        int y0 = (int) drag.getY();

        g.pose().pushMatrix();
        g.pose().translate(x0, y0);

        if (!horizontal) {
            g.pose().rotate(Mth.HALF_PI).translate(0, -SIZE);
        }

        g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, 0, 0, textureWidth - 3, SIZE);
        if (count > 1) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 182 - 3, 0, textureWidth - 3, 0, 3, SIZE);
        }

        g.pose().popMatrix();

        for (int i = 0; i < count; i++) {
            ItemStack stack = armor.get(i);

            int x = x0 + (horizontal ? i * STEP : 0);
            int y = y0 + (horizontal ? 0 : i * STEP);

            if (!stack.isEmpty()) {
                g.renderItem(stack, x + 3, y + 3);
                g.renderItemDecorations(mc.font, stack, x + 3, y + 3);
            }

            if (showWarning.isEnabled() && shouldShowWarning(stack)) {
                int yy = y;

                if (mc.level != null) {
                    yy += mc.level.random.nextInt(1);
                }

                int warnX = (SIZE - WARNING_SIZE) / 2;
                g.blit(RenderPipelines.GUI_TEXTURED, WARNING_TEXTURE, x + warnX, yy + 1, 0, 0, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE, WARNING_SIZE);
            }
        }
    }

    @SubscribeEvent
    public void onTick(LocalPlayerTickEvent event) {
        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
        if (mc.player == null || !playSound.isEnabled()) return;

        if (shouldPlayBreakSound(mc.player)) {
            mc.player.makeSound(ARMOR_BREAKING_SOUND);
        }
    }

    private List<ItemStack> getArmorItems(Player player) {
        List<ItemStack> items = new ArrayList<>();

        for (EquipmentSlot slot : SLOT_IDS) {
            items.add(player.getItemBySlot(slot));
        }

        return switch (displayMode.getCurrentMode()) {
            case "Если есть" -> items.stream().allMatch(ItemStack::isEmpty) ? Collections.emptyList() : items;
            case "Не пустые" -> items.stream().filter(s -> !s.isEmpty()).toList();
            case "Поврежденные" -> items.stream().filter(this::shouldShowWarning).toList();
            default -> items;
        };
    }

    private boolean shouldPlayBreakSound(Player player) {
        boolean play = false;

        for (int i = 0; i < SLOT_IDS.length; i++) {
            ItemStack current = player.getItemBySlot(SLOT_IDS[i]);
            ItemStack last = lastStacks.set(i, current.copy());

            if (!last.isEmpty()
                    && !current.isEmpty()
                    && last.getDamageValue() != current.getDamageValue()
                    && shouldShowWarning(current)) {
                play = true;
            }
        }
        return play;
    }

    private boolean shouldShowWarning(ItemStack stack) {
        if (stack.isEmpty() || !stack.isDamageableItem()) return false;

        int dmg = stack.getDamageValue();
        int max = stack.getMaxDamage();

        double percent = 1.0 - ((double) dmg / max);

        return percent * 100 <= minPercent.getCurrent();
    }

    @Override
    public void onDisable() {
        Collections.fill(lastStacks, ItemStack.EMPTY);
        super.onDisable();
    }
}

//package dev.lookstar.client.module.impl.hud;
//
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.player.LocalPlayerTickEvent;
//import dev.lookstar.client.event.payload.render.HudRenderEvent;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.client.renderer.RenderPipelines;
//import net.minecraft.resources.Identifier;
//import net.minecraft.sounds.SoundEvent;
//import net.minecraft.util.Mth;
//import net.minecraft.world.entity.EquipmentSlot;
//import net.minecraft.world.entity.player.Player;
//import net.minecraft.world.item.ItemStack;
//
//import java.util.ArrayList;
//import java.util.Collections;
//import java.util.List;
//
//@ModuleMetadata(name = "ArmorHUD", description = "Отображает состояние брони", category = ModuleCategory.HUD)
//public class ArmorHudModule extends HudElement {
//
//    private static final Identifier HOTBAR_SPRITE = Identifier.withDefaultNamespace("hud/hotbar");
//
//    private static final Identifier WARNING_TEXTURE =
//            Identifier.fromNamespaceAndPath("lookstar", "textures/warn.png");
//
//    private static final SoundEvent ARMOR_BREAKING_SOUND =
//            SoundEvent.createVariableRangeEvent(
//                    Identifier.fromNamespaceAndPath("lookstar", "armor_breaking")
//            );
//
//    private static final int SIZE = 22;
//    private static final int STEP = 20;
//    private static final int WARNING_SIZE = 8;
//
//    private static final EquipmentSlot[] SLOT_IDS =
//            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
//
//    private final List<ItemStack> lastStacks =
//            new ArrayList<>(Collections.nCopies(SLOT_IDS.length, ItemStack.EMPTY));
//
//    public ModeSetting orientation =
//            new ModeSetting("Ориентация", "Горизонтальная", "Горизонтальная", "Вертикальная");
//
//    public ModeSetting displayMode =
//            new ModeSetting("Режим", "Всегда", "Всегда", "Если есть", "Не пустые", "Поврежденные");
//
//    public BooleanSetting showWarning = new BooleanSetting("Предупреждение", true);
//    public BooleanSetting playSound = new BooleanSetting("Звук поломки", true);
//    public BooleanSetting reversed = new BooleanSetting("Инвертировать", false);
//
//    public NumberSetting minPercent = new NumberSetting("Мин. Процент", 20, 1, 100);
//
//    public ArmorHudModule() {
//        super(100f, 100f, 82f, 22f);
//        addSettings(orientation, displayMode, showWarning, playSound, reversed, minPercent);
//    }
//
//    @SubscribeEvent
//    public void onHudRender(HudRenderEvent event) {
//        if (mc.player == null) return;
//
//        GuiGraphics g = event.getContext();
//        updateDrag(g);
//
//        List<ItemStack> armor = getArmorItems(mc.player);
//        if (armor.isEmpty()) return;
//
//        if (reversed.isEnabled()) {
//            armor = new ArrayList<>(armor);
//            Collections.reverse(armor);
//        }
//
//        boolean horizontal = orientation.is("Горизонтальная");
//        int count = armor.size();
//
//        int textureWidth = SIZE + ((count - 1) * STEP);
//
//        float w = horizontal ? textureWidth : SIZE;
//        float h = horizontal ? SIZE : textureWidth;
//        drag.setWidth(w);
//        drag.setHeight(h);
//
//        int x0 = (int) drag.getX();
//        int y0 = (int) drag.getY();
//
//        g.pose().pushMatrix();
//        g.pose().translate(x0, y0);
//
//        if (!horizontal) {
//            g.pose().rotate(Mth.HALF_PI).translate(0, -SIZE);
//        }
//
//        g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 0, 0, 0, 0, textureWidth - 3, SIZE);
//        if (count > 1) {
//            g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_SPRITE, 182, 22, 182 - 3, 0, textureWidth - 3, 0, 3, SIZE);
//        }
//
//        g.pose().popMatrix();
//
//        for (int i = 0; i < count; i++) {
//            ItemStack stack = armor.get(i);
//
//            int x = x0 + (horizontal ? i * STEP : 0);
//            int y = y0 + (horizontal ? 0 : i * STEP);
//
//            if (!stack.isEmpty()) {
//                g.renderItem(stack, x + 3, y + 3);
//                g.renderItemDecorations(mc.font, stack, x + 3, y + 3);
//            }
//
//            if (showWarning.isEnabled() && shouldShowWarning(stack)) {
//                int yy = y;
//
//                yy += mc.level.random.nextInt(1) - 1 / 2;
//
//                int warnX = (SIZE - WARNING_SIZE) / 2;
//                g.blit(RenderPipelines.GUI_TEXTURED,
//                        WARNING_TEXTURE,
//                        x + warnX,
//                        yy + 1,
//                        0, 0,
//                        WARNING_SIZE, WARNING_SIZE,
//                        WARNING_SIZE, WARNING_SIZE);
//            }
//        }
//    }
//
//    @SubscribeEvent
//    public void onTick(LocalPlayerTickEvent event) {
//        if (event.getStage() != LocalPlayerTickEvent.Stage.PRE) return;
//        if (mc.player == null || !playSound.isEnabled()) return;
//
//        if (shouldPlayBreakSound(mc.player)) {
//            mc.player.makeSound(ARMOR_BREAKING_SOUND);
//        }
//    }
//
//    private List<ItemStack> getArmorItems(Player player) {
//        List<ItemStack> items = new ArrayList<>();
//
//        for (EquipmentSlot slot : SLOT_IDS) {
//            items.add(player.getItemBySlot(slot));
//        }
//
//        return switch (displayMode.getCurrentMode()) {
//            case "Если есть" -> items.stream().allMatch(ItemStack::isEmpty) ? Collections.emptyList() : items;
//            case "Не пустые" -> items.stream().filter(s -> !s.isEmpty()).toList();
//            case "Поврежденные" -> items.stream().filter(this::shouldShowWarning).toList();
//            default -> items;
//        };
//    }
//
//    private boolean shouldPlayBreakSound(Player player) {
//        boolean play = false;
//
//        for (int i = 0; i < SLOT_IDS.length; i++) {
//            ItemStack current = player.getItemBySlot(SLOT_IDS[i]);
//            ItemStack last = lastStacks.set(i, current.copy());
//
//            if (!last.isEmpty()
//                    && !current.isEmpty()
//                    && last.getDamageValue() != current.getDamageValue()
//                    && shouldShowWarning(current)) {
//                play = true;
//            }
//        }
//        return play;
//    }
//
//    private boolean shouldShowWarning(ItemStack stack) {
//        if (stack.isEmpty() || !stack.isDamageableItem()) return false;
//
//        int dmg = stack.getDamageValue();
//        int max = stack.getMaxDamage();
//
//        double percent = 1.0 - ((double) dmg / max);
//
//        // Расчет предупреждения теперь идет только по процентам прочности
//        return percent * 100 <= minPercent.getCurrent();
//    }
//
//    @Override
//    public void onDisable() {
//        Collections.fill(lastStacks, ItemStack.EMPTY);
//        super.onDisable();
//    }
//}