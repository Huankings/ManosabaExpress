package dev.doctor4t.wathe.api.client.sound;

import dev.doctor4t.ratatouille.client.util.ambience.AmbienceUtil;
import dev.doctor4t.ratatouille.client.util.ambience.BackgroundAmbience;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundEvent;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

/** 客户端条件循环环境音。普通疯魔音乐仍由 PsychoModeClientApi 负责去重和全场音乐让位。 */
@Environment(EnvType.CLIENT)
public final class BackgroundAmbienceApi {
    private BackgroundAmbienceApi() {
    }

    /**
     * 在客户端初始化时为每条环境音注册一次。条件会在尝试启动和声音渐变时反复查询，
     * 只读取传入玩家及其当前世界的同步状态，不在这里发包、扣费或改变游戏状态。
     *
     * @param fadeTicks 沿用 Ratatouille 的渐入和渐出时长，单位为游戏刻
     */
    public static void register(@NotNull SoundEvent sound, @NotNull Predicate<ClientPlayerEntity> condition, int fadeTicks) {
        BackgroundAmbience.PlayPredicate shouldPlay = player -> {
            // 切维度、重生或断线时，旧循环仍可能持有原玩家。先检查归属，避免跨世界读取职业和列车组件。
            MinecraftClient client = MinecraftClient.getInstance();
            return player != null && player == client.player && player.getWorld() == client.world
                    && !player.isRemoved() && condition.test(player);
        };
        AmbienceUtil.registerBackgroundAmbience(new BackgroundAmbience(sound, shouldPlay, fadeTicks) {
            // 与父类的声音实例同寿命，每条注册独立记录。断线不清除此标记，也不缓存玩家或本局的播放条件。
            private boolean instanceCreated;

            @Override
            public boolean tryStarting(ClientPlayerEntity player, SoundManager manager) {
                // Ratatouille 1.4.3 的实例为空时会短路跳过条件，先以音量 1 提交，再到声音 tick 才静音。
                // 必须在首次创建前拦住请求。条件不成立时下个世界 tick 继续检查，允许中途加入正在进行的对局。
                if (!instanceCreated && !shouldPlay.shouldPlay(player)) {
                    return false;
                }

                // 已有实例时父类会自行判断条件和声源状态。避免每刻额外遍历所有玩家，并保留原有重启和渐变。
                boolean started = super.tryStarting(player, manager);
                if (started) {
                    instanceCreated = true;
                }
                return started;
            }
        });
    }
}
