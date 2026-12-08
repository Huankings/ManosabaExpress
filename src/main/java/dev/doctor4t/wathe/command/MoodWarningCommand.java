package dev.doctor4t.wathe.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.doctor4t.wathe.WatheConfig.MoodWarningMode;
import dev.doctor4t.wathe.util.MoodWarningModePayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.List;

public final class MoodWarningCommand {
    private MoodWarningCommand() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        LiteralArgumentBuilder<ServerCommandSource> command = CommandManager.literal("wathe:moodwarning")
                .requires(source -> source.hasPermissionLevel(2));
        for (MoodWarningMode mode : MoodWarningMode.values()) {
            command.then(CommandManager.literal(mode.id())
                    .then(CommandManager.literal("self").executes(context -> setSelf(context.getSource(), mode)))
                    .then(CommandManager.literal("global").executes(context -> setGlobal(context.getSource(), mode))));
        }
        dispatcher.register(command);
    }

    private static int setSelf(ServerCommandSource source, MoodWarningMode mode) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        if (!sendMode(player, new MoodWarningModePayload(mode))) {
            source.sendError(Text.translatable("command.wathe.mood_warning.unsupported"));
            return 0;
        }
        source.sendFeedback(() -> Text.translatable("command.wathe.mood_warning.self",
                Text.translatable(mode.translationKey())), false);
        return 1;
    }

    private static int setGlobal(ServerCommandSource source, MoodWarningMode mode) {
        MoodWarningModePayload payload = new MoodWarningModePayload(mode);
        // 全服指令只给当前在线玩家各发一次。服务端无需保存偏好或在玩家重连时再次覆盖。
        List<ServerPlayerEntity> players = source.getServer().getPlayerManager().getPlayerList();
        int sent = 0;
        for (ServerPlayerEntity player : players) {
            if (sendMode(player, payload)) {
                sent++;
            }
        }
        int delivered = sent;
        int skipped = players.size() - sent;
        source.sendFeedback(() -> Text.translatable("command.wathe.mood_warning.global",
                Text.translatable(mode.translationKey()), delivered, skipped), false);
        return sent;
    }

    private static boolean sendMode(ServerPlayerEntity player, MoodWarningModePayload payload) {
        // 旧客户端可能还没有注册此包，跳过并计入命令反馈。
        if (!ServerPlayNetworking.canSend(player, MoodWarningModePayload.ID)) {
            return false;
        }
        ServerPlayNetworking.send(player, payload);
        return true;
    }
}
