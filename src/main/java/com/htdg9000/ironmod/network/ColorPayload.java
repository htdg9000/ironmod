package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Pide pintar una zona del traje que esta en la estacion. */
public record ColorPayload(int containerId, int piece, int zone, int color) implements CustomPacketPayload {
    public static final Type<ColorPayload> TYPE = new Type<>(IronMod.id("color"));

    public static final StreamCodec<ByteBuf, ColorPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ColorPayload::containerId,
            ByteBufCodecs.VAR_INT, ColorPayload::piece,
            ByteBufCodecs.VAR_INT, ColorPayload::zone,
            ByteBufCodecs.VAR_INT, ColorPayload::color,
            ColorPayload::new);

    @Override
    public Type<ColorPayload> type() {
        return TYPE;
    }
}
