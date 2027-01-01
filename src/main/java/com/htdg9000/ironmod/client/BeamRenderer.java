package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitPieceItem;
import com.htdg9000.ironmod.network.BeamPayload;
import com.htdg9000.ironmod.suit.ChestBeam;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/** Dibuja los rayos del pecho en el mundo, con la misma textura que el haz de un faro. */
public final class BeamRenderer {
    private static final Map<Integer, Long> FIRING = new HashMap<>();

    public static void set(BeamPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        if (payload.firing() && mc.level != null) {
            FIRING.put(payload.entityId(), mc.level.getGameTime());
        } else {
            FIRING.remove(payload.entityId());
        }
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES || mc.level == null
                || FIRING.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long time = mc.level.getGameTime();
        FIRING.values().removeIf(start -> time - start > ChestBeam.END + 5 || time < start);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        FIRING.forEach((id, start) -> {
            Entity entity = mc.level.getEntity(id);
            float age = time - start + partial;
            if (!(entity instanceof LivingEntity living) || age < ChestBeam.CHARGE || age > ChestBeam.END) {
                return;
            }
            Vec3 from = ChestBeam.origin(living, partial);
            Vec3 line = ChestBeam.end(living, partial).subtract(from);
            ItemStack chest = living.getItemBySlot(EquipmentSlot.CHEST);
            int color = chest.getItem() instanceof SuitPieceItem
                    ? 0xFF000000 | SuitCaseItem.data(chest).color(1, 2) : 0xFFEBFFFA;
            // Se abre de golpe y se afina al apagarse
            float width = Math.min(1, Math.min((age - ChestBeam.CHARGE) / 4F, (ChestBeam.END - age) / 8F));
            pose.pushPose();
            pose.translate(from.x - camera.x, from.y - camera.y, from.z - camera.z);
            Vector3f direction = line.toVector3f().normalize();
            pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), direction));
            pose.translate(-0.5, 0, -0.5);
            BeaconRenderer.renderBeaconBeam(pose, buffers, BeaconRenderer.BEAM_LOCATION, partial, 1F, time,
                    0, Math.max(1, (int) Math.ceil(line.length())), color, 0.09F * width, 0.16F * width);
            pose.popPose();
        });
        buffers.endBatch();
    }

    private BeamRenderer() {
    }
}
