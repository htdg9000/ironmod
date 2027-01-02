package com.htdg9000.ironmod.entity;

import com.htdg9000.ironmod.suit.Drones;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/** El dron espia: lo pilota su duenno a traves de su camara. No se guarda con el mundo. */
public class SpyDrone extends Entity {
    public static final float MAX_HEALTH = 4;
    public static final double RANGE = 48;
    /** Ticks subiendo solo al salir del hombro. */
    private static final int LAUNCH = 12;

    /** El piloto, para que el cliente sepa de que color pintarlo. */
    private static final EntityDataAccessor<Integer> PILOT =
            SynchedEntityData.defineId(SpyDrone.class, EntityDataSerializers.INT);

    @Nullable
    private UUID owner;
    private float health = MAX_HEALTH;
    private boolean returning;
    private float forward, left, vertical;
    private boolean fast;
    private int lastInput;

    // Solo en el cliente: suaviza lo que manda el servidor
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw, lerpPitch;

    public SpyDrone(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void setOwner(Entity pilot) {
        owner = pilot.getUUID();
        entityData.set(PILOT, pilot.getId());
    }

    public int pilotId() {
        return entityData.get(PILOT);
    }

    public boolean returning() {
        return returning;
    }

    public void comeBack() {
        returning = true;
    }

    /** Lo que pide el piloto en este tick. */
    public void steer(float forward, float left, float vertical, float yaw, float pitch, boolean fast) {
        this.forward = Mth.clamp(forward, -1, 1);
        this.left = Mth.clamp(left, -1, 1);
        this.vertical = Mth.clamp(vertical, -1, 1);
        this.fast = fast;
        this.lastInput = tickCount;
        setYRot(Mth.wrapDegrees(yaw));
        setXRot(Mth.clamp(pitch, -90, 90));
    }

    /** Donde va posado, junto al hombro derecho del duenno. */
    public static Vec3 dock(Entity owner) {
        float yaw = owner.getYRot() * Mth.DEG_TO_RAD;
        return owner.position().add(-Mth.cos(yaw) * 0.4, owner.getBbHeight() * 0.85, -Mth.sin(yaw) * 0.4);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpYaw, lerpPitch);
                lerpSteps--;
            }
            return;
        }
        ServerPlayer pilot = owner == null ? null : level().getServer().getPlayerList().getPlayer(owner);
        if (pilot == null || !Drones.stillOwns(pilot, this)) {
            discard();
            return;
        }
        if (returning) {
            Vec3 way = dock(pilot).subtract(position());
            if (way.length() < 0.7) {
                Drones.dock(pilot, this);
            } else {
                Vec3 step = way.normalize().scale(Math.min(1.2, way.length()));
                setDeltaMovement(step);
                setPos(position().add(step));
                setYRot(pilot.getYRot());
            }
            return;
        }
        Vec3 wanted = Vec3.ZERO;
        if (tickCount <= LAUNCH) {
            wanted = new Vec3(0, 0.3, 0);
        } else if (tickCount - lastInput <= 5) {
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            Vec3 side = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
            Vec3 flat = ahead.scale(forward).add(side.scale(left));
            if (flat.lengthSqr() > 1) {
                flat = flat.normalize();
            }
            wanted = flat.add(0, vertical * 0.8, 0).scale(fast ? 0.7 : 0.4);
        }
        Vec3 velocity = getDeltaMovement().lerp(wanted, 0.35);
        // Fuera de alcance tira de vuelta
        Vec3 home = dock(pilot).subtract(position());
        if (home.length() > RANGE) {
            velocity = home.normalize().scale(0.4);
        }
        setDeltaMovement(velocity);
        move(MoverType.SELF, velocity);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpPitch = pitch;
        lerpSteps = 2;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || amount <= 0 || isInvulnerableTo(source)) {
            return false;
        }
        health -= amount;
        if (health <= 0) {
            ServerPlayer pilot = source.getEntity() instanceof ServerPlayer attacker
                    && attacker.getUUID().equals(owner) ? attacker
                    : owner == null ? null : level().getServer().getPlayerList().getPlayer(owner);
            Drones.destroy(this, pilot);
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PILOT, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
