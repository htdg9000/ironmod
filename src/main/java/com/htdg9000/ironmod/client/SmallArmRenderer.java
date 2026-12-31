package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.block.SmallArmBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/** El mismo brazo, reducido y apuntando al torso. */
public class SmallArmRenderer implements BlockEntityRenderer<SmallArmBlockEntity> {
    private static final float SCALE = 0.6F;

    public SmallArmRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SmallArmBlockEntity arm, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-0.5, -2 / 16.0, -0.5);
        GantryArmRenderer.pose(arm, partialTick, pose, buffers.getBuffer(RenderType.solid()), light, false);
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(SmallArmBlockEntity arm) {
        return new AABB(arm.getBlockPos()).inflate(2);
    }
}
