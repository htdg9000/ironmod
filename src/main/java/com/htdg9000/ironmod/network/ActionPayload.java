package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Tecla o boton pulsado por el jugador. */
public record ActionPayload(Action action) implements CustomPacketPayload {
    public enum Action {
        ACTIVATE, FIRE, STEALTH, OPEN_GEAR, BEAM, FOLD, DRONE
    }

    public static final Type<ActionPayload> TYPE = new Type<>(IronMod.id("action"));

    public static final StreamCodec<ByteBuf, ActionPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(
            index -> new ActionPayload(Action.values()[Math.floorMod(index, Action.values().length)]),
            payload -> payload.action().ordinal());

    @Override
    public Type<ActionPayload> type() {
        return TYPE;
    }
}
