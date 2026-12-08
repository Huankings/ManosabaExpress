package dev.doctor4t.wathe.client.gui.menu;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.math.MathHelper;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** 单独保存菜单选项。低配档仅影响这一套二维绘制。 */
final class MenuPreferences {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("wathe-menu.json");

    boolean lowDetail;
    boolean reducedMotion;
    int music = 45;
    int lastMusic = 45;
    private transient long saveAt;

    static MenuPreferences load() {
        if (Files.isRegularFile(FILE)) {
            try (var reader = Files.newBufferedReader(FILE)) {
                MenuPreferences preferences = GSON.fromJson(reader, MenuPreferences.class);
                if (preferences != null) {
                    preferences.music = MathHelper.clamp(preferences.music, 0, 100);
                    preferences.lastMusic = MathHelper.clamp(preferences.lastMusic, 1, 100);
                    return preferences;
                }
            } catch (IOException | RuntimeException exception) {
                LOGGER.warn("无法读取 Wathe 菜单配置，将使用默认菜单选项", exception);
            }
        }
        return new MenuPreferences();
    }

    void setVolume(int value) {
        music = value;
        if (music > 0) {
            lastMusic = music;
        }
        changed();
    }

    void changed() {
        // 拖动时声音立即更新，文件写入合并到拖动后的空闲时间。
        saveAt = MenuTheme.now() + 500;
    }

    void tick(long now) {
        if (saveAt != 0 && now >= saveAt) {
            save();
        }
    }

    void save() {
        if (saveAt == 0) {
            return;
        }
        saveAt = 0;
        Path temporary = FILE.resolveSibling("wathe-menu.json.tmp");
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(temporary, GSON.toJson(this));
            Files.move(temporary, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            LOGGER.warn("无法保存 Wathe 菜单配置", exception);
        }
    }
}
