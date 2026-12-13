package dev.doctor4t.wathe.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.doctor4t.wathe.cca.WelcomeColorComponent;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;

/** /wathe welcomeColor [role|goal] [true|false]，同时提供与现有 Wathe 指令一致的命名空间写法。 */
public final class WelcomeColorCommand {
    private WelcomeColorCommand() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("wathe").then(command("welcomeColor")));
        dispatcher.register(command("wathe:welcomeColor"));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> command(String name) {
        return CommandManager.literal(name)
                .requires(source -> source.hasPermissionLevel(2))
                .executes(context -> report(context.getSource(), false))
                .then(toggle("role", true))
                .then(toggle("goal", false));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> toggle(String name, boolean role) {
        return CommandManager.literal(name)
                .executes(context -> report(context.getSource(), false))
                .then(CommandManager.argument("enabled", BoolArgumentType.bool()).executes(context -> {
                    ServerCommandSource source = context.getSource();
                    // 从全服 scoreboard 只改选中项，不受执行者维度、地图投票或当前对局影响。
                    WelcomeColorComponent colors = WelcomeColorComponent.KEY.get(source.getServer().getScoreboard());
                    boolean enabled = BoolArgumentType.getBool(context, "enabled");
                    colors.set(role ? enabled : colors.mixRole(), role ? colors.mixGoal() : enabled);
                    return report(source, true);
                }));
    }

    private static int report(ServerCommandSource source, boolean changed) {
        WelcomeColorComponent colors = WelcomeColorComponent.KEY.get(source.getServer().getScoreboard());
        source.sendFeedback(() -> Text.literal("全服欢迎公告混色  职业名称=" + (colors.mixRole() ? "开启" : "关闭")
                + "  第三行=" + (colors.mixGoal() ? "开启" : "关闭")), changed);
        return 1;
    }
}
