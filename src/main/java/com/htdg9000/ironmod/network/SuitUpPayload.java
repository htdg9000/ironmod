package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Un jugador acaba de empezar a ponerse el traje. */
public record SuitUpPayload(int entityId) implements CustomPacketPayload {
    public static final Type<SuitUpPayload> TYPE = new Type<>(IronMod.id("suit_up"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SuitUpPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SuitUpPayload::entityId,
            SuitUpPayload::new);

    @Override
    public Type<SuitUpPayload> type() {
        return TYPE;
    }
}
