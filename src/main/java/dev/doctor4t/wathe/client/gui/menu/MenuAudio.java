package dev.doctor4t.wathe.client.gui.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/** 一个客户端音轨实例在标题侧页面间共用，资源重载时由 SoundManager 回收。 */
final class MenuAudio {
    private static final SoundEvent THEME = SoundEvent.of(Identifier.of("wathe", "menu.theme"));
    private Loop playing;
    private int retryAt;
    private int ticks;
    private boolean ownedTitleMusic;

    void tick(MinecraftClient client, boolean atMenu, int volume) {
        ticks++;
        if (atMenu) {
            if (!ownedTitleMusic) {
                client.getMusicTracker().stop();
            }
        }
        ownedTitleMusic = atMenu;
        float target = atMenu ? (float) Math.pow(volume / 100.0, 1.2) * 0.49F : 0;
        if (playing != null && !client.getSoundManager().isPlaying(playing) && ticks >= retryAt) {
            playing = null;
        }
        if (playing == null && target > 0 && ticks >= retryAt) {
            // 音频设备、资源包重载期间可以暂时没有声源，隔一段时间再尝试。
            playing = new Loop(target);
            retryAt = ticks + 20;
            client.getSoundManager().play(playing);
        }
        if (playing != null) {
            playing.target = target;
            if (target == 0 && playing.getVolume() <= 0.005F) {
                client.getSoundManager().stop(playing);
                playing = null;
                retryAt = ticks;
            }
        }
    }

    private static final class Loop extends MovingSoundInstance {
        private float target;

        Loop(float target) {
            // 独立菜单滑块乘原版主音量，当前整合包的原版音乐分类音量为 0。
            super(THEME, SoundCategory.MASTER, Random.create());
            this.target = target;
            volume = 0.01F;
            repeat = true;
            repeatDelay = 0;
            relative = true;
            attenuationType = SoundInstance.AttenuationType.NONE;
        }

        @Override
        public void tick() {
            volume = MathHelper.lerp(0.35F, volume, target);
        }
    }
}
