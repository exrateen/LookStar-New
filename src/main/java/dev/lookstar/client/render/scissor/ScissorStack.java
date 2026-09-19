package dev.lookstar.client.render.scissor;

import dev.lookstar.client.render.gui.GuiRenderer;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL11;

import java.util.ArrayDeque;
import java.util.Deque;

public final class ScissorStack {

    private static final Minecraft MC = Minecraft.getInstance();
    private static final Deque<ScissorBox> STACK = new ArrayDeque<>();

    private ScissorStack() {
    }

    public static void enable(float x, float y, float width, float height) {
        var window = MC.getWindow();

        float scale = GuiRenderer.FIXED_SCALE;

        int framebufferWidth = window.getWidth();
        int framebufferHeight = window.getHeight();

        int scissorX = Math.round(x * scale);
        int scissorY = Math.round(framebufferHeight - (y + height) * scale);
        int scissorWidth = Math.round(width * scale);
        int scissorHeight = Math.round(height * scale);

        int x1 = Math.max(0, scissorX);
        int y1 = Math.max(0, scissorY);
        int x2 = Math.min(framebufferWidth, scissorX + scissorWidth);
        int y2 = Math.min(framebufferHeight, scissorY + scissorHeight);

        scissorX = x1;
        scissorY = y1;
        scissorWidth = Math.max(0, x2 - x1);
        scissorHeight = Math.max(0, y2 - y1);

        if (!STACK.isEmpty()) {
            ScissorBox parent = STACK.peek();

            int parentX2 = parent.x + parent.width;
            int parentY2 = parent.y + parent.height;

            int currentX2 = scissorX + scissorWidth;
            int currentY2 = scissorY + scissorHeight;

            scissorX = Math.max(scissorX, parent.x);
            scissorY = Math.max(scissorY, parent.y);

            currentX2 = Math.min(currentX2, parentX2);
            currentY2 = Math.min(currentY2, parentY2);

            scissorWidth = Math.max(0, currentX2 - scissorX);
            scissorHeight = Math.max(0, currentY2 - scissorY);
        }

        ScissorBox box = new ScissorBox(scissorX, scissorY, scissorWidth, scissorHeight);
        STACK.push(box);

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(box.x, box.y, box.width, box.height);
    }

    public static void disable() {
        if (STACK.isEmpty()) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }

        STACK.pop();

        if (STACK.isEmpty()) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            return;
        }

        ScissorBox parent = STACK.peek();

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(parent.x, parent.y, parent.width, parent.height);
    }

    public static void reset() {
        STACK.clear();
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private record ScissorBox(int x, int y, int width, int height) {
    }
}

//package dev.lookstar.client.render.scissor;
//
//import net.minecraft.client.Minecraft;
//import org.lwjgl.opengl.GL11;
//
//import java.util.ArrayDeque;
//import java.util.Deque;
//
//public class ScissorStack {
//    private static final Minecraft mc = Minecraft.getInstance();
//    private static final Deque<int[]> scissorStack = new ArrayDeque<>();
//
//    public static void enable(float x, float y, float width, float height, float scale) {
//        int windowHeight = mc.getWindow().getHeight();
//
//        int scissorX = (int) (x * scale);
//        int scissorY = (int) (windowHeight - (y + height) * scale);
//        int scissorWidth = (int) (width * scale);
//        int scissorHeight = (int) (height * scale);
//
//        scissorX = Math.max(0, scissorX);
//        scissorY = Math.max(0, scissorY);
//        scissorWidth = Math.max(0, scissorWidth);
//        scissorHeight = Math.max(0, scissorHeight);
//
//        if (!scissorStack.isEmpty()) {
//            int[] parent = scissorStack.peek();
//            int parentX = parent[0];
//            int parentY = parent[1];
//            int parentX2 = parentX + parent[2];
//            int parentY2 = parentY + parent[3];
//
//            int newX2 = scissorX + scissorWidth;
//            int newY2 = scissorY + scissorHeight;
//
//            scissorX = Math.max(scissorX, parentX);
//            scissorY = Math.max(scissorY, parentY);
//            newX2 = Math.min(newX2, parentX2);
//            newY2 = Math.min(newY2, parentY2);
//
//            scissorWidth = Math.max(0, newX2 - scissorX);
//            scissorHeight = Math.max(0, newY2 - scissorY);
//        }
//
//        scissorStack.push(new int[]{scissorX, scissorY, scissorWidth, scissorHeight});
//
//        GL11.glEnable(GL11.GL_SCISSOR_TEST);
//        GL11.glScissor(scissorX, scissorY, scissorWidth, scissorHeight);
//    }
//
//    public static void disable() {
//        if (!scissorStack.isEmpty()) {
//            scissorStack.pop();
//        }
//
//        if (scissorStack.isEmpty()) {
//            GL11.glDisable(GL11.GL_SCISSOR_TEST);
//        } else {
//            int[] parent = scissorStack.peek();
//            GL11.glScissor(parent[0], parent[1], parent[2], parent[3]);
//        }
//    }
//
//    public static void reset() {
//        scissorStack.clear();
//        GL11.glDisable(GL11.GL_SCISSOR_TEST);
//    }
//}