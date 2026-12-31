package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.suit.SuitSequence;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;

/** Una pieza del traje que puede estar aun subiendo a su sitio. */
final class SuitModel extends HumanoidModel<LivingEntity> {
    /** Bisagra de la mascara, en la frente. */
    private static final float HINGE_Y = -7.5F;
    private static final float HINGE_Z = -4.5F;
    private static final float OPEN = -1.9F;

    private final int start;
    private float age = SuitSequence.END;

    SuitModel(ModelPart root, int start) {
        super(root);
        this.start = start;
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
        float progress = Math.min(1, (age - start) / SuitSequence.RISE);
        if (age >= SuitSequence.END || progress >= 1) {
            super.renderToBuffer(pose, consumer, light, overlay, color);
            return;
        }
        if (progress <= 0) {
            return;
        }
        float left = (1 - progress) * (1 - progress);
        pose.pushPose();
        // Las placas llegan desde abajo, abiertas, y se cierran sobre el cuerpo
        pose.translate(0, left * 0.55F, 0);
        pose.scale(1 + left * 0.45F, 1, 1 + left * 0.45F);
        super.renderToBuffer(pose, consumer, light, overlay, color);
        pose.popPose();
    }
}
