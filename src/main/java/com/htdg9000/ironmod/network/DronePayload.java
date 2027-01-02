package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** El dron por cuya camara mirar, o -1 para volver a la propia. */
public record DronePayload(int entityId) implements CustomPacketPayload {
    public static final Type<DronePayload> TYPE = new Type<>(IronMod.id("drone"));

    public static final StreamCodec<ByteBuf, DronePayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(DronePayload::new, DronePayload::entityId);

    @Override
    public Type<DronePayload> type() {
        return TYPE;
    }
}
