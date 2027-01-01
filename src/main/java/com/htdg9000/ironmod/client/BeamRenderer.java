package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.BeamPayload;
import com.htdg9000.ironmod.network.ShotPayload;
import com.htdg9000.ironmod.suit.ChestBeam;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Dibuja los lasers en el mundo: el rayo del pecho y los disparos de manos. */
public final class BeamRenderer {
    private static final int CHEST_COLOR = 0xFF1E14;
    /** Color por tipo de disparo: blaster, blaster pesado, pulsera y repulsor de serie. */
    private static final int[] SHOT_COLORS = {0xFF1E14, 0x1E7CFF, 0x14D8FF, 0x1E90FF};
    private static final double[] SHOT_RANGES = {40, 40, 24, 24};
    private static final int SHOT_TICKS = 7;
    private static final double BOLT_SPEED = 2.2;
    private static final int SHOT_LIFE = 17;
    private static final int IMPACT_TICKS = 11;

    private record Shot(ShotPayload data, long start) {
    }

    private static final Map<Integer, Long> FIRING = new HashMap<>();
    private static final List<Shot> SHOTS = new ArrayList<>();

    public static void set(BeamPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.firing() && mc.level != null) {
            FIRING.put(payload.entityId(), mc.level.getGameTime());
        } else {
            FIRING.remove(payload.entityId());
        }
    }

    public static void shot(ShotPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            SHOTS.add(new Shot(payload, mc.level.getGameTime()));
            AimArm.raise(payload.entityId(), payload.side(),
                    payload.kind() == ShotPayload.BASE ? 10 : 13, false);
            if (mc.level.getEntity(payload.entityId()) instanceof LivingEntity living
                    && payload.kind() != ShotPayload.BASE && hit(living, payload)) {
                debris(mc.level, new Vec3(payload.x(), payload.y(), payload.z()), 10);
            }
        }
    }

    /** Falso si el disparo se perdio en el aire: entonces no hay impacto que dibujar. */
    private static boolean hit(LivingEntity shooter, ShotPayload shot) {
        double range = SHOT_RANGES[Math.floorMod(shot.kind(), SHOT_RANGES.length)];
        return shooter.getEyePosition().distanceTo(new Vec3(shot.x(), shot.y(), shot.z())) < range - 0.4;
    }

    private static void debris(Level level, Vec3 at, int count) {
        var random = level.random;
        for (int i = 0; i < count; i++) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, random.nextGaussian() * 0.4,
                    random.nextGaussian() * 0.4, random.nextGaussian() * 0.4);
        }
        level.addParticle(ParticleTypes.SMOKE, at.x, at.y, at.z, 0, 0.04, 0);
    }

    /** Chispas y humo donde quema el rayo del pecho. */
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        FIRING.forEach((id, start) -> {
            long age = mc.level.getGameTime() - start;
            if (age < ChestBeam.CHARGE || age > ChestBeam.END
                    || !(mc.level.getEntity(id) instanceof LivingEntity living)) {
                return;
            }
            Vec3 end = ChestBeam.end(living, 1);
            if (ChestBeam.origin(living, 1).distanceTo(end) < ChestBeam.RANGE - 0.4) {
                debris(mc.level, end, 3);
                if (age % 3 == 0) {
                    mc.level.addParticle(ParticleTypes.LAVA, end.x, end.y, end.z, 0, 0, 0);
                }
            }
        });
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null
                || (FIRING.isEmpty() && SHOTS.isEmpty())) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long time = mc.level.getGameTime();
        FIRING.values().removeIf(start -> time - start > ChestBeam.END + 5 || time < start);
        SHOTS.removeIf(shot -> time - shot.start() >= SHOT_LIFE || time < shot.start());
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        float clock = time + partial;

        FIRING.forEach((id, start) -> {
            Entity entity = mc.level.getEntity(id);
            float age = time - start + partial;
            if (!(entity instanceof LivingEntity living) || age > ChestBeam.END) {
                return;
            }
            Vec3 from = ChestBeam.origin(living, partial).subtract(camera);
            if (age < ChestBeam.CHARGE) {
                // Carga: la luz del pecho crece antes de disparar
                float charge = age / ChestBeam.CHARGE;
                Laser.flare(buffer, pose, from, 0.08F + charge * 0.2F, CHEST_COLOR, charge);
                return;
            }
            Vec3 to = ChestBeam.end(living, partial).subtract(camera);
            // Se abre de golpe y se afina al apagarse
            float open = Math.min(1, Math.min((age - ChestBeam.CHARGE) / 4F, (ChestBeam.END - age) / 8F));
            float since = age - ChestBeam.CHARGE;
            Vec3 direction = to.subtract(from).normalize();
            Laser.beam(buffer, pose, from, to, 0.34F * open, CHEST_COLOR, 1, 0.4F, 1);

            // Salida: fogonazo al arrancar, destello fijo y anillos que se abren
            Laser.flare(buffer, pose, from, (0.38F + Math.max(0, 0.6F - since * 0.1F)) * open, CHEST_COLOR, 0.95F);
            for (int i = 0; i < 2; i++) {
                float wave = (since / 9F + i * 0.5F) % 1;
                Laser.ring(buffer, pose, from.add(direction.scale(0.15 + wave * 0.7)), direction,
                        (0.14F + wave * 0.5F) * open, 0.08F, CHEST_COLOR, (1 - wave) * 0.8F * open);
            }

            // Final: bola de energia y, si da contra algo, onda y chispas
            float throb = 1 + 0.12F * (float) Math.sin(clock * 2.6F);
            Laser.flare(buffer, pose, to, 0.8F * open * throb, CHEST_COLOR, 1);
            if (ChestBeam.origin(living, partial).distanceTo(ChestBeam.end(living, partial)) < ChestBeam.RANGE - 0.4) {
                float wave = (since / 7F) % 1;
                Laser.ring(buffer, pose, to.subtract(direction.scale(0.05)), direction, 0.3F + wave * 1.5F, 0.15F,
                        CHEST_COLOR, (1 - wave) * open);
                for (int i = 0; i < 2; i++) {
                    float phase = since / 6F + i * 0.5F;
                    Laser.sparks(buffer, pose, to, direction.scale(-1), 10, 2F * open, CHEST_COLOR, phase % 1,
                            start * 31 + i * 977 + (long) phase * 7919);
                }
            }
        });

        for (Shot shot : SHOTS) {
            ShotPayload data = shot.data();
            if (!(mc.level.getEntity(data.entityId()) instanceof LivingEntity living)) {
                continue;
            }
            Vec3 look = living.getViewVector(partial);
            Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
            Vec3 from = living.getEyePosition(partial).add(look.scale(0.7)).add(right.scale(data.side()))
                    .add(0, -0.3, 0).subtract(camera);
            int type = Math.floorMod(data.kind(), SHOT_COLORS.length);
            if (type == ShotPayload.BLASTER || type == ShotPayload.HEAVY) {
                // Con canon en el antebrazo, el rayo sale de el y no de la palma
                from = AimArm.muzzle(living, data.side(), type == ShotPayload.HEAVY, partial).subtract(camera);
            }
            Vec3 to = new Vec3(data.x(), data.y(), data.z()).subtract(camera);
            float life = time - shot.start() + partial;
            float fade = Math.max(0, 1 - life / SHOT_TICKS);
            int kind = Math.floorMod(data.kind(), SHOT_COLORS.length);
            int color = SHOT_COLORS[kind];
            float width = kind == ShotPayload.HEAVY ? 0.22F : 0.12F;
            Vec3 direction = to.subtract(from).normalize();
            if (kind == ShotPayload.BASE) {
                bolt(buffer, pose, from, to, direction, color, life, hit(living, data), shot.start());
                continue;
            }
            if (fade > 0) {
                Laser.beam(buffer, pose, from, to, width * (0.4F + 0.6F * fade), color, Math.min(1, fade * 2),
                        0.5F, 1);
                // Salida: fogonazo, anillo y chispas hacia delante
                float burst = Math.min(1, life / 5);
                Laser.flare(buffer, pose, from, width * 2.4F * fade, color, fade);
                Laser.ring(buffer, pose, from.add(direction.scale(0.1 + burst * 0.4)), direction,
                        width * (0.5F + burst * 2), width * 0.4F, color, 1 - burst);
                Laser.sparks(buffer, pose, from, direction, 5, width * 5, color, burst, shot.start() * 17);
            }
            // Final: explosion de luz, onda y chispas, que duran un poco mas que el haz
            if (hit(living, data)) {
                float burst = Math.min(1, life / IMPACT_TICKS);
                Laser.flare(buffer, pose, to, width * (3 + burst * 3) * (1 - burst), color, 1 - burst);
                Laser.ring(buffer, pose, to.subtract(direction.scale(0.05)), direction, width * (1 + burst * 8),
                        width * 0.8F, color, 1 - burst);
                Laser.sparks(buffer, pose, to, direction.scale(-1), 12, width * 11, color, burst,
                        shot.start() * 31 + data.entityId());
            } else if (fade > 0) {
                Laser.flare(buffer, pose, to, width * 2 * fade, color, fade);
            }
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    /** El disparo de serie: un trazo corto que viaja de la palma al blanco. */
    private static void bolt(VertexConsumer buffer, Matrix4f pose, Vec3 from, Vec3 to, Vec3 direction, int color,
                             float life, boolean hit, long seed) {
        double distance = from.distanceTo(to);
        double head = Math.min(distance, 1.6 + life * BOLT_SPEED);
        double tail = Math.max(0, life * BOLT_SPEED - 0.4);
        if (tail < head) {
            Vec3 tip = from.add(direction.scale(head));
            Laser.beam(buffer, pose, from.add(direction.scale(tail)), tip, 0.14F, color, 1, 0.25F, 1);
            Laser.flare(buffer, pose, tip, 0.22F, color, 0.9F);
        }
        if (life < 3) {
            Laser.flare(buffer, pose, from, 0.22F * (1 - life / 3), color, 1 - life / 3);
        }
        // Impacto cuando el trazo llega
        float since = (life - (float) (distance / BOLT_SPEED)) / 5;
        if (hit && since >= 0 && since < 1) {
            Laser.flare(buffer, pose, to, 0.35F * (1 - since), color, 1 - since);
            Laser.ring(buffer, pose, to.subtract(direction.scale(0.05)), direction, 0.1F + since * 0.6F, 0.07F,
                    color, 1 - since);
            Laser.sparks(buffer, pose, to, direction.scale(-1), 7, 0.9F, color, since, seed * 31);
        }
    }

    private BeamRenderer() {
    }
}
