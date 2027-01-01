package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/** La bomba del blaster pesado: cargando en la palma, lanzada o reventada. */
public record BombPayload(int entityId, int phase, int bombId, Vec3 position, Vec3 velocity)
        implements CustomPacketPayload {
    public static final int CHARGE = 0;
    public static final int LAUNCH = 1;
    public static final int EXPLODE = 2;

    public static final Type<BombPayload> TYPE = new Type<>(IronMod.id("bomb"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BombPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                buffer.writeVarInt(payload.entityId);
                buffer.writeVarInt(payload.phase);
                buffer.writeVarInt(payload.bombId);
                buffer.writeVec3(payload.position);
                buffer.writeVec3(payload.velocity);
            },
            buffer -> new BombPayload(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                    buffer.readVec3(), buffer.readVec3()));

    @Override
    public Type<BombPayload> type() {
        return TYPE;
    }
}
