package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.BombPayload;
import com.htdg9000.ironmod.suit.ArcBomb;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Dibuja la bomba del blaster pesado con el mismo aspecto que los lasers. */
public final class BombRenderer {
    private static final int COLOR = 0x1E7CFF;
    private static final int BOOM_TICKS = 18;

    private static final class Orb {
        Vec3 position;
        Vec3 previous;
        Vec3 velocity;
        int age;
        /** De la palma (donde la lanza el servidor) a la boca del canon; se reduce al volar. */
        Vec3 offset = Vec3.ZERO;
    }

    private record Boom(Vec3 position, long start) {
    }

    private record Charge(float side, long start) {
    }

    private static final Map<Integer, Charge> CHARGES = new HashMap<>();
    private static final Map<Integer, Orb> ORBS = new HashMap<>();
    private static final Map<Integer, Boom> BOOMS = new HashMap<>();

    static void clear() {
        CHARGES.clear();
        ORBS.clear();
        BOOMS.clear();
    }

    public static void handle(BombPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        long time = mc.level.getGameTime();
        if (payload.phase() == BombPayload.CHARGE) {
            CHARGES.put(payload.entityId(), new Charge((float) payload.position().x, time));
            AimArm.raise(payload.entityId(), (float) payload.position().x, ArcBomb.CHARGE + 10, true);
        } else if (payload.phase() == BombPayload.LAUNCH) {
            CHARGES.remove(payload.entityId());
            Orb orb = new Orb();
            orb.position = orb.previous = payload.position();
            orb.velocity = payload.velocity();
            if (mc.level.getEntity(payload.entityId()) instanceof LivingEntity living) {
                Vec3 look = living.getViewVector(1);
                float side = look.cross(new Vec3(0, 1, 0)).dot(payload.position()
                        .subtract(living.getEyePosition())) < 0 ? -1 : 1;
                orb.offset = AimArm.muzzle(living, side, true, 1).subtract(payload.position());
            }
            ORBS.put(payload.bombId(), orb);
        } else {
            ORBS.remove(payload.bombId());
            boom(mc, payload.position(), time, payload.bombId());
        }
    }

    private static void boom(Minecraft mc, Vec3 at, long time, int id) {
        BOOMS.put(id, new Boom(at, time));
        var random = mc.level.random;
        for (int i = 0; i < 60; i++) {
            mc.level.addParticle(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.2, at.z,
                    random.nextGaussian() * 1.2, Math.abs(random.nextGaussian()), random.nextGaussian() * 1.2);
        }
        for (int i = 0; i < 16; i++) {
            mc.level.addParticle(ParticleTypes.SMOKE, at.x + random.nextGaussian(), at.y + 0.2,
                    at.z + random.nextGaussian(), 0, 0.05, 0);
        }
        // Tiembla la camara de quien este cerca
        if (mc.player != null) {
            double near = 1 - mc.player.position().distanceTo(at) / 20;
            if (near > 0) {
                SuitFlight.quake((float) (near * 2));
            }
        }
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        long time = mc.level.getGameTime();
        CHARGES.values().removeIf(charge -> time - charge.start() > ArcBomb.CHARGE + 3 || time < charge.start());
        BOOMS.values().removeIf(boom -> time - boom.start() > BOOM_TICKS || time < boom.start());
        for (Iterator<Orb> orbs = ORBS.values().iterator(); orbs.hasNext(); ) {
            Orb orb = orbs.next();
            orb.previous = orb.position;
            orb.position = orb.position.add(orb.velocity);
            orb.velocity = orb.velocity.add(0, -ArcBomb.GRAVITY, 0);
            if (++orb.age > 110) {
                orbs.remove();
            }
        }
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null
                || (CHARGES.isEmpty() && ORBS.isEmpty() && BOOMS.isEmpty())) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long time = mc.level.getGameTime();
        float clock = time + partial;
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());

        CHARGES.forEach((id, charge) -> {
            if (!(mc.level.getEntity(id) instanceof LivingEntity living)) {
                return;
            }
            Vec3 look = living.getViewVector(partial);
            Vec3 hand = AimArm.muzzle(living, charge.side(), true, partial).subtract(camera);
            float grow = Math.min(1, (clock - charge.start()) / ArcBomb.CHARGE);
            // La bola crece mientras absorbe anillos y chispas
            Laser.flare(buffer, pose, hand, 0.06F + grow * 0.22F, COLOR, 0.5F + grow * 0.5F);
            for (int i = 0; i < 2; i++) {
                float wave = 1 - ((clock - charge.start()) / 7F + i * 0.5F) % 1;
                Laser.ring(buffer, pose, hand, look, 0.05F + wave * 0.4F, 0.04F, COLOR, (1 - wave) * grow);
            }
            float phase = (clock - charge.start()) / 5F % 1;
            Laser.sparks(buffer, pose, hand, Vec3.ZERO, 8, 0.6F, COLOR, 1 - phase,
                    charge.start() + (long) ((clock - charge.start()) / 5F));
        });

        ORBS.values().forEach(orb -> {
            Vec3 at = orb.previous.lerp(orb.position, partial)
                    .add(orb.offset.scale(Math.max(0, 1 - (orb.age + partial) / 5))).subtract(camera);
            Vec3 direction = orb.velocity.normalize();
            double trail = Math.min(3.5, (orb.age + partial) * ArcBomb.SPEED);
            Laser.beam(buffer, pose, at.subtract(direction.scale(trail)), at, 0.2F, COLOR, 0.9F, 0.05F, 1);
            float throb = 1 + 0.15F * (float) Math.sin(clock * 2.4F);
            Laser.flare(buffer, pose, at, 1.1F * throb, COLOR, 0.85F);
            Laser.flare(buffer, pose, at, 0.5F, COLOR, 1);
            Vec3 tilted = new Vec3(Math.cos(clock * 0.6), Math.sin(clock * 0.6), 0.4).normalize();
            Laser.ring(buffer, pose, at, tilted, 0.7F, 0.07F, COLOR, 0.9F);
        });

        BOOMS.values().forEach(boom -> {
            float life = Math.min(1, (clock - boom.start()) / BOOM_TICKS);
            float fade = 1 - life;
            float grow = 1 - fade * fade * fade;
            float radius = (float) ArcBomb.RADIUS * grow;
            Vec3 at = boom.position().subtract(camera).add(0, 0.2, 0);
            Laser.flare(buffer, pose, at, radius * 0.9F, COLOR, fade);
            Laser.flare(buffer, pose, at, radius * 0.35F, COLOR, fade);
            // Onda por el suelo y dos aros cruzados que dan forma de esfera
            Laser.ring(buffer, pose, at, new Vec3(0, 1, 0), radius * 1.2F, 0.45F * fade + 0.1F, COLOR, fade);
            Laser.ring(buffer, pose, at, new Vec3(1, 0, 0), radius * 0.75F, 0.2F, COLOR, fade);
            Laser.ring(buffer, pose, at, new Vec3(0, 0, 1), radius * 0.75F, 0.2F, COLOR, fade);
            Laser.sparks(buffer, pose, at, new Vec3(0, 0.6, 0), 26, radius * 1.4F, COLOR, life,
                    boom.start() * 13);
        });
        buffers.endBatch(RenderType.debugQuads());
    }

    private BombRenderer() {
    }
}
