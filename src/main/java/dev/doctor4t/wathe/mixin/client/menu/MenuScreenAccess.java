package dev.doctor4t.wathe.mixin.client.menu;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackListWidget;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.world.level.storage.LevelSummary;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.concurrent.CompletableFuture;

/** 仅用于读取原版父页和选择数据，由原版控件执行实际选择与应用。 */
public final class MenuScreenAccess {
    private MenuScreenAccess() {
    }

    @Mixin(MultiplayerScreen.class)
    public interface Multiplayer {
        @Accessor("parent")
        Screen wathe$parent();

        @Accessor("serverListWidget")
        MultiplayerServerListWidget wathe$servers();
    }

    @Mixin(ConfirmScreen.class)
    public interface Confirmation {
        @Invoker("getTitleY")
        int wathe$confirmTitleY();
    }

    @Mixin(OptionsScreen.class)
    public interface OptionsParent {
        @Accessor("parent")
        Screen wathe$optionsParent();
    }

    @Mixin(SelectWorldScreen.class)
    public interface Worlds {
        @Accessor("parent")
        Screen wathe$parent();

        @Accessor("levelList")
        WorldListWidget wathe$worlds();

        @Accessor("searchBox")
        TextFieldWidget wathe$search();
    }

    @Mixin(WorldListWidget.class)
    public interface WorldList {
        @Accessor("levelsFuture")
        CompletableFuture<?> wathe$levels();
    }

    @Mixin(WorldListWidget.WorldEntry.class)
    public interface WorldEntry {
        @Accessor("level")
        LevelSummary wathe$level();
    }

    @Mixin(PackScreen.class)
    public interface Packs {
        @Accessor("availablePackList")
        PackListWidget wathe$available();

        @Accessor("selectedPackList")
        PackListWidget wathe$selected();
    }
}
