package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.suit.SuitSequence;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** Una pieza del traje cuyas placas pueden estar aun volando hacia su sitio. */
final class SuitModel extends HumanoidModel<LivingEntity> {
    /** Bisagra de la mascara, en la frente. */
    private static final float HINGE_Y = -7.5F;
    private static final float HINGE_Z = -4.5F;
    private static final float OPEN = -1.9F;

    private final EquipmentSlot slot;
    private float age = SuitSequence.END;

    SuitModel(ModelPart root, EquipmentSlot slot) {
        super(root);
        this.slot = slot;
    }

    void animate(float age) {
        this.age = age;
        if (head.hasChild("faceplate")) {
            float closed = Math.max(0, Math.min(1,
                    (age - SuitSequence.MASK_START) / (SuitSequence.MASK_END - SuitSequence.MASK_START)));
            // Cae cada vez mas deprisa, como una visera que encaja
            float angle = OPEN * (1 - closed * closed);
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            ModelPart mask = head.getChild("faceplate");
            mask.xRot = angle;
            mask.y = HINGE_Y - (HINGE_Y * cos - HINGE_Z * sin);
            mask.z = HINGE_Z - (HINGE_Y * sin + HINGE_Z * cos);
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer consumer, int light, int overlay, int color) {
        if (age >= SuitSequence.END) {
            super.renderToBuffer(pose, consumer, light, overlay, color);
            return;
        }
        // Unidades del modelo: x a los lados, y hacia abajo, z hacia la espalda (la tapa del maletin)
        boolean feet = slot == EquipmentSlot.FEET;
        fly(head, SuitSequence.HELMET, 0, -10, 9, pose, consumer, light, overlay, color);
        fly(body, SuitSequence.CHEST, 0, -3, 16, pose, consumer, light, overlay, color);
        fly(rightArm, SuitSequence.RIGHT_ARM, -12, -3, 4, pose, consumer, light, overlay, color);
        fly(leftArm, SuitSequence.LEFT_ARM, 12, -3, 4, pose, consumer, light, overlay, color);
        fly(rightLeg, feet ? SuitSequence.RIGHT_BOOT : SuitSequence.RIGHT_LEG,
                feet ? -10 : -3, feet ? 1 : 10, feet ? 0 : 7, pose, consumer, light, overlay, color);
        fly(leftLeg, feet ? SuitSequence.LEFT_BOOT : SuitSequence.LEFT_LEG,
                feet ? 10 : 3, feet ? 1 : 10, feet ? 0 : 7, pose, consumer, light, overlay, color);
    }

    /** Dibuja una parte que viene desde (dx, dy, dz), se pasa un poco y asienta. */
    private void fly(ModelPart part, int start, float dx, float dy, float dz, PoseStack pose,
                     VertexConsumer consumer, int light, int overlay, int color) {
        float progress = Math.min(1, (age - start) / SuitSequence.RISE);
        if (progress <= 0) {
            return;
        }
        float t = progress - 1;
        float left = 1 - (1 + 2.7F * t * t * t + 1.7F * t * t);
        float x = part.x;
        float y = part.y;
        float z = part.z;
        float scaleX = part.xScale;
        float scaleY = part.yScale;
        float scaleZ = part.zScale;
        float grow = 1 + Math.max(0, left) * 0.45F;
        part.x += dx * left;
        part.y += dy * left;
        part.z += dz * left;
        part.xScale *= grow;
        part.yScale *= grow;
        part.zScale *= grow;
        part.render(pose, consumer, light, overlay, color);
        part.x = x;
        part.y = y;
        part.z = z;
        part.xScale = scaleX;
        part.yScale = scaleY;
        part.zScale = scaleZ;
    }
}
