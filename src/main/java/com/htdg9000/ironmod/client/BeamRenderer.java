package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.BeamPayload;
import com.htdg9000.ironmod.network.ShotPayload;
import com.htdg9000.ironmod.suit.ChestBeam;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
    /** Color por tipo de disparo: blaster, blaster pesado y pulsera. */
    private static final int[] SHOT_COLORS = {0xFF1E14, 0x1E7CFF, 0x14D8FF};
    private static final int SHOT_TICKS = 7;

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
        }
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
        SHOTS.removeIf(shot -> time - shot.start() >= SHOT_TICKS || time < shot.start());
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
            float pulse = 1 + 0.1F * (float) Math.sin(clock * 2.6F);
            Laser.beam(buffer, pose, from, to, 0.25F * open * pulse, CHEST_COLOR, 1, 0.4F, 1, clock);
            Laser.flare(buffer, pose, from, 0.28F * open * pulse, CHEST_COLOR, 0.9F);
            Laser.flare(buffer, pose, to, 0.55F * open * pulse, CHEST_COLOR, 1);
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
            Vec3 to = new Vec3(data.x(), data.y(), data.z()).subtract(camera);
            float fade = 1 - (time - shot.start() + partial) / SHOT_TICKS;
            int color = SHOT_COLORS[Math.floorMod(data.kind(), SHOT_COLORS.length)];
            float width = data.kind() == ShotPayload.HEAVY ? 0.22F : 0.12F;
            Laser.beam(buffer, pose, from, to, width * (0.4F + 0.6F * fade), color, Math.min(1, fade * 2),
                    0.5F, 1, clock);
            Laser.flare(buffer, pose, from, width * 1.4F * fade, color, fade);
            Laser.flare(buffer, pose, to, width * 3F * fade, color, fade);
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private BeamRenderer() {
    }
}
