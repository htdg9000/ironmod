package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.block.RepairTableBlock;
import com.htdg9000.ironmod.block.RepairTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Eje giratorio, objeto sobre la mesa y brazo animado. */
public class RepairTableRenderer extends KineticBlockEntityRenderer<RepairTableBlockEntity> {
    public RepairTableRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(RepairTableBlockEntity table, float partialTicks, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay) {
        // No se llama a super: este bloque no tiene visual de Flywheel y siempre se dibuja aqui
        renderRotatingKineticBlock(table, shaft(getRotationAxisOf(table)), pose,
                buffers.getBuffer(RenderType.solid()), light);

        Direction facing = table.getBlockState().getValue(RepairTableBlock.HORIZONTAL_FACING);
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        pose.translate(-0.5, 0, -0.5);

        if (!table.stored().isEmpty()) {
            pose.pushPose();
            pose.translate(0.5, 12.5 / 16.0, 0.45);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(0.7F, 0.7F, 0.7F);
            Minecraft.getInstance().getItemRenderer().renderStatic(table.stored(), ItemDisplayContext.FIXED,
                    light, OverlayTexture.NO_OVERLAY, pose, buffers, table.getLevel(), 0);
            pose.popPose();
        }

        boolean working = table.getSpeed() != 0 && table.needsWork() && table.getLevel() != null;
        float time = working ? table.getLevel().getGameTime() + partialTicks : 0;
        float sway = working ? Mth.sin(time * 0.11F) * 22F : 0;
        float dip = working ? (Mth.sin(time * 0.37F) * 0.5F + 0.5F) * -14F : 0;
        pose.translate(0.5, 20.0 / 16.0, 14.0 / 16.0);
        pose.mulPose(Axis.YP.rotationDegrees(sway));
        pose.mulPose(Axis.XP.rotationDegrees(dip));
        pose.translate(-0.5, -20.0 / 16.0, -14.0 / 16.0);
        GearModels.draw(GearModels.REPAIR_ARM, pose, buffers, light, 0xFFFFFF);
        pose.popPose();
    }
}
