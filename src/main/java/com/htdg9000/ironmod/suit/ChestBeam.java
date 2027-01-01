package com.htdg9000.ironmod.suit;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Medidas del rayo del pecho, comunes al servidor (dano) y al cliente (dibujo). */
public final class ChestBeam {
    /** Ticks de carga antes de disparar. */
    public static final int CHARGE = 12;
    public static final int END = CHARGE + 40;
    public static final int COOLDOWN = 60;
    public static final int ENERGY_PER_TICK = 20;
    public static final double RANGE = 48;

    public static Vec3 origin(LivingEntity entity, float partialTick) {
        return entity.getPosition(partialTick)
                .add(0, entity.getEyeHeight() - 0.47, 0)
                .add(entity.getViewVector(partialTick).scale(0.3));
    }

    public static Vec3 end(LivingEntity entity, float partialTick) {
        Vec3 from = origin(entity, partialTick);
        Vec3 to = from.add(entity.getViewVector(partialTick).scale(RANGE));
        HitResult hit = entity.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        return hit.getType() == HitResult.Type.MISS ? to : hit.getLocation();
    }

    private ChestBeam() {
    }
}
