package dev.doctor4t.wathe.util;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.WatheConfig.MoodWarningMode;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

public record MoodWarningModePayload(MoodWarningMode mode) implements CustomPayload {
    public static final Id<MoodWarningModePayload> ID = new Id<>(Wathe.id("mood_warning_mode"));
    public static final PacketCodec<PacketByteBuf, MoodWarningModePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOL, payload -> payload.mode() == MoodWarningMode.RANDOM,
            random -> new MoodWarningModePayload(random ? MoodWarningMode.RANDOM : MoodWarningMode.CONTINUOUS));

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
