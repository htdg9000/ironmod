package com.htdg9000.ironmod.network;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.suit.SuitData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/** Estado visible del equipo de un jugador, del servidor a los clientes. */
public record GearSyncPayload(int entityId, ItemStack artifact, boolean gauntlet, boolean stealth,
                              Optional<SuitData> suit, boolean flying) implements CustomPacketPayload {
    public static final Type<GearSyncPayload> TYPE = new Type<>(IronMod.id("gear_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, GearSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GearSyncPayload::entityId,
            ItemStack.OPTIONAL_STREAM_CODEC, GearSyncPayload::artifact,
            ByteBufCodecs.BOOL, GearSyncPayload::gauntlet,
            ByteBufCodecs.BOOL, GearSyncPayload::stealth,
            ByteBufCodecs.optional(SuitData.STREAM_CODEC), GearSyncPayload::suit,
            ByteBufCodecs.BOOL, GearSyncPayload::flying,
            GearSyncPayload::new);

    @Override
    public Type<GearSyncPayload> type() {
        return TYPE;
    }
}
