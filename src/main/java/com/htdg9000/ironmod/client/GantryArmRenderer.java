package com.htdg9000.ironmod.client;

import net.minecraft.world.level.block.entity.BlockEntity;
import com.htdg9000.ironmod.block.GantryArmBlockEntity;
import com.htdg9000.ironmod.block.SuitGantryBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Un brazo mecanico de Create que apunta a la plataforma que tiene en diagonal. */
public class GantryArmRenderer extends KineticBlockEntityRenderer<GantryArmBlockEntity> {
    public GantryArmRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(GantryArmBlockEntity arm, float partialTick, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay) {
        // Sin super: no hay visual de Flywheel, se dibuja siempre aqui
        VertexConsumer consumer = buffers.getBuffer(RenderType.solid());
        renderRotatingBuffer(arm, CachedBuffers.partial(AllPartialModels.ARM_COG, arm.getBlockState()),
                pose, consumer, light);

        // Los brazos grandes, detras, trabajan por arriba
        pose(arm, partialTick, pose, consumer, light, true);
    }

    /** Coloca el brazo mirando a su plataforma y lo anima. */
    static void pose(BlockEntity arm, float partialTick, PoseStack pose, VertexConsumer consumer, int light,
                     boolean high) {
        SuitGantryBlockEntity gantry = SuitGantryBlockEntity.servedBy(arm);
        int x = 0;
        int z = 1;
        float extension = 0;
        if (gantry != null) {
            x = arm.getBlockPos().getX() - gantry.getBlockPos().getX();
            z = arm.getBlockPos().getZ() - gantry.getBlockPos().getZ();
            extension = gantry.extension(partialTick);
        }
        float time = arm.getLevel() == null ? 0 : arm.getLevel().getGameTime() + partialTick;
        float work = Mth.sin(time * 0.25F + (x + 2 * z) * 1.7F) * extension;
        float lower = Mth.lerp(extension, 105F, high ? 95F : 100F) + work * 5F;
        float upper = Mth.lerp(extension, 60F, high ? 10F : -25F) + work * 10F;
        float tip = Mth.lerp(extension, 0F, -28F) - work * 12F;
        float yaw = (float) Math.toDegrees(Math.atan2(x, z));
        renderArm(arm.getBlockState(), pose, consumer, light, yaw, lower, upper, tip);
    }

    /** Las mismas articulaciones que el brazo de Create, con los angulos como elevacion. */
    private static void renderArm(BlockState state, PoseStack pose, VertexConsumer consumer, int light,
                           float yaw, float lower, float upper, float tip) {
        pose.pushPose();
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

    private static void draw(PartialModel model, BlockState state, PoseStack pose, VertexConsumer consumer, int light) {
        CachedBuffers.partial(model, state).light(light).renderInto(pose, consumer);
    }

    @Override
    public AABB getRenderBoundingBox(GantryArmBlockEntity arm) {
        return new AABB(arm.getBlockPos()).inflate(2);
    }
}
