package dev.doctor4t.wathe.api.client.mood;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.mood.PlayerMoodTypeApi;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.cca.PlayerMoodComponent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.texture.Sprite;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * 心情 HUD 每一帧渲染时提供给扩展模组的只读上下文。
 *
 * <p>扩展职业不应该再去 shadow {@code MoodRenderer} 的静态字段；
 * 需要判断当前玩家、职业、心情值、任务状态、HUD 位移/透明度时，都从这个上下文读取。
 */
@Environment(EnvType.CLIENT)
public record MoodHudContext(
        PlayerEntity player,
        TextRenderer textRenderer,
        DrawContext drawContext,
        RenderTickCounter tickCounter,
        GameWorldComponent gameWorld,
        PlayerMoodComponent moodComponent,
        Role role,
        float previousMood,
        float moodRender,
        float moodAlpha,
        float moodOffset,
        float moodTextWidth,
        float warningProgress,
        float shakeX,
        float shakeY
) {
    /**
     * 当前玩家经过动态 resolver 后的有效心情类型。
     *
     * <p>扩展 HUD 不应再直接读取 {@code role().getMoodType()}：职业原始类型可能已经被词条或临时状态转换，
     * 而 Wathe 的服务端任务、心情下降和精神崩溃均以这个有效类型为准。</p>
     */
    public Role.MoodType effectiveMoodType() {
        return PlayerMoodTypeApi.resolveMoodType(this.player, this.role, this.moodComponent);
    }

    /**
     * 是否存在服务端当前仍然同步在组件里的活跃心情任务。
     *
     * <p>注意它不包含 MoodRenderer 内部的淡出 renderer。
     * 也就是说任务刚完成、文字和心情条还在播放收尾淡出时，这里已经会返回 false。
     * 如果扩展职业希望保留 Wathe 原本“任务完成后先拉回默认长度再淡出”的假心情条动画，
     * 不应该直接用这个方法控制 bar 可见性，而应该让 {@link MoodHudStyle} 使用默认的 HUD alpha 可见条件。
     */
    public boolean hasMoodTasks() {
        return !this.moodComponent.tasks.isEmpty();
    }

    /**
     * 旧版自绘回调使用的整数宽度。连续条尾可改用浮点宽度或样式构建器的颜色接口。
     */
    public int moodBarWidth() {
        return Math.round(moodBarWidthExact());
    }

    public float moodBarWidthExact() {
        return Math.max(0f, moodBarFullWidth() * this.moodRender);
    }

    public float moodBarFullWidth() {
        return Math.max(1f, this.moodTextWidth - 8f);
    }

    /**
     * 在心情图标原点绘制 GUI 图集里的一张独立帧。动画使用图集拆帧后，
     * 帧与底图可在一次 HUD 批处理内绘制，透明过渡也无需切换全局着色颜色。
     */
    public void drawIconSprite(Identifier spriteId, float alpha) {
        if (alpha <= 0f) {
            return;
        }
        Sprite sprite = this.drawContext.guiAtlasManager.getSprite(spriteId);
        this.drawContext.drawSprite(5, 6, 0, 14, 17, sprite, 1f, 1f, 1f, MathHelper.clamp(alpha, 0f, 1f));
    }

    /**
     * 在心情图标原点绘制纵向帧表的一帧。传入完整纹理路径，由调用方控制帧索引和透明度，
     * 使一次性动画和对帧混合的叠层能使用渲染时钟。
     */
    public void drawIconFrame(Identifier texture, int frame, int frameCount, float alpha) {
        if (frame < 0 || frame >= frameCount || alpha <= 0f) {
            return;
        }
        // 沿用原先仇杀客的像素裁剪入口。源矩形与目标矩形都是 14×17，纵向帧宽高由原版 API 计算。
        float[] shaderColor = RenderSystem.getShaderColor().clone();
        RenderSystem.enableBlend();
        try {
            this.drawContext.setShaderColor(shaderColor[0], shaderColor[1], shaderColor[2],
                    shaderColor[3] * MathHelper.clamp(alpha, 0f, 1f));
            this.drawContext.drawTexture(texture, 5, 6, 0f, frame * 17f, 14, 17, 14, frameCount * 17);
        } finally {
            this.drawContext.setShaderColor(shaderColor[0], shaderColor[1], shaderColor[2], shaderColor[3]);
            RenderSystem.disableBlend();
        }
    }
}
