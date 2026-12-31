package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.block.SuitGantryBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Cuatro brazos mecanicos de Create en las esquinas, apuntando al centro. */
public class SuitGantryRenderer implements BlockEntityRenderer<SuitGantryBlockEntity> {
    private static final int[][] CORNERS = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

    public SuitGantryRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SuitGantryBlockEntity gantry, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        float extension = gantry.extension(partialTick);
        float time = gantry.getLevel() == null ? 0 : gantry.getLevel().getGameTime() + partialTick;
        VertexConsumer consumer = buffers.getBuffer(RenderType.solid());
        for (int i = 0; i < CORNERS.length; i++) {
            int[] corner = CORNERS[i];
            // Los de delante (z = -1) apuntan al pecho y los de atras a la cabeza
            boolean high = corner[1] > 0;
            float work = Mth.sin(time * 0.25F + i * 1.7F) * extension;
            float lower = Mth.lerp(extension, 105F, high ? 95F : 100F) + work * 5F;
            float upper = Mth.lerp(extension, 60F, high ? 10F : -25F) + work * 10F;
            float tip = Mth.lerp(extension, 0F, -28F) - work * 12F;
            float yaw = (float) Math.toDegrees(Math.atan2(corner[0], corner[1]));
            renderArm(gantry.getBlockState(), pose, consumer, light, corner, yaw, lower, upper, tip);
        }
    }

    /** Las mismas articulaciones que el brazo de Create, con los angulos como elevacion. */
    private void renderArm(BlockState state, PoseStack pose, VertexConsumer consumer, int light, int[] corner,
                           float yaw, float lower, float upper, float tip) {
        pose.pushPose();
        pose.translate(corner[0], 0, corner[1]);
        draw(AllPartialModels.ARM_COG, state, pose, consumer, light);
        pose.translate(0.5, 0.5 + 4 / 16.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        draw(AllPartialModels.ARM_BASE, state, pose, consumer, light);

        pose.translate(0, 2 / 16.0, 0);
        pose.mulPose(Axis.XP.rotationDegrees(lower));
        draw(AllPartialModels.ARM_LOWER_BODY, state, pose, consumer, light);

        pose.translate(0, 0, -14 / 16.0);
        pose.mulPose(Axis.XP.rotationDegrees(upper - lower));
        draw(AllPartialModels.ARM_UPPER_BODY, state, pose, consumer, light);

        pose.translate(0, 0, -15 / 16.0);
        pose.mulPose(Axis.XP.rotationDegrees(tip - upper));
        draw(AllPartialModels.ARM_CLAW_BASE, state, pose, consumer, light);
        for (int flip : new int[]{1, -1}) {
            pose.pushPose();
            pose.translate(0, -flip / 16.0, -6 / 16.0);
            draw(flip > 0 ? AllPartialModels.ARM_CLAW_GRIP_LOWER : AllPartialModels.ARM_CLAW_GRIP_UPPER,
                    state, pose, consumer, light);
            pose.popPose();
        }
        pose.popPose();
    }

    private void draw(PartialModel model, BlockState state, PoseStack pose, VertexConsumer consumer, int light) {
        CachedBuffers.partial(model, state).light(light).renderInto(pose, consumer);
    }

    @Override
    public boolean shouldRenderOffScreen(SuitGantryBlockEntity gantry) {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(SuitGantryBlockEntity gantry) {
        return new AABB(gantry.getBlockPos()).inflate(2);
    }
}
