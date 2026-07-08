package dev.lookstar.client.module.impl.visual.worldparticles;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.concurrent.ThreadLocalRandom;

public class Particle {
    private static final Minecraft mc = Minecraft.getInstance();

    private static final ParticleType[] RANDOM_TYPES = {
            ParticleType.CROWN,
            ParticleType.CUBE_BLAST,
            ParticleType.DOLLAR,
            ParticleType.HEART,
            ParticleType.LIGHTNING,
            ParticleType.LINE,
            ParticleType.RHOMBUS,
            ParticleType.SNOWFLAKE,

            ParticleType.STAR,
            ParticleType.STAR_ALT,
            ParticleType.STAR2,
            ParticleType.STAR3,

            ParticleType.TRIANGLE,
            ParticleType.CREST,
            ParticleType.CUBE,
            ParticleType.DED,

            ParticleType.GLOW,
            ParticleType.FLARE,
            ParticleType.LIGHT,

            ParticleType.MAGIC,
            ParticleType.MAGIC2,

            ParticleType.SPARK,
            ParticleType.SPARK2,

            ParticleType.SYMBOL,

            ParticleType.TRACE1,
            ParticleType.TRACE2,

            ParticleType.TWIRL1,
            ParticleType.TWIRL2,

            ParticleType.SNOWBAG1,
            ParticleType.SNOWBLAST1,
            ParticleType.SNOWBRICH1
    };

    private static final Identifier TEXTURE_CROWN = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/crown.png");
    private static final Identifier TEXTURE_CUBE_BLAST = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/cube_blast.png");
    private static final Identifier TEXTURE_DOLLAR = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/dollar.png");
    private static final Identifier TEXTURE_HEART = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/heart.png");
    private static final Identifier TEXTURE_LIGHTNING = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/lightning.png");
    private static final Identifier TEXTURE_LINE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/line.png");
    private static final Identifier TEXTURE_RHOMBUS = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/rhombus.png");
    private static final Identifier TEXTURE_SNOWFLAKE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowflake.png");
    private static final Identifier TEXTURE_STAR = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star.png");
    private static final Identifier TEXTURE_STAR_ALT = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star_alt.png");
    private static final Identifier TEXTURE_TRIANGLE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/triangle.png");
    private static final Identifier TEXTURE_CREST = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/crest.png");
    private static final Identifier TEXTURE_CUBE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/cube.png");
    private static final Identifier TEXTURE_DED = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/ded.png");
    private static final Identifier TEXTURE_FLARE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/flare1.png");
    private static final Identifier TEXTURE_LIGHT = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/light1.png");
    private static final Identifier TEXTURE_MAGIC = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/magic1.png");
    private static final Identifier TEXTURE_MAGIC2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/magic2.png");
    private static final Identifier TEXTURE_SPARK = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/spark.png");
    private static final Identifier TEXTURE_SPARK2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/spark2.png");
    private static final Identifier TEXTURE_STAR2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star2.png");
    private static final Identifier TEXTURE_STAR3 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star3.png");
    private static final Identifier TEXTURE_SYMBOL = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/symbol.png");
    private static final Identifier TEXTURE_TRACE1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/trace1.png");
    private static final Identifier TEXTURE_TRACE2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/trace2.png");
    private static final Identifier TEXTURE_TWIRL1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/twirl1.png");
    private static final Identifier TEXTURE_TWIRL2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/twirl2.png");
    private static final Identifier TEXTURE_SNOWBAG1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowbag1.png");
    private static final Identifier TEXTURE_SNOWBLAST1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowblast1.png");
    private static final Identifier TEXTURE_SNOWBRICH1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowbrich1.png");
    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");
    private static final Identifier GLOW_BLOOM = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");

    final long start;
    final float phase;
    final long lifeTimeMs;
    private final Animation alphaAnimation;
    private final float rotationSpeed;
    private final int randomColor;
    private final long spawnTime;

    public double x;
    public double y;
    public double z;
    double prevX;
    double prevY;
    double prevZ;
    double mX;
    double mY;
    double mZ;
    float cachedAlpha = 0.0F;
    long lastAlphaUpdate = 0L;

    private boolean fadingOut = false;
    private ParticleType actualType;
    private Identifier texture;
    private float rotation;
    private float size = 0.5F;
    private PhysicsMode currentPhysicsMode = PhysicsMode.NONE;
    private boolean spinEnabled = true;

    public Particle(double x, double y, double z, long lifeTimeMs) {
        this.start = System.currentTimeMillis();
        this.spawnTime = System.currentTimeMillis();
        this.phase = (float) (Math.random() * 100.0);
        this.x = x;
        this.y = y;
        this.z = z;
        this.prevX = x;
        this.prevY = y;
        this.prevZ = z;
        this.mX = (Math.random() - 0.5) * 0.04;
        this.mY = (Math.random() - 0.5) * 0.04;
        this.mZ = (Math.random() - 0.5) * 0.04;
        this.alphaAnimation = new Animation(600, Easing.QUAD_IN_OUT);
        this.alphaAnimation.start();
        this.lifeTimeMs = lifeTimeMs;
        this.rotation = (float) (Math.random() * 360.0);
        this.rotationSpeed = (float) (Math.random() * 1.5 + 0.5);
        this.randomColor = generateRandomColor();
        this.actualType = ParticleType.CUBE_3D;
    }

    public Particle(double x, double y, double z, double mx, double my, double mz, long lifeTimeMs) {
        this(x, y, z, lifeTimeMs);
        this.mX = mx;
        this.mY = my;
        this.mZ = mz;
    }

    private int generateRandomColor() {
        int[] colors = {-65536, -33024, -256, -16711936, -16711681, -16776961, -7667457, -65281};
        return colors[ThreadLocalRandom.current().nextInt(colors.length)];
    }

    public Particle setType(ParticleType type) {
        if (type == ParticleType.RANDOM) {
            this.actualType = RANDOM_TYPES[ThreadLocalRandom.current().nextInt(RANDOM_TYPES.length)];
        } else {
            this.actualType = type;
        }
        this.texture = getTextureForType(this.actualType);
        return this;
    }

    public void setSpinEnabled(boolean spinEnabled) {
        this.spinEnabled = spinEnabled;
    }

    public void setPhysicsMode(String mode) {
        switch (mode) {
            case "Вниз" -> this.currentPhysicsMode = PhysicsMode.DOWN;
            case "Вверх" -> this.currentPhysicsMode = PhysicsMode.UP;
            default -> this.currentPhysicsMode = PhysicsMode.NONE;
        }
    }

    private Identifier getTextureForType(ParticleType type) {
        return switch (type) {
            case CROWN -> TEXTURE_CROWN;
            case CUBE_BLAST -> TEXTURE_CUBE_BLAST;
            case DOLLAR -> TEXTURE_DOLLAR;
            case HEART -> TEXTURE_HEART;
            case LIGHTNING -> TEXTURE_LIGHTNING;
            case LINE -> TEXTURE_LINE;
            case RHOMBUS -> TEXTURE_RHOMBUS;
            case SNOWFLAKE -> TEXTURE_SNOWFLAKE;
            case STAR -> TEXTURE_STAR;
            case STAR_ALT -> TEXTURE_STAR_ALT;
            case TRIANGLE -> TEXTURE_TRIANGLE;
            case CREST -> TEXTURE_CREST;
            case CUBE -> TEXTURE_CUBE;
            case DED -> TEXTURE_DED;
            case FLARE -> TEXTURE_FLARE;
            case LIGHT -> TEXTURE_LIGHT;
            case MAGIC -> TEXTURE_MAGIC;
            case MAGIC2 -> TEXTURE_MAGIC2;
            case SPARK -> TEXTURE_SPARK;
            case SPARK2 -> TEXTURE_SPARK2;
            case STAR2 -> TEXTURE_STAR2;
            case STAR3 -> TEXTURE_STAR3;
            case SYMBOL -> TEXTURE_SYMBOL;
            case TRACE1 -> TEXTURE_TRACE1;
            case TRACE2 -> TEXTURE_TRACE2;
            case TWIRL1 -> TEXTURE_TWIRL1;
            case TWIRL2 -> TEXTURE_TWIRL2;
            case SNOWBAG1 -> TEXTURE_SNOWBAG1;
            case SNOWBLAST1 -> TEXTURE_SNOWBLAST1;
            case SNOWBRICH1 -> TEXTURE_SNOWBRICH1;
            case GLOW -> TEXTURE_GLOW;
            default -> null;
        };
    }

    public double getDistanceSquaredTo(Vec3 pos) {
        double dx = this.x - pos.x;
        double dy = this.y - pos.y;
        double dz = this.z - pos.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public double getHorizontalDistanceSquaredTo(Vec3 pos) {
        double dx = this.x - pos.x;
        double dz = this.z - pos.z;
        return dx * dx + dz * dz;
    }

    public void startFadeOut() {
        if (!fadingOut) {
            fadingOut = true;
            this.alphaAnimation.reverse();
        }
    }

    public void update(long now) {
        if (mc.level == null) return;
        this.prevX = this.x;
        this.prevY = this.y;
        this.prevZ = this.z;

        if (this.isHit(this.x + this.mX, this.y, this.z)) this.mX *= -0.8;
        else this.x += this.mX;

        if (this.isHit(this.x, this.y + this.mY, this.z)) this.mY *= -0.8;
        else this.y += this.mY;

        if (this.isHit(this.x, this.y, this.z + this.mZ)) this.mZ *= -0.8;
        else this.z += this.mZ;

        this.mX *= 0.99;
        this.mY *= 0.99;
        this.mZ *= 0.99;

        // Логика нового режима физики
        if (this.currentPhysicsMode == PhysicsMode.DOWN) {
            this.mY -= 2.0E-4;
        } else if (this.currentPhysicsMode == PhysicsMode.UP) {
            this.mY += 2.0E-4;
        }

        // ДОБАВЛЕНО: Крутим только если галочка включена
        if (this.spinEnabled) {
            this.rotation += this.rotationSpeed;
        }
//        this.rotation += this.rotationSpeed;

        if (!fadingOut && now - this.start > lifeTimeMs) {
            startFadeOut();
        }

        if (now - this.lastAlphaUpdate > 10L) {
            this.cachedAlpha = (float) alphaAnimation.getOutput();
            this.lastAlphaUpdate = now;
        }
    }

    private boolean isHit(double px, double py, double pz) {
        BlockPos pos = BlockPos.containing(px, py, pz);
        return mc.level != null && mc.level.getBlockState(pos).isCollisionShapeFullBlock(mc.level, pos);
    }

    public boolean shouldRemove() {
        return fadingOut && alphaAnimation.isFinished() && cachedAlpha <= 0.01F;
    }

    public int getColor(int baseColor, boolean useRandomColor, boolean whiteOnSpawn) {
        int color = useRandomColor ? randomColor : baseColor;
        if (whiteOnSpawn) {
            long time = System.currentTimeMillis() - spawnTime;
            float progress = Math.min(1.0F, time / 700.0F);
            if (progress < 1.0F) color = ColorUtil.interpolateColor(-1, color, progress);
        }
        return ColorUtil.multAlpha(color, cachedAlpha);
    }

    public void render(PoseStack matrices, MultiBufferSource immediate, Vec3 cameraPos, int baseColor, float globalRotation, float cameraYaw, float cameraPitch, float glowSize, boolean useRandomColor, boolean whiteOnSpawn, boolean whiteCenter) {
        if (cachedAlpha <= 0.001F) return;
        float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        double interpX = prevX + (x - prevX) * partialTicks;
        double interpY = prevY + (y - prevY) * partialTicks;
        double interpZ = prevZ + (z - prevZ) * partialTicks;
        float relX = (float) (interpX - cameraPos.x);
        float relY = (float) (interpY - cameraPos.y);
        float relZ = (float) (interpZ - cameraPos.z);
        int color = getColor(baseColor, useRandomColor, whiteOnSpawn);
        if (actualType == ParticleType.CUBE_3D) {
            renderCube3D(matrices, immediate, relX, relY, relZ, cachedAlpha, color, globalRotation, cameraYaw, cameraPitch, glowSize);
        } else {
            renderTextured(matrices, immediate, relX, relY, relZ, cachedAlpha, color, cameraYaw, cameraPitch, glowSize, whiteCenter);
        }
    }

    private void renderCube3D(PoseStack matrices, MultiBufferSource immediate, float relX, float relY, float relZ, float alpha, int color, float globalRotation, float cameraYaw, float cameraPitch, float glowSize) {
        float cubeSize = size * 0.5F;
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(globalRotation + phase));
        matrices.mulPose(Axis.XP.rotationDegrees(globalRotation * 0.5F));
        Matrix4f mat = matrices.last().pose();
        ParticleRenderer.drawCube(immediate.getBuffer(ParticleRenderer.getQuadsLayer()), mat, ColorUtil.multAlpha(color, alpha * 0.2F), cubeSize);
        ParticleRenderer.drawLines(immediate.getBuffer(ParticleRenderer.getLinesLayer()), mat, ColorUtil.multAlpha(color, alpha * 0.4F), cubeSize);
        matrices.popPose();
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
        Matrix4f gMat = matrices.last().pose();
        ParticleRenderer.drawGlow(immediate.getBuffer(ParticleRenderer.getGlowLayer()), gMat, color, (int) (80 * alpha), cubeSize * glowSize);
        ParticleRenderer.drawGlow(immediate.getBuffer(ParticleRenderer.getGlowLayerSecondary()), gMat, color, (int) (140 * alpha), cubeSize * (glowSize / 3.0F));
        matrices.popPose();
    }

    private void renderTextured(PoseStack matrices, MultiBufferSource immediate, float relX, float relY, float relZ, float alpha, int color, float cameraYaw, float cameraPitch, float glowSize, boolean whiteCenter) {
        if (texture == null) return;
        int r = (color >> 16) & 255;
        int g = (color >> 8) & 255;
        int b = color & 255;
        int a = (int) (255 * alpha);
        float tSize = size * 0.5F;
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
        matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
        Matrix4f mat = matrices.last().pose();
        VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(texture));
        float h = tSize / 2.0F;
        buffer.addVertex(mat, -h, -h, 0).setUv(0, 0).setColor(r, g, b, a);
        buffer.addVertex(mat, -h, h, 0).setUv(0, 1).setColor(r, g, b, a);
        buffer.addVertex(mat, h, h, 0).setUv(1, 1).setColor(r, g, b, a);
        buffer.addVertex(mat, h, -h, 0).setUv(1, 0).setColor(r, g, b, a);
        if (whiteCenter) {
            float cs = h * 0.5F;
            int wa = (int) (200 * alpha);
            buffer.addVertex(mat, -cs, -cs, 0.001F).setUv(0, 0).setColor(255, 255, 255, wa);
            buffer.addVertex(mat, -cs, cs, 0.001F).setUv(0, 1).setColor(255, 255, 255, wa);
            buffer.addVertex(mat, cs, cs, 0.001F).setUv(1, 1).setColor(255, 255, 255, wa);
            buffer.addVertex(mat, cs, -cs, 0.001F).setUv(1, 0).setColor(255, 255, 255, wa);
        }
        matrices.popPose();
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
        Matrix4f gMat = matrices.last().pose();
        ParticleRenderer.drawGlow(immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_BLOOM)), gMat, color, (int) (80 * alpha), tSize * glowSize * 0.5F);
        matrices.popPose();
    }

    public boolean isFadingOut() {
        return this.fadingOut;
    }

    public void setSize(final float size) {
        this.size = size;
    }

    public enum PhysicsMode {
        NONE, DOWN, UP
    }

    public enum ParticleType {
        CUBE_3D,
        CROWN,
        CUBE_BLAST,
        DOLLAR,
        HEART,
        LIGHTNING,
        LINE,
        RHOMBUS,
        SNOWFLAKE,
        STAR,
        STAR_ALT,
        TRIANGLE,
        CREST,
        CUBE,
        DED,
        GLOW,
        FLARE,
        LIGHT,
        MAGIC,
        MAGIC2,
        SPARK,
        SPARK2,
        STAR2,
        STAR3,
        SYMBOL,
        TRACE1,
        TRACE2,
        TWIRL1,
        TWIRL2,
        SNOWBAG1,
        SNOWBLAST1,
        SNOWBRICH1,
        RANDOM
    }
}



//package dev.lookstar.client.module.impl.visual.worldparticles;
//
//import com.mojang.blaze3d.vertex.PoseStack;
//import com.mojang.blaze3d.vertex.VertexConsumer;
//import com.mojang.math.Axis;
//import dev.lookstar.client.render.LookStarRenderPipelines;
//import dev.lookstar.client.util.animation.Animation;
//import dev.lookstar.client.util.animation.Easing;
//import dev.lookstar.client.util.color.ColorUtil;
//import net.minecraft.client.Minecraft;
//import net.minecraft.client.renderer.MultiBufferSource;
//import net.minecraft.core.BlockPos;
//import net.minecraft.resources.Identifier;
//import net.minecraft.world.phys.Vec3;
//import org.joml.Matrix4f;
//
//import java.util.concurrent.ThreadLocalRandom;
//
//public class Particle {
//    private static final Minecraft mc = Minecraft.getInstance();
//
//    private static final ParticleType[] RANDOM_TYPES = {
//            ParticleType.CROWN,
//            ParticleType.CUBE_BLAST,
//            ParticleType.DOLLAR,
//            ParticleType.HEART,
//            ParticleType.LIGHTNING,
//            ParticleType.LINE,
//            ParticleType.RHOMBUS,
//            ParticleType.SNOWFLAKE,
//
//            ParticleType.STAR,
//            ParticleType.STAR_ALT,
//            ParticleType.STAR2,
//            ParticleType.STAR3,
//
//            ParticleType.TRIANGLE,
//            ParticleType.CREST,
//            ParticleType.CUBE,
//            ParticleType.DED,
//
//            ParticleType.GLOW,
//            ParticleType.FLARE,
//            ParticleType.LIGHT,
//
//            ParticleType.MAGIC,
//            ParticleType.MAGIC2,
//
//            ParticleType.SPARK,
//            ParticleType.SPARK2,
//
//            ParticleType.SYMBOL,
//
//            ParticleType.TRACE1,
//            ParticleType.TRACE2,
//
//            ParticleType.TWIRL1,
//            ParticleType.TWIRL2,
//
//            ParticleType.SNOWBAG1,
//            ParticleType.SNOWBLAST1,
//            ParticleType.SNOWBRICH1
//    };
////    private static final ParticleType[] RANDOM_TYPES = {ParticleType.CROWN, ParticleType.CUBE_BLAST, ParticleType.DOLLAR, ParticleType.HEART, ParticleType.LIGHTNING, ParticleType.LINE, ParticleType.RHOMBUS, ParticleType.SNOWFLAKE, ParticleType.STAR, ParticleType.STAR_ALT, ParticleType.TRIANGLE, ParticleType.GLOW};
//    private static final Identifier TEXTURE_CROWN = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/crown.png");
//    private static final Identifier TEXTURE_CUBE_BLAST = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/cube_blast.png");
//    private static final Identifier TEXTURE_DOLLAR = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/dollar.png");
//    private static final Identifier TEXTURE_HEART = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/heart.png");
//    private static final Identifier TEXTURE_LIGHTNING = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/lightning.png");
//    private static final Identifier TEXTURE_LINE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/line.png");
//    private static final Identifier TEXTURE_RHOMBUS = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/rhombus.png");
//    private static final Identifier TEXTURE_SNOWFLAKE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowflake.png");
//    private static final Identifier TEXTURE_STAR = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star.png");
//    private static final Identifier TEXTURE_STAR_ALT = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star_alt.png");
//    private static final Identifier TEXTURE_TRIANGLE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/triangle.png");
//    private static final Identifier TEXTURE_CREST = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/crest.png");
//    private static final Identifier TEXTURE_CUBE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/cube.png");
//    private static final Identifier TEXTURE_DED = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/ded.png");
//    private static final Identifier TEXTURE_FLARE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/flare1.png");
//    private static final Identifier TEXTURE_LIGHT = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/light1.png");
//    private static final Identifier TEXTURE_MAGIC = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/magic1.png");
//    private static final Identifier TEXTURE_MAGIC2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/magic2.png");
//    private static final Identifier TEXTURE_SPARK = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/spark.png");
//    private static final Identifier TEXTURE_SPARK2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/spark2.png");
//    private static final Identifier TEXTURE_STAR2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star2.png");
//    private static final Identifier TEXTURE_STAR3 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/star3.png");
//    private static final Identifier TEXTURE_SYMBOL = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/symbol.png");
//    private static final Identifier TEXTURE_TRACE1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/trace1.png");
//    private static final Identifier TEXTURE_TRACE2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/trace2.png");
//    private static final Identifier TEXTURE_TWIRL1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/twirl1.png");
//    private static final Identifier TEXTURE_TWIRL2 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/twirl2.png");
//    private static final Identifier TEXTURE_SNOWBAG1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowbag1.png");
//    private static final Identifier TEXTURE_SNOWBLAST1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowblast1.png");
//    private static final Identifier TEXTURE_SNOWBRICH1 = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/snowbrich1.png");
//    private static final Identifier TEXTURE_GLOW = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");
//    private static final Identifier GLOW_BLOOM = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");
//    final long start;
//    final float phase;
//    final long lifeTimeMs;
//    private final Animation alphaAnimation;
//    private final float rotationSpeed;
//    private final int randomColor;
//    private final long spawnTime;
//    public double x;
//    public double y;
//    public double z;
//    double prevX;
//    double prevY;
//    double prevZ;
//    double mX;
//    double mY;
//    double mZ;
//    float cachedAlpha = 0.0F;
//    long lastAlphaUpdate = 0L;
//    private boolean fadingOut = false;
//    private ParticleType actualType;
//    private Identifier texture;
//    private float rotation;
//    private boolean physicsEnabled = true;
//    private float size = 0.5F;
//
//    public Particle(double x, double y, double z, long lifeTimeMs) {
//        this.start = System.currentTimeMillis();
//        this.spawnTime = System.currentTimeMillis();
//        this.phase = (float) (Math.random() * 100.0);
//        this.x = x;
//        this.y = y;
//        this.z = z;
//        this.prevX = x;
//        this.prevY = y;
//        this.prevZ = z;
//        this.mX = (Math.random() - 0.5) * 0.04;
//        this.mY = (Math.random() - 0.5) * 0.04;
//        this.mZ = (Math.random() - 0.5) * 0.04;
//        this.alphaAnimation = new Animation(600, Easing.QUAD_IN_OUT);
//        this.alphaAnimation.start();
//        this.lifeTimeMs = lifeTimeMs;
//        this.rotation = (float) (Math.random() * 360.0);
//        this.rotationSpeed = (float) (Math.random() * 1.5 + 0.5);
//        this.randomColor = generateRandomColor();
//        this.actualType = ParticleType.CUBE_3D;
//    }
//
//    public Particle(double x, double y, double z, double mx, double my, double mz, long lifeTimeMs) {
//        this(x, y, z, lifeTimeMs);
//        this.mX = mx;
//        this.mY = my;
//        this.mZ = mz;
//    }
//
//    private int generateRandomColor() {
//        int[] colors = {-65536, -33024, -256, -16711936, -16711681, -16776961, -7667457, -65281};
//        return colors[ThreadLocalRandom.current().nextInt(colors.length)];
//    }
//
//    public Particle setType(ParticleType type) {
//        if (type == ParticleType.RANDOM) {
//            this.actualType = RANDOM_TYPES[ThreadLocalRandom.current().nextInt(RANDOM_TYPES.length)];
//        } else {
//            this.actualType = type;
//        }
//        this.texture = getTextureForType(this.actualType);
//        return this;
//    }
//
//    public void setPhysics(boolean enabled) {
//        this.physicsEnabled = enabled;
//    }
//
//    private Identifier getTextureForType(ParticleType type) {
//        return switch (type) {
//            case CROWN -> TEXTURE_CROWN;
//            case CUBE_BLAST -> TEXTURE_CUBE_BLAST;
//            case DOLLAR -> TEXTURE_DOLLAR;
//            case HEART -> TEXTURE_HEART;
//            case LIGHTNING -> TEXTURE_LIGHTNING;
//            case LINE -> TEXTURE_LINE;
//            case RHOMBUS -> TEXTURE_RHOMBUS;
//            case SNOWFLAKE -> TEXTURE_SNOWFLAKE;
//            case STAR -> TEXTURE_STAR;
//            case STAR_ALT -> TEXTURE_STAR_ALT;
//            case TRIANGLE -> TEXTURE_TRIANGLE;
//            case CREST -> TEXTURE_CREST;
//            case CUBE -> TEXTURE_CUBE;
//            case DED -> TEXTURE_DED;
//            case FLARE -> TEXTURE_FLARE;
//            case LIGHT -> TEXTURE_LIGHT;
//            case MAGIC -> TEXTURE_MAGIC;
//            case MAGIC2 -> TEXTURE_MAGIC2;
//            case SPARK -> TEXTURE_SPARK;
//            case SPARK2 -> TEXTURE_SPARK2;
//            case STAR2 -> TEXTURE_STAR2;
//            case STAR3 -> TEXTURE_STAR3;
//            case SYMBOL -> TEXTURE_SYMBOL;
//            case TRACE1 -> TEXTURE_TRACE1;
//            case TRACE2 -> TEXTURE_TRACE2;
//            case TWIRL1 -> TEXTURE_TWIRL1;
//            case TWIRL2 -> TEXTURE_TWIRL2;
//            case SNOWBAG1 -> TEXTURE_SNOWBAG1;
//            case SNOWBLAST1 -> TEXTURE_SNOWBLAST1;
//            case SNOWBRICH1 -> TEXTURE_SNOWBRICH1;
//            case GLOW -> TEXTURE_GLOW;
//            default -> null;
//        };
//    }
//
//    public double getDistanceSquaredTo(Vec3 pos) {
//        double dx = this.x - pos.x;
//        double dy = this.y - pos.y;
//        double dz = this.z - pos.z;
//        return dx * dx + dy * dy + dz * dz;
//    }
//
//    public double getHorizontalDistanceSquaredTo(Vec3 pos) {
//        double dx = this.x - pos.x;
//        double dz = this.z - pos.z;
//        return dx * dx + dz * dz;
//    }
//
//    public void startFadeOut() {
//        if (!fadingOut) {
//            fadingOut = true;
//            this.alphaAnimation.reverse();
//        }
//    }
//
//    public void update(long now) {
//        if (mc.level == null) return;
//        this.prevX = this.x;
//        this.prevY = this.y;
//        this.prevZ = this.z;
//        if (this.isHit(this.x + this.mX, this.y, this.z)) this.mX *= -0.8;
//        else this.x += this.mX;
//        if (this.isHit(this.x, this.y + this.mY, this.z)) this.mY *= -0.8;
//        else this.y += this.mY;
//        if (this.isHit(this.x, this.y, this.z + this.mZ)) this.mZ *= -0.8;
//        else this.z += this.mZ;
//        this.mX *= 0.99;
//        this.mY *= 0.99;
//        this.mZ *= 0.99;
//        if (physicsEnabled) this.mY -= 2.0E-4;
//        this.rotation += this.rotationSpeed;
//        if (!fadingOut && now - this.start > lifeTimeMs) {
//            startFadeOut();
//        }
//        if (now - this.lastAlphaUpdate > 10L) {
//            this.cachedAlpha = (float) alphaAnimation.getOutput();
//            this.lastAlphaUpdate = now;
//        }
//    }
//
//    private boolean isHit(double px, double py, double pz) {
//        BlockPos pos = BlockPos.containing(px, py, pz);
//        return mc.level != null && mc.level.getBlockState(pos).isCollisionShapeFullBlock(mc.level, pos);
//    }
//
//    public boolean shouldRemove() {
//        return fadingOut && alphaAnimation.isFinished() && cachedAlpha <= 0.01F;
//    }
//
//    public int getColor(int baseColor, boolean useRandomColor, boolean whiteOnSpawn) {
//        int color = useRandomColor ? randomColor : baseColor;
//        if (whiteOnSpawn) {
//            long time = System.currentTimeMillis() - spawnTime;
//            float progress = Math.min(1.0F, time / 700.0F);
//            if (progress < 1.0F) color = ColorUtil.interpolateColor(-1, color, progress);
//        }
//        return ColorUtil.multAlpha(color, cachedAlpha);
//    }
//
//    public void render(PoseStack matrices, MultiBufferSource immediate, Vec3 cameraPos, int baseColor, float globalRotation, float cameraYaw, float cameraPitch, float glowSize, boolean useRandomColor, boolean whiteOnSpawn, boolean whiteCenter) {
//        if (cachedAlpha <= 0.001F) return;
//        float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
//        double interpX = prevX + (x - prevX) * partialTicks;
//        double interpY = prevY + (y - prevY) * partialTicks;
//        double interpZ = prevZ + (z - prevZ) * partialTicks;
//        float relX = (float) (interpX - cameraPos.x);
//        float relY = (float) (interpY - cameraPos.y);
//        float relZ = (float) (interpZ - cameraPos.z);
//        int color = getColor(baseColor, useRandomColor, whiteOnSpawn);
//        if (actualType == ParticleType.CUBE_3D) {
//            renderCube3D(matrices, immediate, relX, relY, relZ, cachedAlpha, color, globalRotation, cameraYaw, cameraPitch, glowSize);
//        } else {
//            renderTextured(matrices, immediate, relX, relY, relZ, cachedAlpha, color, cameraYaw, cameraPitch, glowSize, whiteCenter);
//        }
//    }
//
//    private void renderCube3D(PoseStack matrices, MultiBufferSource immediate, float relX, float relY, float relZ, float alpha, int color, float globalRotation, float cameraYaw, float cameraPitch, float glowSize) {
//        float cubeSize = size * 0.5F;
//        matrices.pushPose();
//        matrices.translate(relX, relY, relZ);
//        matrices.mulPose(Axis.YP.rotationDegrees(globalRotation + phase));
//        matrices.mulPose(Axis.XP.rotationDegrees(globalRotation * 0.5F));
//        Matrix4f mat = matrices.last().pose();
//        ParticleRenderer.drawCube(immediate.getBuffer(ParticleRenderer.getQuadsLayer()), mat, ColorUtil.multAlpha(color, alpha * 0.2F), cubeSize);
//        ParticleRenderer.drawLines(immediate.getBuffer(ParticleRenderer.getLinesLayer()), mat, ColorUtil.multAlpha(color, alpha * 0.4F), cubeSize);
//        matrices.popPose();
//        matrices.pushPose();
//        matrices.translate(relX, relY, relZ);
//        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
//        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
//        Matrix4f gMat = matrices.last().pose();
//        ParticleRenderer.drawGlow(immediate.getBuffer(ParticleRenderer.getGlowLayer()), gMat, color, (int) (80 * alpha), cubeSize * glowSize);
//        ParticleRenderer.drawGlow(immediate.getBuffer(ParticleRenderer.getGlowLayerSecondary()), gMat, color, (int) (140 * alpha), cubeSize * (glowSize / 3.0F));
//        matrices.popPose();
//    }
//
//    private void renderTextured(PoseStack matrices, MultiBufferSource immediate, float relX, float relY, float relZ, float alpha, int color, float cameraYaw, float cameraPitch, float glowSize, boolean whiteCenter) {
//        if (texture == null) return;
//        int r = (color >> 16) & 255;
//        int g = (color >> 8) & 255;
//        int b = color & 255;
//        int a = (int) (255 * alpha);
//        float tSize = size * 0.5F;
//        matrices.pushPose();
//        matrices.translate(relX, relY, relZ);
//        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
//        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
//        matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
//        Matrix4f mat = matrices.last().pose();
//        VertexConsumer buffer = immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(texture));
//        float h = tSize / 2.0F;
//        buffer.addVertex(mat, -h, -h, 0).setUv(0, 0).setColor(r, g, b, a);
//        buffer.addVertex(mat, -h, h, 0).setUv(0, 1).setColor(r, g, b, a);
//        buffer.addVertex(mat, h, h, 0).setUv(1, 1).setColor(r, g, b, a);
//        buffer.addVertex(mat, h, -h, 0).setUv(1, 0).setColor(r, g, b, a);
//        if (whiteCenter) {
//            float cs = h * 0.5F;
//            int wa = (int) (200 * alpha);
//            buffer.addVertex(mat, -cs, -cs, 0.001F).setUv(0, 0).setColor(255, 255, 255, wa);
//            buffer.addVertex(mat, -cs, cs, 0.001F).setUv(0, 1).setColor(255, 255, 255, wa);
//            buffer.addVertex(mat, cs, cs, 0.001F).setUv(1, 1).setColor(255, 255, 255, wa);
//            buffer.addVertex(mat, cs, -cs, 0.001F).setUv(1, 0).setColor(255, 255, 255, wa);
//        }
//        matrices.popPose();
//        matrices.pushPose();
//        matrices.translate(relX, relY, relZ);
//        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
//        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
//        Matrix4f gMat = matrices.last().pose();
//        ParticleRenderer.drawGlow(immediate.getBuffer(LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_BLOOM)), gMat, color, (int) (80 * alpha), tSize * glowSize * 0.5F);
//        matrices.popPose();
//    }
//
//    public boolean isFadingOut() {
//        return this.fadingOut;
//    }
//
//    public void setSize(final float size) {
//        this.size = size;
//    }
//
//    public enum ParticleType {
//        CUBE_3D,
//        CROWN,
//        CUBE_BLAST,
//        DOLLAR,
//        HEART,
//        LIGHTNING,
//        LINE,
//        RHOMBUS,
//        SNOWFLAKE,
//        STAR,
//        STAR_ALT,
//        TRIANGLE,
//        CREST,
//        CUBE,
//        DED,
//        GLOW,
//        FLARE,
//        LIGHT,
//        MAGIC,
//        MAGIC2,
//        SPARK,
//        SPARK2,
//        STAR2,
//        STAR3,
//        SYMBOL,
//        TRACE1,
//        TRACE2,
//        TWIRL1,
//        TWIRL2,
//        SNOWBAG1,
//        SNOWBLAST1,
//        SNOWBRICH1, RANDOM
//    }
//}
