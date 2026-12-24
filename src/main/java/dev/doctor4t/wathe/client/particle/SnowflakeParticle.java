package dev.doctor4t.wathe.client.particle;

import dev.doctor4t.wathe.config.datapack.MapEnhancementsConfiguration.SnowParticlesConfig;
import dev.doctor4t.wathe.game.GameConstants;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.*;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.util.math.MathHelper;
import org.joml.Quaternionf;

public class SnowflakeParticle extends SpriteBillboardParticle {
    private final float yRand;
    private final float zRand;
    private SnowParticlesConfig natural;
    private float heading, fall, drift, period;

    // 由自然雪生成器在工厂创建后、首次 tick 前调用。显式选择模式，不能用 X 速度猜测：
    // 自然雪允许完全垂直下落，而高速列车雪碰撞后 X 速度也可能恰好归零。
    void startNatural(SnowParticlesConfig config) {
        natural = config;
        heading = random.nextFloat() * MathHelper.TAU;
        period = .028F + random.nextFloat() * .03F;
        fall = config.staticFallSpeed() * (.7F + random.nextFloat() * .6F);
        drift = config.staticDriftStrength() * random.nextFloat();
        maxAge = GameConstants.STATIC_SNOW_LIFETIME - random.nextInt(60);
        scale *= .65F;
    }

    boolean outside(double px, double py, double pz, double radius, double height) {
        return Math.abs(x - px) > radius || Math.abs(z - pz) > radius || Math.abs(y - py) > height;
    }

    private float angleX;
    private float angleY;
    private float angleZ;
    private float prevAngleX;
    private float prevAngleY;
    private float prevAngleZ;
    private final float angleRandX;
    private final float angleRandY;
    private final float angleRandZ;

    public SnowflakeParticle(ClientWorld world, double x, double y, double z, double velocityX, double velocityY, double velocityZ, SpriteProvider spriteProvider) {
        super(world, x, y, z, velocityX, velocityY, velocityZ);

        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.velocityZ = velocityZ;

        this.zRand = world.random.nextFloat() * 2 - 1;
        this.yRand = world.random.nextFloat() * 2 - 1;

        this.angleRandX = (world.random.nextFloat() * 2 - 1) * .1f;
        this.angleRandY = (world.random.nextFloat() * 2 - 1) * .1f;
        this.angleRandZ = (world.random.nextFloat() * 2 - 1) * .1f;

        this.maxAge = 40 + world.random.nextInt(20);
        this.scale = .1f + world.random.nextFloat() * .1f;
        this.alpha = 0f;

        this.setSprite(spriteProvider.getSprite(world.random));
    }

    public ParticleTextureSheet getType() {
        return natural == null ? ParticleTextureSheet.PARTICLE_SHEET_OPAQUE : ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    protected int getBrightness(float tint) {
        int light = super.getBrightness(tint);
        // 夜晚的原版天光会把雪片压成近黑色。仅给自然雪设置局部亮度下限，保留天空光与更亮的灯光。
        return natural == null ? light : (light & 0xFFFF0000) | Math.max(light & 0xFFFF, 13 << 4);
    }

    @Override
    public void tick() {
        if (natural != null) {
            // 随机初相和缓慢转向使各片雪的水平运动彼此独立。速度按逻辑 tick 更新，
            // 渲染只负责位置和角度插值，转动视角、跑动和帧率均不改变雪花轨迹。
            float t = age * period;
            float theta = heading + MathHelper.sin(t * .47F + yRand * 3) * .9F;
            float sway = natural.staticSwayStrength();
            velocityX = drift * MathHelper.cos(theta) + sway * MathHelper.sin(t + zRand * 3);
            velocityZ = drift * MathHelper.sin(theta) + sway * MathHelper.cos(t * 1.28F + yRand * 3);
            velocityY = -fall * (1 + .16F * MathHelper.sin(t + heading));
        }
        super.tick();
        if (natural != null) {
            alpha = MathHelper.clamp(Math.min(age, maxAge - age) / 14F, 0, .88F);
        } else {
            // 定向雪维持原有的列车速度和横向扰动。
            this.alpha += 0.01f;
            float v = .2f;
            float delta = MinecraftClient.getInstance().getRenderTickCounter().getTickDelta(true);
            this.velocityZ = Math.sin(this.zRand + this.age / 2f + delta) * v;
            this.velocityY = -.1f + Math.sin(this.yRand + this.age / 2f + delta) * v;
        }

        this.prevAngleX = angleX;
        this.prevAngleY = angleY;
        this.prevAngleZ = angleZ;

        this.angleX += angleRandX;
        this.angleY += angleRandY;
        this.angleZ += angleRandZ;

        if (this.onGround || (natural == null && this.velocityX == 0)) {
            this.markDead();
        }
    }

    @Override
    public void buildGeometry(VertexConsumer vertexConsumer, Camera camera, float tickDelta) {
        Quaternionf quaternionf = new Quaternionf();
        this.getRotator().setRotation(quaternionf, camera, tickDelta);
        quaternionf.rotateXYZ(
                MathHelper.lerp(tickDelta, this.prevAngleX, this.angleX),
                MathHelper.lerp(tickDelta, this.prevAngleY, this.angleY),
                MathHelper.lerp(tickDelta, this.prevAngleZ, this.angleZ)
        );

        this.method_60373(vertexConsumer, camera, quaternionf, tickDelta);
    }

    @Environment(EnvType.CLIENT)
    public static class Factory implements ParticleFactory<SimpleParticleType> {
        private final SpriteProvider spriteProvider;

        public Factory(SpriteProvider spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        @Override
        public Particle createParticle(SimpleParticleType parameters, ClientWorld world, double x, double y, double z, double velocityX, double velocityY, double velocityZ) {
            return new SnowflakeParticle(world, x, y, z, velocityX, velocityY, velocityZ, this.spriteProvider);
        }
    }
}
