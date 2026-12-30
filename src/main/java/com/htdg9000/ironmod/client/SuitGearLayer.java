package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** El dron de la espalda y el guantelete, vistos en tercera persona. */
public class SuitGearLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SuitGearLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        GearSyncPayload state = ClientGearState.get(player.getId());
        if (state == null || player.isInvisible()) {
            return;
        }
        SuitData suit = state.suit().orElse(null);
        if (suit != null && suit.has(SuitModule.STEALTH_DRONE)) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            pose.translate(0, 0.3, 0.24);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    new ItemStack(ModItems.MODULES.get(SuitModule.STEALTH_DRONE).get()),
                    ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                    player.level(), player.getId());
            pose.popPose();
        }
        if (state.gauntlet() || (suit != null && suit.hasBlaster())) {
            pose.pushPose();
            getParentModel().rightArm.translateAndRotate(pose);
            GearModels.drawGauntlet(pose, buffers, light, state);
            pose.popPose();
        }
    }
}
