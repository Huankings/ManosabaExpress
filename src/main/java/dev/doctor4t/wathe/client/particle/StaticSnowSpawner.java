package dev.doctor4t.wathe.client.particle;

import dev.doctor4t.wathe.config.datapack.MapEnhancementsConfiguration.SnowParticlesConfig;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.index.WatheParticles;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/** 单个 ClientWorld 的自然雪生成器。仅使用客户端粒子，不发送粒子包或改变世界天气。 */
public final class StaticSnowSpawner {
    private final List<SnowflakeParticle> active = new ArrayList<>();
    private float credit;

    public void clear() {
        active.forEach(Particle::markDead);
        active.clear();
        credit = 0;
    }

    public void tick(MinecraftClient client, ClientPlayerEntity player, SnowParticlesConfig config) {
        // 使用现有粒子工厂，直接取得实例以设置自然运动并在停局时回收。
        // 原 SNOWFLAKE 类型强制显示，因此这里主动遵循玩家的粒子设置并限制密度。
        int target = Math.min(GameConstants.STATIC_SNOW_MAX_LIVE, Math.min(config.count(), 400) * 3);
        target = switch (client.options.getParticles().getValue()) {
            case ALL -> target;
            case DECREASED -> Math.max(1, target / 2);
            case MINIMAL -> Math.max(1, target / 8);
        };
        double radius = MathHelper.clamp(config.spawnRangeZ(), 1, 32);
        double height = MathHelper.clamp(config.spawnRangeY(), 1, 24);
        double x = player.getX(), y = player.getEyeY(), z = player.getZ();
        active.removeIf(flake -> {
            if (flake.outside(x, y, z, radius + 4, height + 4)) flake.markDead();
            return !flake.isAlive();
        });

        // 按约 150 tick 的平均寿命分摊生成量。保留不足一片的小数，室内失败的尝试不积攒到室外。
        credit += target / 150F;
        int attempts = Math.min((int) credit, GameConstants.STATIC_SNOW_MAX_ATTEMPTS);
        credit -= attempts;
        var random = player.getWorld().random;
        for (int i = 0; i < attempts && active.size() < target; i++) {
            // X/Z 对称分布，忽略列车的远端 X 偏移；取样点本身必须露天，室内仍能看见窗外雪。
            double sx = x + (random.nextDouble() * 2 - 1) * radius;
            double sy = y + (random.nextDouble() * 1.25 - .25) * height;
            double sz = z + (random.nextDouble() * 2 - 1) * radius;
            BlockPos pos = BlockPos.ofFloored(sx, sy, sz);
            if (!player.getWorld().isChunkLoaded(pos) || !player.getWorld().isSkyVisible(pos)) continue;
            Particle particle = client.particleManager.addParticle(WatheParticles.SNOWFLAKE, sx, sy, sz, 0, 0, 0);
            if (particle instanceof SnowflakeParticle flake) {
                flake.startNatural(config);
                active.add(flake);
            }
        }
    }
}
