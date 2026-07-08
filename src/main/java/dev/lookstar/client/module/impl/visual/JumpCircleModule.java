package dev.lookstar.client.module.impl.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.game.ClientTickEvent;
import dev.lookstar.client.event.payload.render.WorldRenderEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.module.setting.impl.BooleanSetting;
import dev.lookstar.client.module.setting.impl.ColorSetting;
import dev.lookstar.client.module.setting.impl.ModeSetting;
import dev.lookstar.client.module.setting.impl.NumberSetting;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.render.WorldRenderQueue;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;

@ModuleMetadata(name = "JumpCircle", description = "Рисует кольца на земле при прыжке", category = ModuleCategory.VISUAL)
public class JumpCircleModule extends ClientModule {

    private final List<Circle> circles = new ArrayList<>();

    private final ModeSetting mode = new ModeSetting(
            "Texture",
            "Circle",
            "Circle",
            "Circle2",
            "Bold",
            "Bold2",
            "Bold3",
            "Arrow",
            "Portal",
            "Type",
            "Type2",
            "Type3",
            "LookStar"
    );

//    private final ModeSetting animation = new ModeSetting(
//            "Анимация",
//            "Expand",
//            "Expand",
//            "In-Out",
//            "Spin"
//    );

    private final ModeSetting animation = new ModeSetting(
            "Анимация",
            "Expand",
            "Expand",
            "In-Out",
            "Spin",
            "Bounce",
            "Pulse",
            "Reverse",
            "Elastic",
            "Wave",
            "Spiral",
            "Breath",
            "Shockwave"
    );

    private final NumberSetting maxSize = new NumberSetting("Размер", 1.0, 2.5, 5.0);
    private final NumberSetting speed = new NumberSetting("Скорость", 500, 1000, 3000);

    private final BooleanSetting glow = new BooleanSetting("Свечение", true);

    private final ColorSetting color1 = new ColorSetting(
            "Цвет 1",
            new Color(131, 166, 232)
    );

    private final ColorSetting color2 = new ColorSetting(
            "Цвет 2",
            new Color(255, 255, 255)
    );

    private final Identifier glowTexture = Identifier.fromNamespaceAndPath(
            "lookstar",
            "textures/effects/rings/ring_glow.png"
    );

    private boolean wasOnGround = true;

    public JumpCircleModule() {
        addSettings(mode, animation, maxSize, speed, glow, color1, color2);
    }

    private Identifier getSelectedTexture() {
        String selected = mode.getCurrentMode();

        return switch (selected) {
            case "Bold" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/bold_ring.png");
            case "Circle2" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/jump_ring.png");
            case "Bold2" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/bold_ring_alt.png");
            case "Portal" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/portal_ring.png");
            case "Bold3" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/circle2.png");
            case "Arrow" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/circles5.png");
            case "LookStar" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/lookstar_ring.png");
            case "Type" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/type1.png");
            case "Type2" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/type2.png");
            case "Type3" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/type3.png");
            default -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/circle_ring.png");
        };
    }

    @Override
    public void onDisable() {
        circles.clear();
        super.onDisable();
    }

    @SubscribeEvent
    public void onTick(ClientTickEvent e) {
        if (mc.player == null) {
            return;
        }

        boolean onGround = mc.player.onGround();

        if (!onGround && wasOnGround) {

            float partialTicks = mc.getDeltaTracker()
                    .getGameTimeDeltaPartialTick(false);

            Vec3 pos = new Vec3(
                    Mth.lerp(partialTicks, mc.player.xo, mc.player.getX()),
                    Mth.lerp(partialTicks, mc.player.yo, mc.player.getY()) + 0.015,
                    Mth.lerp(partialTicks, mc.player.zo, mc.player.getZ())
            );

            float yaw = mc.player.getYRot();

            circles.add(new Circle(
                    pos,
                    System.currentTimeMillis(),
                    yaw
            ));
        }

        wasOnGround = onGround;
    }

    @SubscribeEvent
    public void onRender3D(WorldRenderEvent e) {
        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) {
            return;
        }

        if (circles.isEmpty()) {
            return;
        }

        long currentTime = System.currentTimeMillis();
        float maxTime = speed.getValue();

        circles.removeIf(circle ->
                (currentTime - circle.startTime) > maxTime
        );

        PoseStack matrices = e.getStack();

        MultiBufferSource.BufferSource immediate =
                mc.renderBuffers().bufferSource();

        Vec3 cameraPos = mc.gameRenderer
                .getMainCamera()
                .position();

        Identifier currentTex = getSelectedTexture();

        for (Circle circle : circles) {

            float progress =
                    (currentTime - circle.startTime) / maxTime;

            renderCircle(
                    matrices,
                    immediate,
                    circle,
                    cameraPos,
                    progress,
                    currentTex
            );
        }

        immediate.endBatch();
    }

    private void renderCircle(
            PoseStack matrices,
            MultiBufferSource.BufferSource immediate,
            Circle circle,
            Vec3 cameraPos,
            float progress,
            Identifier texture
    ) {

        float currentSize = 0f;
        float rotation = 0f;

        switch (animation.getCurrentMode()) {

            case "Expand" -> currentSize =
                    (float) (Math.pow(progress, 0.5) * maxSize.getValue());

            case "In-Out" -> currentSize =
                    Mth.sin(progress * (float) Math.PI)
                            * maxSize.getValue();

            case "Spin" -> {
                currentSize =
                        progress * maxSize.getValue();

                rotation =
                        progress * 360f;
            }

            case "Bounce" ->
                    currentSize = (float)
                            (
                                    Math.abs(
                                            Math.sin(progress * Math.PI * 3f)
                                    )
                                            * maxSize.getValue()
                                            * (1f - progress * 0.3f)
                            );


            case "Pulse" -> currentSize = (float)
                    (
                            maxSize.getValue()
                                    * (
                                    0.8f
                                            + 0.2f
                                            * Math.sin(progress * 20f)
                            )
                    );

            case "Reverse" -> currentSize =
                    (1f - progress)
                            * maxSize.getValue();

            case "Elastic" ->

                currentSize = (float)
                        (
                                maxSize.getValue()
                                        * (
                                        Math.pow(2, -10 * progress)
                                                * Math.sin(
                                                (progress - 0.075f)
                                                        * (2 * Math.PI)
                                                        / 0.3f
                                        )
                                                + 1
                                )
                        );


            case "Wave" -> currentSize = (float)
                    (
                            progress
                                    * maxSize.getValue()
                                    * (
                                    1f
                                            + 0.25f
                                            * Math.sin(progress * 25f)
                            )
                    );

            case "Spiral" -> {

                currentSize =
                        progress
                                * maxSize.getValue();

                rotation =
                        progress * 1080f;
            }

            case "Breath" -> currentSize = (float)
                    (
                            maxSize.getValue()
                                    * (
                                    0.6f
                                            + 0.4f
                                            * Math.sin(progress * Math.PI)
                            )
                    );

            case "Shockwave" -> currentSize = (float)
                    (
                            Math.pow(progress, 0.35)
                                    * maxSize.getValue()
                    );
        }

//        float currentSize = 0f;
//        float rotation = 0f;
//
//        switch (animation.getCurrentMode()) {
//
//            case "Expand" -> currentSize = (float)
//                    (Math.pow(progress, 0.5) * maxSize.getValue());
//
//            case "In-Out" -> currentSize =
//                    Mth.sin(progress * (float) Math.PI)
//                            * maxSize.getValue();
//
//            case "Spin" -> {
//                currentSize = progress * maxSize.getValue();
//                rotation = progress * 360f;
//            }
//        }

        float alpha = 1f - progress;

        matrices.pushPose();

        double x = circle.pos.x - cameraPos.x;
        double y = circle.pos.y - cameraPos.y;
        double z = circle.pos.z - cameraPos.z;

        matrices.translate(x, y, z);

        matrices.mulPose(Axis.XP.rotationDegrees(90f));

        // Поворот Arrow по yaw игрока
        if (mode.getCurrentMode().equals("Arrow")) {
            matrices.mulPose(Axis.ZP.rotationDegrees(circle.yaw + 180F));
        }

        // Анимация вращения
        if (rotation != 0) {
            matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
        }

        Matrix4f matrix = matrices.last().pose();

        int color = lerpColor(
                color1.getColor().getRGB(),
                color2.getColor().getRGB(),
                progress
        );

        if (glow.isEnabled()) {

            VertexConsumer glowBuffer =
                    immediate.getBuffer(
                            LookStarRenderPipelines.BLOOM_ESP.apply(glowTexture)
                    );

            WorldRenderQueue.texturedQuad(
                    matrix,
                    glowBuffer,
                    currentSize * 1.5f,
                    multAlpha(color, alpha * 0.4f),
                    -0.001f
            );
        }

        VertexConsumer circleBuffer =
                immediate.getBuffer(
                        LookStarRenderPipelines.BLOOM_ESP.apply(texture)
                );

        WorldRenderQueue.texturedQuad(
                matrix,
                circleBuffer,
                currentSize,
                multAlpha(color, alpha),
                0.0f
        );

        matrices.popPose();
    }

    private int lerpColor(int c1, int c2, float t) {

        int a = (int) Mth.lerp(
                t,
                (float) ((c1 >> 24) & 0xFF),
                (float) ((c2 >> 24) & 0xFF)
        );

        int r = (int) Mth.lerp(
                t,
                (float) ((c1 >> 16) & 0xFF),
                (float) ((c2 >> 16) & 0xFF)
        );

        int g = (int) Mth.lerp(
                t,
                (float) ((c1 >> 8) & 0xFF),
                (float) ((c2 >> 8) & 0xFF)
        );

        int b = (int) Mth.lerp(
                t,
                (float) (c1 & 0xFF),
                (float) (c2 & 0xFF)
        );

        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int multAlpha(int color, float alpha) {

        int a = (int) (((color >> 24) & 0xFF) * alpha);

        return (a << 24) | (color & 0x00FFFFFF);
    }

    private record Circle(
            Vec3 pos,
            long startTime,
            float yaw
    ) {
    }
}

//package dev.lookstar.client.module.impl.visual;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.blaze3d.vertex.VertexConsumer;
//import com.mojang.math.Axis;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.game.ClientTickEvent;
//import dev.lookstar.client.event.payload.render.WorldRenderEvent;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//import dev.lookstar.client.module.setting.impl.ColorSetting;
//import dev.lookstar.client.module.setting.impl.ModeSetting;
//import dev.lookstar.client.module.setting.impl.NumberSetting;
//import dev.lookstar.client.render.LookStarRenderPipelines;
//import dev.lookstar.client.render.WorldRenderQueue;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.resources.Identifier;
//import net.minecraft.util.Mth;
//import net.minecraft.world.phys.Vec3;
//import org.joml.Matrix4f;
//
//import java.awt.*;
//import java.util.ArrayList;
//import java.util.List;
//
//@ModuleMetadata(name = "JumpCircle", description = "Рисует кольца на земле при прыжке", category = ModuleCategory.VISUAL)
//public class JumpCircleModule extends ClientModule {
//
//    private final List<Circle> circles = new ArrayList<>();
//
//    private final ModeSetting mode = new ModeSetting(
//            "Texture",
//            "Circle",
//            "Circle",
//            "Circle2",
//            "Bold",
//            "Bold2",
//            "Bold3",
//            "Arrow",
//            "Portal",
//            "Type",
//            "Type2",
//            "Type3",
//            "LookStar"
//    );
//
////    private final ModeSetting animation = new ModeSetting(
////            "Анимация",
////            "Expand",
////            "Expand",
////            "In-Out",
////            "Spin"
////    );
//
//    private final ModeSetting animation = new ModeSetting(
//            "Анимация",
//            "Expand",
//            "Expand",
//            "In-Out",
//            "Spin",
//            "Bounce",
//            "Pulse",
//            "Reverse",
//            "Elastic",
//            "Wave",
//            "Spiral",
//            "Breath",
//            "Shockwave"
//    );
//
//    private final NumberSetting maxSize = new NumberSetting("Размер", 1.0, 2.5, 5.0);
//    private final NumberSetting speed = new NumberSetting("Скорость", 500, 1000, 3000);
//
//    private final BooleanSetting glow = new BooleanSetting("Свечение", true);
//
//    private final ColorSetting color1 = new ColorSetting(
//            "Цвет 1",
//            new Color(131, 166, 232)
//    );
//
//    private final ColorSetting color2 = new ColorSetting(
//            "Цвет 2",
//            new Color(255, 255, 255)
//    );
//
//    private final Identifier glowTexture = Identifier.fromNamespaceAndPath(
//            "lookstar",
//            "textures/effects/rings/ring_glow.png"
//    );
//
//    private boolean wasOnGround = true;
//
//    public JumpCircleModule() {
//        addSettings(mode, animation, maxSize, speed, glow, color1, color2);
//    }
//
//    private Identifier getSelectedTexture() {
//        String selected = mode.getCurrentMode();
//
//        return switch (selected) {
//            case "Bold" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/bold_ring.png");
//            case "Circle2" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/jump_ring.png");
//            case "Bold2" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/bold_ring_alt.png");
//            case "Portal" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/portal_ring.png");
//            case "Bold3" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/circle2.png");
//            case "Arrow" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/circles5.png");
//            case "LookStar" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/lookstar_ring.png");
//            case "Type" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/type1.png");
//            case "Type2" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/type2.png");
//            case "Type3" -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/type3.png");
//            default -> Identifier.fromNamespaceAndPath("lookstar", "textures/effects/rings/circle_ring.png");
//        };
//    }
//
//    @Override
//    public void onDisable() {
//        circles.clear();
//        super.onDisable();
//    }
//
//    @SubscribeEvent
//    public void onTick(ClientTickEvent e) {
//        if (mc.player == null) {
//            return;
//        }
//
//        boolean onGround = mc.player.onGround();
//
//        if (!onGround && wasOnGround) {
//
//            float partialTicks = mc.getDeltaTracker()
//                    .getGameTimeDeltaPartialTick(false);
//
//            Vec3 pos = new Vec3(
//                    Mth.lerp(partialTicks, mc.player.xo, mc.player.getX()),
//                    Mth.lerp(partialTicks, mc.player.yo, mc.player.getY()) + 0.015,
//                    Mth.lerp(partialTicks, mc.player.zo, mc.player.getZ())
//            );
//
//            float yaw = mc.player.getYRot();
//
//            circles.add(new Circle(
//                    pos,
//                    System.currentTimeMillis(),
//                    yaw
//            ));
//        }
//
//        wasOnGround = onGround;
//    }
//
//    @SubscribeEvent
//    public void onRender3D(WorldRenderEvent e) {
//        if (e.getStage() != WorldRenderEvent.Stage.BEFORE_HAND) {
//            return;
//        }
//
//        if (circles.isEmpty()) {
//            return;
//        }
//
//        long currentTime = System.currentTimeMillis();
//        float maxTime = speed.getValue();
//
//        circles.removeIf(circle ->
//                (currentTime - circle.startTime) > maxTime
//        );
//
//        PoseStack matrices = e.getStack();
//
//        MultiBufferSource.BufferSource immediate =
//                mc.renderBuffers().bufferSource();
//
//        Vec3 cameraPos = mc.gameRenderer
//                .getMainCamera()
//                .position();
//
//        Identifier currentTex = getSelectedTexture();
//
//        for (Circle circle : circles) {
//
//            float progress =
//                    (currentTime - circle.startTime) / maxTime;
//
//            renderCircle(
//                    matrices,
//                    immediate,
//                    circle,
//                    cameraPos,
//                    progress,
//                    currentTex
//            );
//        }
//
//        immediate.endBatch();
//    }
//
//    private void renderCircle(
//            PoseStack matrices,
//            MultiBufferSource.BufferSource immediate,
//            Circle circle,
//            Vec3 cameraPos,
//            float progress,
//            Identifier texture
//    ) {
//
//        float currentSize = 0f;
//        float rotation = 0f;
//
//        switch (animation.getCurrentMode()) {
//
//            case "Expand" -> currentSize =
//                    (float) (Math.pow(progress, 0.5) * maxSize.getValue());
//
//            case "In-Out" -> currentSize =
//                    Mth.sin(progress * (float) Math.PI)
//                            * maxSize.getValue();
//
//            case "Spin" -> {
//                currentSize =
//                        progress * maxSize.getValue();
//
//                rotation =
//                        progress * 360f;
//            }
//
//            case "Bounce" ->
//                currentSize = (float)
//                        (
//                                Math.abs(
//                                        Math.sin(progress * Math.PI * 3f)
//                                )
//                                        * maxSize.getValue()
//                                        * (1f - progress * 0.3f)
//                        );
//
//
//            case "Pulse" -> currentSize = (float)
//                    (
//                            maxSize.getValue()
//                                    * (
//                                    0.8f
//                                            + 0.2f
//                                            * Math.sin(progress * 20f)
//                            )
//                    );
//
//            case "Reverse" -> currentSize =
//                    (1f - progress)
//                            * maxSize.getValue();
//
//            case "Elastic" -> {
//
//                float p = progress;
//
//                currentSize = (float)
//                        (
//                                maxSize.getValue()
//                                        * (
//                                        Math.pow(2, -10 * p)
//                                                * Math.sin(
//                                                (p - 0.075f)
//                                                        * (2 * Math.PI)
//                                                        / 0.3f
//                                        )
//                                                + 1
//                                )
//                        );
//            }
//
//            case "Wave" -> currentSize = (float)
//                    (
//                            progress
//                                    * maxSize.getValue()
//                                    * (
//                                    1f
//                                            + 0.25f
//                                            * Math.sin(progress * 25f)
//                            )
//                    );
//
//            case "Spiral" -> {
//
//                currentSize =
//                        progress
//                                * maxSize.getValue();
//
//                rotation =
//                        progress * 1080f;
//            }
//
//            case "Breath" -> currentSize = (float)
//                    (
//                            maxSize.getValue()
//                                    * (
//                                    0.6f
//                                            + 0.4f
//                                            * Math.sin(progress * Math.PI)
//                            )
//                    );
//
//            case "Shockwave" -> currentSize = (float)
//                    (
//                            Math.pow(progress, 0.35)
//                                    * maxSize.getValue()
//                    );
//        }
//
////        float currentSize = 0f;
////        float rotation = 0f;
////
////        switch (animation.getCurrentMode()) {
////
////            case "Expand" -> currentSize = (float)
////                    (Math.pow(progress, 0.5) * maxSize.getValue());
////
////            case "In-Out" -> currentSize =
////                    Mth.sin(progress * (float) Math.PI)
////                            * maxSize.getValue();
////
////            case "Spin" -> {
////                currentSize = progress * maxSize.getValue();
////                rotation = progress * 360f;
////            }
////        }
//
//        float alpha = 1f - progress;
//
//        matrices.pushPose();
//
//        double x = circle.pos.x - cameraPos.x;
//        double y = circle.pos.y - cameraPos.y;
//        double z = circle.pos.z - cameraPos.z;
//
//        matrices.translate(x, y, z);
//
//        matrices.mulPose(Axis.XP.rotationDegrees(90f));
//
//        // Поворот Arrow по yaw игрока
//        if (mode.getCurrentMode().equals("Arrow")) {
//            matrices.mulPose(Axis.ZP.rotationDegrees(circle.yaw + 180F));
//        }
//
//        // Анимация вращения
//        if (rotation != 0) {
//            matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
//        }
//
//        Matrix4f matrix = matrices.last().pose();
//
//        int color = lerpColor(
//                color1.getColor().getRGB(),
//                color2.getColor().getRGB(),
//                progress
//        );
//
//        if (glow.isEnabled()) {
//
//            VertexConsumer glowBuffer =
//                    immediate.getBuffer(
//                            LookStarRenderPipelines.BLOOM_ESP.apply(glowTexture)
//                    );
//
//            WorldRenderQueue.texturedQuad(
//                    matrix,
//                    glowBuffer,
//                    currentSize * 1.5f,
//                    multAlpha(color, alpha * 0.4f),
//                    -0.001f
//            );
//        }
//
//        VertexConsumer circleBuffer =
//                immediate.getBuffer(
//                        LookStarRenderPipelines.BLOOM_ESP.apply(texture)
//                );
//
//        WorldRenderQueue.texturedQuad(
//                matrix,
//                circleBuffer,
//                currentSize,
//                multAlpha(color, alpha),
//                0.0f
//        );
//
//        matrices.popPose();
//    }
//
//    private int lerpColor(int c1, int c2, float t) {
//
//        int a = (int) Mth.lerp(
//                t,
//                (float) ((c1 >> 24) & 0xFF),
//                (float) ((c2 >> 24) & 0xFF)
//        );
//
//        int r = (int) Mth.lerp(
//                t,
//                (float) ((c1 >> 16) & 0xFF),
//                (float) ((c2 >> 16) & 0xFF)
//        );
//
//        int g = (int) Mth.lerp(
//                t,
//                (float) ((c1 >> 8) & 0xFF),
//                (float) ((c2 >> 8) & 0xFF)
//        );
//
//        int b = (int) Mth.lerp(
//                t,
//                (float) (c1 & 0xFF),
//                (float) (c2 & 0xFF)
//        );
//
//        return (a << 24) | (r << 16) | (g << 8) | b;
//    }
//
//    private int multAlpha(int color, float alpha) {
//
//        int a = (int) (((color >> 24) & 0xFF) * alpha);
//
//        return (a << 24) | (color & 0x00FFFFFF);
//    }
//
//    private record Circle(
//            Vec3 pos,
//            long startTime,
//            float yaw
//    ) {
//    }
//}