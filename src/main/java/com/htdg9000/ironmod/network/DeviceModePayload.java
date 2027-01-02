package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Elige como se guardan canones o propulsores del traje que esta en la estacion. */
public record DeviceModePayload(int containerId, int device, int mode) implements CustomPacketPayload {
    public static final Type<DeviceModePayload> TYPE = new Type<>(IronMod.id("device_mode"));

    public static final StreamCodec<ByteBuf, DeviceModePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DeviceModePayload::containerId,
            ByteBufCodecs.VAR_INT, DeviceModePayload::device,
            ByteBufCodecs.VAR_INT, DeviceModePayload::mode,
            DeviceModePayload::new);

    @Override
    public Type<DeviceModePayload> type() {
        return TYPE;
    }
}
