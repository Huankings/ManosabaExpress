package dev.doctor4t.wathe.cca;

import dev.doctor4t.wathe.Wathe;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.scoreboard.Scoreboard;
import org.ladysnake.cca.api.v3.component.ComponentKey;
import org.ladysnake.cca.api.v3.component.ComponentRegistry;
import org.ladysnake.cca.api.v3.component.sync.AutoSyncedComponent;

/** 欢迎公告的全服配色。只同步这两个开关，职业原色仍取自公告本身，绝不改写职业注册表。 */
public final class WelcomeColorComponent implements AutoSyncedComponent {
    public static final ComponentKey<WelcomeColorComponent> KEY =
            ComponentRegistry.getOrCreate(Wathe.id("welcome_color"), WelcomeColorComponent.class);

    private final Scoreboard scoreboard;
    private boolean role = true;
    private boolean goal = true;

    public WelcomeColorComponent(Scoreboard scoreboard) {
        this.scoreboard = scoreboard;
    }

    public boolean mixRole() {
        return role;
    }

    public boolean mixGoal() {
        return goal;
    }

    /** 由服务端指令写入。客户端通过 CCA 的首次同步和后续变更同步读取，换地图或换职业不重置。 */
    public void set(boolean role, boolean goal) {
        if (this.role == role && this.goal == goal) return;
        this.role = role;
        this.goal = goal;
        KEY.sync(scoreboard);
    }

    @Override
    public void readFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        // 旧存档没有这两个键，逐项回退到原有的混色表现；显式保存的 false 必须可跨重启保留。
        role = !tag.contains("Role") || tag.getBoolean("Role");
        goal = !tag.contains("Goal") || tag.getBoolean("Goal");
    }

    @Override
    public void writeToNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registries) {
        tag.putBoolean("Role", role);
        tag.putBoolean("Goal", goal);
    }
}
