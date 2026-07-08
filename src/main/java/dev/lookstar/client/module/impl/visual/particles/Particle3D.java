package dev.lookstar.client.module.impl.visual.particles;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.lookstar.client.module.impl.visual.worldparticles.ParticleRenderer;
import dev.lookstar.client.render.LookStarRenderPipelines;
import dev.lookstar.client.util.animation.Animation;
import dev.lookstar.client.util.animation.Easing;
import dev.lookstar.client.util.color.ColorUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.concurrent.ThreadLocalRandom;

public class Particle3D {
    private static final Minecraft mc = Minecraft.getInstance();


    private static final ParticleMode[] RANDOM_MODES = {
            ParticleMode.CUBES,
            ParticleMode.CROWN,
            ParticleMode.CUBE_BLAST,
            ParticleMode.DOLLAR,
            ParticleMode.HEART,
            ParticleMode.LIGHTNING,
            ParticleMode.LINE,
            ParticleMode.RHOMBUS,
            ParticleMode.SNOWFLAKE,

            ParticleMode.STAR,
            ParticleMode.STAR_ALT,
            ParticleMode.STAR2,
            ParticleMode.STAR3,

            ParticleMode.TRIANGLE,
            ParticleMode.CREST,
            ParticleMode.CUBE,
            ParticleMode.DED,

            ParticleMode.GLOW,
            ParticleMode.FLARE,
            ParticleMode.LIGHT,

            ParticleMode.MAGIC,
            ParticleMode.MAGIC2,

            ParticleMode.SPARK,
            ParticleMode.SPARK2,

            ParticleMode.SYMBOL,

            ParticleMode.TRACE1,
            ParticleMode.TRACE2,

            ParticleMode.TWIRL1,
            ParticleMode.TWIRL2,

            ParticleMode.SNOWBAG1,
            ParticleMode.SNOWBLAST1,
            ParticleMode.SNOWBRICH1
    };
//    private static final ParticleMode[] RANDOM_MODES = {ParticleMode.CUBES, ParticleMode.CROWN, ParticleMode.CUBE_BLAST, ParticleMode.DOLLAR, ParticleMode.HEART, ParticleMode.LIGHTNING, ParticleMode.LINE, ParticleMode.RHOMBUS, ParticleMode.SNOWFLAKE, ParticleMode.STAR, ParticleMode.STAR_ALT, ParticleMode.TRIANGLE};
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
    private static final Identifier GLOW_BLOOM = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom.png");
    private static final Identifier GLOW_BLOOM_SAMPLE = Identifier.fromNamespaceAndPath("lookstar", "textures/particles/world/bloom_sample.png");
    private final long start;
    private final float phase;
    private final int color;
    private final float scale;
    private final long lifeTimeMs;
    private final Animation alphaAnimation;
    private double x;
    private double y;
    private double z;
    private double lastX;
    private double lastY;
    private double lastZ;
    private double velocityX;
    private double velocityY;
    private double velocityZ;
    private float rotation;
    private float cachedAlpha = 0.0F;
    private long lastAlphaUpdate = 0L;
    private boolean fadingOut = false;
    private float gravityStrength = 0.04F;
    private boolean collidesWithWorld = true;
    private ParticleMode actualMode = ParticleMode.CUBES;
    private GlowMode glowMode = GlowMode.BOTH;
    private boolean spinning = true;
    private boolean physicsEnabled = true;
    private float glowIntensity = 1.0F;


    public void setPhysicsEnabled(boolean enabled) {
        this.physicsEnabled = enabled;
    }


    public Particle3D(Vec3 pos, Vec3 velocity, int color, float scale, float maxAgeSeconds) {
        this.start = System.currentTimeMillis();
        this.phase = (float) (Math.random() * 100.0);
        this.rotation = (float) (Math.random() * 360.0);
        this.x = pos.x;
        this.y = pos.y;
        this.z = pos.z;
        this.lastX = pos.x;
        this.lastY = pos.y;
        this.lastZ = pos.z;
        this.velocityX = velocity.x;
        this.velocityY = velocity.y;
        this.velocityZ = velocity.z;
        this.color = color;
        this.scale = scale;
        this.lifeTimeMs = (long) (maxAgeSeconds * 1000);
        this.alphaAnimation = new Animation(200, Easing.QUAD_IN_OUT);
        this.alphaAnimation.start();
    }

    public Particle3D setGravity(float gravity) {
        this.gravityStrength = gravity;
        return this;
    }

    public Particle3D setCollision(boolean collision) {
        this.collidesWithWorld = collision;
        return this;
    }

    public Particle3D setMode(ParticleMode mode) {
        if (mode == ParticleMode.RANDOM) {
            this.actualMode = RANDOM_MODES[ThreadLocalRandom.current().nextInt(RANDOM_MODES.length)];
        } else {
            this.actualMode = mode;
        }
        return this;
    }

    public void update() {
        long now = System.currentTimeMillis();
        this.lastX = this.x;
        this.lastY = this.y;
        this.lastZ = this.z;
        if (physicsEnabled) {
            this.velocityY -= gravityStrength;
        }
//        this.velocityY -= gravityStrength;
        if (collidesWithWorld && mc.level != null) {
            if (this.isHit(this.x + this.velocityX, this.y, this.z)) {
                this.velocityX *= -0.8;
            } else {
                this.x += this.velocityX;
            }
            if (this.isHit(this.x, this.y + this.velocityY, this.z)) {
                this.velocityX *= 0.999;
                this.velocityZ *= 0.999;
                this.velocityY *= -0.7;
            } else {
                this.y += this.velocityY;
            }
            if (this.isHit(this.x, this.y, this.z + this.velocityZ)) {
                this.velocityZ *= -0.8;
            } else {
                this.z += this.velocityZ;
            }
        } else {
            this.x += this.velocityX;
            this.y += this.velocityY;
            this.z += this.velocityZ;
        }
        this.velocityX *= 0.99;
        this.velocityZ *= 0.99;
        if (spinning) {
            this.rotation += 2.0F;
        }
        if (!fadingOut && now - this.start > lifeTimeMs) {
            fadingOut = true;
            this.alphaAnimation.reverse();
        }
        if (now - this.lastAlphaUpdate > 10L) {
            this.cachedAlpha = (float) this.alphaAnimation.getOutput();
            this.lastAlphaUpdate = now;
        }
    }

    private boolean isHit(double px, double py, double pz) {
        if (mc.level == null) return false;
        BlockPos pos = BlockPos.containing(px, py, pz);
        return mc.level.getBlockState(pos).isCollisionShapeFullBlock(mc.level, pos);
    }

    public boolean isDead() {
        return fadingOut && alphaAnimation.isFinished() && this.cachedAlpha <= 0.01F;
    }

    public float getAlpha() {
        return this.cachedAlpha;
    }

    private Identifier getTexture() {
        return switch (actualMode) {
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
            default -> null;
        };
    }

    public void render(PoseStack matrices, MultiBufferSource immediate, float glowRadius, float partialTicks) {
        float alpha = this.getAlpha();
        if (alpha <= 0.01F) return;
        Vec3 cameraPos = mc.gameRenderer.getMainCamera().position();
        float cameraYaw = mc.gameRenderer.getMainCamera().yRot();
        float cameraPitch = mc.gameRenderer.getMainCamera().xRot();
        double lerpX = Mth.lerp(partialTicks, this.lastX, this.x);
        double lerpY = Mth.lerp(partialTicks, this.lastY, this.y);
        double lerpZ = Mth.lerp(partialTicks, this.lastZ, this.z);
        float relX = (float) (lerpX - cameraPos.x);
        float relY = (float) (lerpY - cameraPos.y);
        float relZ = (float) (lerpZ - cameraPos.z);
        if (actualMode == ParticleMode.CUBES) {
            renderCube(matrices, immediate, relX, relY, relZ, alpha, glowRadius, cameraYaw, cameraPitch);
        } else {
            renderTextured(matrices, immediate, relX, relY, relZ, alpha, glowRadius, cameraYaw, cameraPitch);
        }
    }

    private void renderCube(PoseStack matrices, MultiBufferSource immediate, float relX, float relY, float relZ, float alpha, float glowRadius, float cameraYaw, float cameraPitch) {
        long now = System.currentTimeMillis();
        float rotationAnim = (float) (now % 9000L) / 9000.0F * 360.0F;
        float size = scale * 0.25F;
        float rotY = rotationAnim + this.phase;
        float rotX = rotationAnim * 0.5F;
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(rotY));
        matrices.mulPose(Axis.XP.rotationDegrees(rotX));
        Matrix4f mat = matrices.last().pose();
        ParticleRenderer.drawCube(immediate.getBuffer(ParticleRenderer.getQuadsLayer()), mat, ColorUtil.multAlpha(color, alpha * 0.2F), size);
        ParticleRenderer.drawLines(immediate.getBuffer(ParticleRenderer.getLinesLayer()), mat, ColorUtil.multAlpha(color, alpha * 0.4F), size);
        matrices.popPose();
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
        Matrix4f gMat = matrices.last().pose();
        renderGlowEffect(immediate, gMat, ColorUtil.multAlpha(color, alpha), alpha, size * glowRadius, size * (glowRadius / 3.0F));
        matrices.popPose();
    }

    private void renderTextured(PoseStack matrices, MultiBufferSource immediate, float relX, float relY, float relZ, float alpha, float glowRadius, float cameraYaw, float cameraPitch) {
        Identifier texture = getTexture();
        if (texture == null) return;
        int glowCol = ColorUtil.multAlpha(color, alpha);
        float size = scale * 0.5F;
        int r = (glowCol >> 16) & 255;
        int g = (glowCol >> 8) & 255;
        int b = glowCol & 255;
        int a = (int) (255 * alpha);
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
        if (spinning) matrices.mulPose(Axis.ZP.rotationDegrees(rotation));
        Matrix4f mat = matrices.last().pose();
        RenderType layer = LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(texture);
        VertexConsumer buffer = immediate.getBuffer(layer);
        float half = size / 2.0F;
        buffer.addVertex(mat, -half, -half, 0).setUv(0, 0).setColor(r, g, b, a);
        buffer.addVertex(mat, -half, half, 0).setUv(0, 1).setColor(r, g, b, a);
        buffer.addVertex(mat, half, half, 0).setUv(1, 1).setColor(r, g, b, a);
        buffer.addVertex(mat, half, -half, 0).setUv(1, 0).setColor(r, g, b, a);
        matrices.popPose();
        matrices.pushPose();
        matrices.translate(relX, relY, relZ);
        matrices.mulPose(Axis.YP.rotationDegrees(-cameraYaw));
        matrices.mulPose(Axis.XP.rotationDegrees(cameraPitch));
        Matrix4f gMat = matrices.last().pose();
        renderGlowEffect(immediate, gMat, glowCol, alpha, size * glowRadius * 0.5F, size * glowRadius * 0.2F);
        matrices.popPose();
    }

    private void renderGlowEffect(MultiBufferSource immediate, Matrix4f matrix, int color, float alpha, float sizePrimary, float sizeSecondary) {
        int bloomAlpha = (int) Math.min(255, (80.0F * alpha * glowIntensity));
        int sampleAlpha = (int) Math.min(255, (140.0F * alpha * glowIntensity));
        if (glowMode == GlowMode.BLOOM || glowMode == GlowMode.BOTH) {
            RenderType layerBloom = LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_BLOOM);
            ParticleRenderer.drawGlow(immediate.getBuffer(layerBloom), matrix, color, bloomAlpha, sizePrimary);
        }
        if (glowMode == GlowMode.BLOOM_SAMPLE || glowMode == GlowMode.BOTH) {
            RenderType layerSample = LookStarRenderPipelines.WORLD_PARTICLES_GLOW.apply(GLOW_BLOOM_SAMPLE);
            ParticleRenderer.drawGlow(immediate.getBuffer(layerSample), matrix, color, sampleAlpha, sizeSecondary);
        }
    }

    public void setGlowMode(final GlowMode glowMode) {
        this.glowMode = glowMode;
    }

    public void setSpinning(final boolean spinning) {
        this.spinning = spinning;
    }

    public void setGlowIntensity(final float glowIntensity) {
        this.glowIntensity = glowIntensity;
    }

    public enum ParticleMode {
        CUBES,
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

    public enum GlowMode {
        BLOOM, BLOOM_SAMPLE, BOTH
    }
}
