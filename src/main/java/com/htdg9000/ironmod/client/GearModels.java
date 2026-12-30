package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Modelos sueltos: guantelete y brazo de la mesa. */
public final class GearModels {
    public static final ModelResourceLocation GAUNTLET =
            ModelResourceLocation.standalone(IronMod.id("block/gauntlet"));
    public static final ModelResourceLocation REPAIR_ARM =
            ModelResourceLocation.standalone(IronMod.id("block/repair_arm"));

    private static final int BRASS = 0xD3AC55;

    static void draw(ModelResourceLocation location, PoseStack pose, MultiBufferSource buffers,
                     int light, int color) {
        Minecraft minecraft = Minecraft.getInstance();
        BakedModel model = minecraft.getModelManager().getModel(location);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(),
                buffers.getBuffer(Sheets.cutoutBlockSheet()), null, model,
                ((color >> 16) & 0xFF) / 255F, ((color >> 8) & 0xFF) / 255F, (color & 0xFF) / 255F,
                light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, RenderType.cutout());
    }

    /** Dibuja el guantelete; la matriz debe estar en el pivote del brazo derecho. */
    static void drawGauntlet(PoseStack pose, MultiBufferSource buffers, int light, GearSyncPayload state) {
        int color = state.suit().map(data -> data.color(1, 0)).orElse(BRASS);
        pose.pushPose();
        // Centro de la mano respecto al pivote: (-1, 7.75, 0) pixeles
        pose.translate(-9F / 16F, -0.25F / 16F, -8F / 16F);
        draw(GAUNTLET, pose, buffers, light, color);
        pose.popPose();
    }

    public static void hideStealthedPlayer(RenderPlayerEvent.Pre event) {
        GearSyncPayload state = ClientGearState.get(event.getEntity().getId());
        if (state != null && state.stealth()) {
            event.setCanceled(true);
        }
    }

    public static void renderFirstPerson(RenderArmEvent event) {
        GearSyncPayload state = ClientGearState.get(event.getPlayer().getId());
        if (state != null && state.stealth()) {
            return;
        }
        if (SuitModels.renderArm(event.getPlayer(), event.getArm(), event.getPoseStack(),
                event.getMultiBufferSource(), event.getPackedLight())) {
            return;
        }
        if (event.getArm() != HumanoidArm.RIGHT || state == null || !state.gauntlet()) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-5F / 16F, 2F / 16F, 0);
        pose.mulPose(Axis.ZP.rotation(0.1F));
        drawGauntlet(pose, event.getMultiBufferSource(), event.getPackedLight(), state);
        pose.popPose();
    }

    private GearModels() {
    }
}
