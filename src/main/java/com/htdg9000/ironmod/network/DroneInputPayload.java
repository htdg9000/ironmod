package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Los mandos del dron en un tick. */
public record DroneInputPayload(float forward, float left, float vertical, float yaw, float pitch, boolean fast)
        implements CustomPacketPayload {
    public static final Type<DroneInputPayload> TYPE = new Type<>(IronMod.id("drone_input"));

    public static final StreamCodec<ByteBuf, DroneInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, DroneInputPayload::forward,
            ByteBufCodecs.FLOAT, DroneInputPayload::left,
            ByteBufCodecs.FLOAT, DroneInputPayload::vertical,
            ByteBufCodecs.FLOAT, DroneInputPayload::yaw,
            ByteBufCodecs.FLOAT, DroneInputPayload::pitch,
            ByteBufCodecs.BOOL, DroneInputPayload::fast,
            DroneInputPayload::new);

    @Override
    public Type<DroneInputPayload> type() {
        return TYPE;
    }
}
