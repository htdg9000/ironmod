package com.htdg9000.ironmod.suit;

import com.htdg9000.ironmod.entity.SpyDrone;
import com.htdg9000.ironmod.network.DronePayload;
import com.htdg9000.ironmod.registry.ModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;

/** El dron espia del hombro, del lado del servidor. */
public final class Drones {
    /** Tres minutos sin dron si lo destruyen. */
    public static final int COOLDOWN = 20 * 180;
    private static final String READY = "ironmod_drone_ready";

    /** La tecla del dron: lo saca, o si esta fuera lo hace volver. */
    public static void toggle(ServerPlayer player) {
        PlayerGear gear = SuitManager.gear(player);
        SuitData data = gear.suit();
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        if (data == null || !data.has(SuitModule.SPY_DRONE)) {
            message(player, Component.translatable("message.ironmod.no_spy_drone"));
            return;
        }
        SpyDrone drone = gear.drone();
        if (drone != null && !drone.isRemoved()) {
            if (!drone.returning()) {
                drone.comeBack();
                watch(player, -1);
                sound(player, drone, SoundEvents.PISTON_CONTRACT, 1.6F);
            }
            return;
        }
        long left = readyAt(player) - player.level().getGameTime();
        if (left > 0) {
            message(player, Component.translatable("message.ironmod.drone_cooldown", (left + 19) / 20));
            return;
        }
        drone = new SpyDrone(ModEntities.SPY_DRONE.get(), player.level());
        drone.setOwner(player.getUUID());
        drone.moveTo(SpyDrone.dock(player).x, SpyDrone.dock(player).y, SpyDrone.dock(player).z,
                player.getYRot(), player.getXRot());
        player.level().addFreshEntity(drone);
        gear.setDrone(drone);
        SuitManager.updateWornSuit(player, data.withDroneAway(true));
        watch(player, drone.getId());
        sound(player, drone, SoundEvents.PISTON_EXTEND, 1.6F);
    }

    /** Si el dron debe seguir existiendo. */
    public static boolean stillOwns(ServerPlayer player, SpyDrone drone) {
        PlayerGear gear = SuitManager.gear(player);
        SuitData data = gear.suit();
        boolean valid = gear.drone() == drone && player.isAlive() && player.level() == drone.level()
                && data != null && data.has(SuitModule.SPY_DRONE);
        if (!valid && gear.drone() == drone) {
            recall(player);
        }
        return valid;
    }

    public static void dock(ServerPlayer player, SpyDrone drone) {
        sound(player, drone, SoundEvents.IRON_TRAPDOOR_CLOSE, 1.8F);
        drone.discard();
        SuitManager.gear(player).setDrone(null);
    }

    /** Lo retira en el acto, sin penalizacion. */
    public static void recall(ServerPlayer player) {
        PlayerGear gear = SuitManager.gear(player);
        if (gear.drone() != null) {
            gear.drone().discard();
            gear.setDrone(null);
            watch(player, -1);
        }
    }

    public static void destroy(SpyDrone drone, @Nullable ServerPlayer owner) {
        ServerLevel level = (ServerLevel) drone.level();
        level.sendParticles(ParticleTypes.SMOKE, drone.getX(), drone.getY(), drone.getZ(), 20, 0.1, 0.1, 0.1, 0.05);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, drone.getX(), drone.getY(), drone.getZ(), 15,
                0.1, 0.1, 0.1, 0.2);
        level.playSound(null, drone.getX(), drone.getY(), drone.getZ(), SoundEvents.ITEM_BREAK,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        drone.discard();
        if (owner != null) {
            setReadyAt(owner, level.getGameTime() + COOLDOWN);
            SuitManager.gear(owner).setDrone(null);
            watch(owner, -1);
            message(owner, Component.translatable("message.ironmod.drone_destroyed"));
        }
    }

    /** El hombro queda vacio mientras el dron esta fuera o roto. */
    static void tick(ServerPlayer player) {
        PlayerGear gear = SuitManager.gear(player);
        SuitData data = gear.suit();
        if (data == null) {
            recall(player);
            return;
        }
        boolean away = gear.drone() != null && !gear.drone().isRemoved()
                || readyAt(player) > player.level().getGameTime();
        if (data.droneAway() != away) {
            SuitManager.updateWornSuit(player, data.withDroneAway(away));
        }
    }

    private static long readyAt(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getLong(READY);
    }

    private static void setReadyAt(ServerPlayer player, long time) {
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.putLong(READY, time);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    /** Le dice al cliente por que camara mirar; -1 devuelve la suya. */
    private static void watch(ServerPlayer player, int entityId) {
        PacketDistributor.sendToPlayer(player, new DronePayload(entityId));
    }

    private static void message(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }

    private static void sound(ServerPlayer player, Entity at, SoundEvent event, float pitch) {
        player.level().playSound(null, at.getX(), at.getY(), at.getZ(), event, SoundSource.PLAYERS, 0.8F, pitch);
    }

    private Drones() {
    }
}
