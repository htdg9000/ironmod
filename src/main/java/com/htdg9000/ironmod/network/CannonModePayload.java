package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Elige como se guardan los canones del traje que esta en la estacion. */
public record CannonModePayload(int containerId, int mode) implements CustomPacketPayload {
    public static final Type<CannonModePayload> TYPE = new Type<>(IronMod.id("cannon_mode"));

    public static final StreamCodec<ByteBuf, CannonModePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CannonModePayload::containerId,
            ByteBufCodecs.VAR_INT, CannonModePayload::mode,
            CannonModePayload::new);

    @Override
    public Type<CannonModePayload> type() {
        return TYPE;
    }
}
