package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Un disparo de mano: quien, desde que lado y donde acaba. */
public record ShotPayload(int entityId, float side, double x, double y, double z, int kind)
        implements CustomPacketPayload {
    public static final int BLASTER = 0;
    public static final int HEAVY = 1;
    public static final int BRACELET = 2;
    /** El repulsor de palma que el traje trae de serie. */
    public static final int BASE = 3;

    public static final Type<ShotPayload> TYPE = new Type<>(IronMod.id("shot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ShotPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ShotPayload::entityId,
            ByteBufCodecs.FLOAT, ShotPayload::side,
            ByteBufCodecs.DOUBLE, ShotPayload::x,
            ByteBufCodecs.DOUBLE, ShotPayload::y,
            ByteBufCodecs.DOUBLE, ShotPayload::z,
            ByteBufCodecs.VAR_INT, ShotPayload::kind,
            ShotPayload::new);

    @Override
    public Type<ShotPayload> type() {
        return TYPE;
    }
}
