package dev.lookstar.client.event.payload.render;

import dev.lookstar.client.event.LookStarEvent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

public final class ItemCooldownDecorationEvent extends LookStarEvent {
    public enum Phase { PRE, POST }

    private final GuiGraphics graphics;
    private final Font font;
    private final ItemStack stack;
    private final int x;
    private final int y;
    private final Phase phase;

    public ItemCooldownDecorationEvent(GuiGraphics graphics, Font font, ItemStack stack, int x, int y, Phase phase) {
        this.graphics = graphics;
        this.font = font;
        this.stack = stack;
        this.x = x;
        this.y = y;
        this.phase = phase;
    }

    public GuiGraphics getGraphics() { return this.graphics; }
    public Font getFont() { return this.font; }
    public ItemStack getStack() { return this.stack; }
    public int getX() { return this.x; }
    public int getY() { return this.y; }
    public Phase getPhase() { return this.phase; }
}

//package dev.lookstar.client.event.payload.render;
//
//import dev.lookstar.client.event.LookStarEvent;
//import net.minecraft.client.gui.Font;
//import net.minecraft.client.gui.GuiGraphics;
//import net.minecraft.world.item.ItemStack;
//
//public final class ItemCooldownDecorationEvent extends LookStarEvent {
//    private final GuiGraphics graphics;
//    private final Font font;
//    private final ItemStack stack;
//    private final int x;
//    private final int y;
//
//    public ItemCooldownDecorationEvent(GuiGraphics graphics, Font font, ItemStack stack, int x, int y) {
//        this.graphics = graphics;
//        this.font = font;
//        this.stack = stack;
//        this.x = x;
//        this.y = y;
//    }
//
//    public GuiGraphics getGraphics() {
//        return this.graphics;
//    }
//
//    public Font getFont() {
//        return this.font;
//    }
//
//    public ItemStack getStack() {
//        return this.stack;
//    }
//
//    public int getX() {
//        return this.x;
//    }
//
//    public int getY() {
//        return this.y;
//    }
//}
