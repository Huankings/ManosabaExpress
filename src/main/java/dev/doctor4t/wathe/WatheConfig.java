package dev.doctor4t.wathe;

import dev.doctor4t.ratatouille.client.util.OptionLocker;
import dev.doctor4t.wathe.client.WatheClient;
import eu.midnightdust.lib.config.MidnightConfig;
import net.minecraft.client.MinecraftClient;

public class WatheConfig extends MidnightConfig {
    @Entry
    public static boolean ultraPerfMode = false;
    @Entry
    public static boolean disableScreenShake = false;
    @Client
    @Hidden
    @Entry
    public static StaminaHudMode staminaHudMode = StaminaHudMode.FRAMED;
    @Client
    @Hidden
    @Entry
    public static MoodWarningMode moodWarningMode = MoodWarningMode.CONTINUOUS;
    @Client
    @Hidden
    @Entry
    public static PotionHudBackground potionHudBackground = PotionHudBackground.NORMAL;

    public static StaminaHudMode getStaminaHudMode() {
        return staminaHudMode == null ? StaminaHudMode.FRAMED : staminaHudMode;
    }

    public static void setStaminaHudMode(StaminaHudMode mode) {
        staminaHudMode = mode;
        saveHudOptions();
    }

    public static MoodWarningMode getMoodWarningMode() {
        return moodWarningMode == null ? MoodWarningMode.CONTINUOUS : moodWarningMode;
    }

    public static void setMoodWarningMode(MoodWarningMode mode) {
        // 辅助功能和管理员同步共用同一份本机偏好。重复下发同一个值时无需再次写盘。
        if (moodWarningMode != mode) {
            moodWarningMode = mode;
            saveHudOptions();
        }
    }

    public static PotionHudBackground getPotionHudBackground() {
        return potionHudBackground == null ? PotionHudBackground.NORMAL : potionHudBackground;
    }

    public static void setPotionHudBackground(PotionHudBackground mode) {
        if (potionHudBackground != mode) {
            potionHudBackground = mode;
            saveHudOptions();
        }
    }

    private static void saveHudOptions() {
        // 使用 MidnightConfig 的写盘实现。WatheConfig.writeChanges 还会重设视距，只供原配置界面使用。
        new MidnightConfig() {}.writeChanges(Wathe.MOD_ID);
    }

    public enum PotionHudBackground {
        NORMAL("normal"),
        TRANSPARENT("transparent");

        private final String id;

        PotionHudBackground(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "wathe.potion_hud_background." + id;
        }
    }

    public enum MoodWarningMode {
        CONTINUOUS("continuous"),
        RANDOM("random");

        private final String id;

        MoodWarningMode(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public String translationKey() {
            return "wathe.mood_warning." + id;
        }
    }

    public enum StaminaHudMode {
        OFF("off"),
        BORDERLESS("borderless"),
        FRAMED("framed");

        private final String id;

        StaminaHudMode(String id) {
            this.id = id;
        }

        public String translationKey() {
            return "wathe.stamina_hud." + this.id;
        }
    }

    @Override
    public void writeChanges(String modid) {
        super.writeChanges(modid);

        int lockedRenderDistance = WatheClient.getLockedRenderDistance(ultraPerfMode);
        OptionLocker.overrideOption("renderDistance", lockedRenderDistance);

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options != null) {
            client.options.viewDistance.setValue(lockedRenderDistance);
        }
    }
}
