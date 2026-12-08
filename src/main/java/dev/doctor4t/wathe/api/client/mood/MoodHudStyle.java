package dev.doctor4t.wathe.api.client.mood;

import dev.doctor4t.wathe.Wathe;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.DoubleToIntFunction;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/**
 * 一个职业的普通心情 HUD 样式。
 *
 * <p>这里刻意只描述“画什么”和“心情条怎么画”，而不暴露 Wathe 内部动画状态写法。
 * 位移、透明度、警告抖动、箭头进出场这些公共行为仍由 Wathe 统一处理。
 */
@Environment(EnvType.CLIENT)
public final class MoodHudStyle {
    private static final Identifier DEFAULT_ARROW_UP = Wathe.id("hud/arrow_up");
    private static final Identifier DEFAULT_ARROW_DOWN = Wathe.id("hud/arrow_down");

    private final SpriteProvider spriteProvider;
    private final SpriteProvider arrowUpProvider;
    private final SpriteProvider arrowDownProvider;
    private final IconRenderer iconRenderer;
    private final OverlayProvider overlayProvider;
    private final IconRenderer overlayRenderer;
    private final BarRenderer barRenderer;
    private final BarVisibility barVisibility;
    private final boolean renderArrows;
    private final boolean renderWarningText;

    private MoodHudStyle(Builder builder) {
        this.spriteProvider = Objects.requireNonNull(builder.spriteProvider, "spriteProvider");
        this.arrowUpProvider = Objects.requireNonNull(builder.arrowUpProvider, "arrowUpProvider");
        this.arrowDownProvider = Objects.requireNonNull(builder.arrowDownProvider, "arrowDownProvider");
        this.iconRenderer = builder.iconRenderer;
        this.overlayProvider = Objects.requireNonNull(builder.overlayProvider, "overlayProvider");
        this.overlayRenderer = builder.overlayRenderer;
        this.barRenderer = builder.barRenderer;
        this.barVisibility = Objects.requireNonNull(builder.barVisibility, "barVisibility");
        this.renderArrows = builder.renderArrows;
        this.renderWarningText = builder.renderWarningText;
    }

    public static Builder builder(SpriteProvider spriteProvider) {
        return new Builder(spriteProvider);
    }

    public static Builder builder(Identifier sprite) {
        return new Builder(context -> sprite);
    }

    public @Nullable Identifier sprite(MoodHudContext context) {
        return this.spriteProvider.getSprite(context);
    }

    public @Nullable Identifier arrowUp(MoodHudContext context) {
        return this.arrowUpProvider.getSprite(context);
    }

    public @Nullable Identifier arrowDown(MoodHudContext context) {
        return this.arrowDownProvider.getSprite(context);
    }

    public List<Identifier> overlays(MoodHudContext context) {
        return this.overlayProvider.getOverlays(context);
    }

    public @Nullable IconRenderer iconRenderer() {
        return this.iconRenderer;
    }

    public @Nullable IconRenderer overlayRenderer() {
        return this.overlayRenderer;
    }

    public @Nullable BarRenderer barRenderer() {
        return this.barRenderer;
    }

    public boolean shouldRenderBar(MoodHudContext context) {
        return this.barRenderer != null && this.barVisibility.shouldRender(context);
    }

    public boolean renderArrows() {
        return this.renderArrows;
    }

    public boolean renderWarningText() {
        return this.renderWarningText;
    }

    @FunctionalInterface
    public interface SpriteProvider {
        @Nullable Identifier getSprite(MoodHudContext context);
    }

    @FunctionalInterface
    public interface OverlayProvider {
        List<Identifier> getOverlays(MoodHudContext context);
    }

    @FunctionalInterface
    public interface IconRenderer {
        void render(MoodHudContext context);
    }

    @FunctionalInterface
    public interface BarRenderer {
        void render(MoodHudContext context, int width, float alpha);
    }

    @FunctionalInterface
    public interface BarVisibility {
        boolean shouldRender(MoodHudContext context);
    }

    public static final class Builder {
        private final SpriteProvider spriteProvider;
        private SpriteProvider arrowUpProvider = context -> DEFAULT_ARROW_UP;
        private SpriteProvider arrowDownProvider = context -> DEFAULT_ARROW_DOWN;
        private IconRenderer iconRenderer = null;
        private OverlayProvider overlayProvider = context -> List.of();
        private IconRenderer overlayRenderer = null;
        private BarRenderer barRenderer = null;
        private BarVisibility barVisibility = context -> context.moodAlpha() > 0.0F;
        private boolean renderArrows = false;
        private boolean renderWarningText = true;

        private Builder(SpriteProvider spriteProvider) {
            this.spriteProvider = spriteProvider;
        }

        public Builder arrows() {
            this.renderArrows = true;
            return this;
        }

        public Builder arrows(Identifier arrowUp, Identifier arrowDown) {
            this.arrowUpProvider = context -> arrowUp;
            this.arrowDownProvider = context -> arrowDown;
            this.renderArrows = true;
            return this;
        }

        public Builder arrows(SpriteProvider arrowUpProvider, SpriteProvider arrowDownProvider) {
            this.arrowUpProvider = arrowUpProvider;
            this.arrowDownProvider = arrowDownProvider;
            this.renderArrows = true;
            return this;
        }

        public Builder overlays(OverlayProvider overlayProvider) {
            this.overlayProvider = overlayProvider;
            return this;
        }

        /** 按帧自绘叠层，坐标原点和绘制顺序与 overlays 一致。 */
        public Builder overlay(IconRenderer overlayRenderer) {
            this.overlayRenderer = overlayRenderer;
            return this;
        }

        public Builder icon(IconRenderer iconRenderer) {
            this.iconRenderer = iconRenderer;
            return this;
        }

        public Builder barColor(int rgb) {
            return barColor(context -> rgb);
        }

        /** 每帧只由职业决定 RGB，精确宽度与淡入淡出统一交给 Wathe。 */
        public Builder barColor(ToIntFunction<MoodHudContext> color) {
            this.barRenderer = (context, legacyWidth, alpha) -> {
                int rgb = color.applyAsInt(context);
                MoodHudBar.draw(context.drawContext(), context.moodBarWidthExact(), context.moodBarFullWidth(),
                        rgb, rgb, alpha);
            };
            return this;
        }

        public Builder hsvMoodBar() {
            return barColor(context -> MathHelper.hsvToRgb(context.moodRender() / 3.0F, 1f, 1f));
        }

        /** 每帧获取一次颜色函数，按可见进度内的 0~1 位置取样。 */
        public Builder barGradient(Function<MoodHudContext, DoubleToIntFunction> colors) {
            this.barRenderer = (context, legacyWidth, alpha) -> MoodHudBar.drawGradient(context, alpha, colors.apply(context));
            return this;
        }

        /** 兼容沿用整数宽度的自绘条。新样式优先使用 barColor 或 barGradient。 */
        public Builder bar(BarRenderer barRenderer) {
            this.barRenderer = barRenderer;
            return this;
        }

        public Builder barVisibleWhen(BarVisibility barVisibility) {
            this.barVisibility = barVisibility;
            return this;
        }

        public Builder hideWarningText() {
            this.renderWarningText = false;
            return this;
        }

        public MoodHudStyle build() {
            return new MoodHudStyle(this);
        }
    }
}
