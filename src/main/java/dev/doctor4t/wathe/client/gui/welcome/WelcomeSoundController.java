package dev.doctor4t.wathe.client.gui.welcome;

import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.index.WatheSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.sound.SoundCategory;

/** 仅跟踪本次公告发出的声音，避免转职时按分类停止其它 HUD、环境或结算音效。 */
final class WelcomeSoundController {
    private final SoundInstance[] piano = new SoundInstance[4];
    private SoundInstance riser;
    private int attempts;
    private int nextAttempt = WelcomeAnimation.RISER;

    void tick(MinecraftClient client, int tick) {
        if (tick < WelcomeAnimation.RISER || tick > WelcomeAnimation.STINGER) return;
        SoundManager manager = client.getSoundManager();
        // 原来的世界坐标声源在玩家缺失时直接跳过；主音量为零时原版还会 stopAll。
        // 用非空间化 UI 实例，保留三个音高和最终独立收尾音。玩家主动静音期间不缓存待补的提示音。
        if (client.options.getSoundVolume(SoundCategory.MASTER) <= 0) {
            nextAttempt = Integer.MAX_VALUE;
            return;
        }
        if (tick >= nextAttempt && tick <= WelcomeAnimation.FIRST + 10 && attempts < 2
                && !WatheClient.isRoundFadeMuted() && client.player != null) {
            // 原版对已停止的声源仍可能保留 20 tick 记录。首拍前后每 4 tick 检查一次，
            // 确认失效才补播一次；不把音频开头的低响度误判为失败，也不在第二拍后补旧前奏。
            if (riser != null && manager.isPlaying(riser)) {
                nextAttempt = tick + 4;
            } else {
                if (riser != null) manager.stop(riser);
                riser = PositionedSoundInstance.master(WatheSounds.UI_RISER, 1, 1);
                manager.play(riser);
                attempts++;
                nextAttempt = tick + 4;
            }
        }
        for (int i = 0; i < piano.length; i++) {
            if (tick != (i == 3 ? WelcomeAnimation.STINGER : WelcomeAnimation.beat(i))) continue;
            piano[i] = i == 3 ? PositionedSoundInstance.master(WatheSounds.UI_PIANO_STINGER, 1, 1)
                    : PositionedSoundInstance.master(WatheSounds.UI_PIANO, 1.25F + .25F * i, 1);
            manager.play(piano[i]);
        }
    }

    boolean playing(SoundManager manager) {
        if (riser != null && manager.isPlaying(riser)) return true;
        for (SoundInstance note : piano) if (note != null && manager.isPlaying(note)) return true;
        return false;
    }

    void stop(SoundManager manager) {
        if (riser != null) manager.stop(riser);
        for (SoundInstance note : piano) if (note != null) manager.stop(note);
    }
}
