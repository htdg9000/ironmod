package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** El rayo del pecho de un jugador empieza o se corta. */
public record BeamPayload(int entityId, boolean firing) implements CustomPacketPayload {
    public static final Type<BeamPayload> TYPE = new Type<>(IronMod.id("chest_beam"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BeamPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BeamPayload::entityId,
            ByteBufCodecs.BOOL, BeamPayload::firing,
            BeamPayload::new);

    @Override
    public Type<BeamPayload> type() {
        return TYPE;
    }
}
