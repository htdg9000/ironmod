package com.htdg9000.ironmod.client;

import net.neoforged.neoforge.client.model.data.ModelData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.util.RandomSource;
import net.minecraft.core.Direction;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.htdg9000.ironmod.suit.SuitSequence;
import com.htdg9000.ironmod.registry.ModBlocks;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitPieceItem;
import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.ClientHooks;

/** Luces del traje, dron de la espalda y guantelete, vistos en tercera persona. */
public class SuitGearLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public SuitGearLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) {
            return;
        }
        renderGlow(pose, buffers, player);
        renderOpenCase(pose, buffers, light, player);
        GearSyncPayload state = ClientGearState.get(player.getId());
        if (state == null) {
            return;
        }
        SuitData suit = state.suit().orElse(null);
        if (suit != null && suit.has(SuitModule.STEALTH_DRONE)) {
            pose.pushPose();
            getParentModel().body.translateAndRotate(pose);
            pose.translate(0, 0.3, 0.37); // por fuera del maletin de la espalda
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            pose.scale(0.6F, 0.6F, 0.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(
                    new ItemStack(ModItems.MODULES.get(SuitModule.STEALTH_DRONE).get()),
                    ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers,
                    player.level(), player.getId());
            pose.popPose();
        }
        // Con la pechera puesta, el emisor ya forma parte del modelo del traje
        if (state.gauntlet() && !(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof SuitPieceItem)) {
            pose.pushPose();
            getParentModel().rightArm.translateAndRotate(pose);
            GearModels.drawGauntlet(pose, buffers, light, state);
            pose.popPose();
        }
    }

    /** El maletin abierto a los pies, que se va recogiendo mientras el traje sube. */
    private void renderOpenCase(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player) {
        float age = SuitUpAnimation.age(player);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        float size = Math.min(1, (SuitSequence.MASK_START - age) / 12F);
        if (size <= 0 || !(chest.getItem() instanceof SuitPieceItem)) {
            return;
        }
        SuitData data = SuitCaseItem.data(chest);
        BlockState state = ModBlocks.SUIT_CASE.get().defaultBlockState();
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        pose.pushPose();
        // Del espacio del modelo (boca abajo, origen en el cuello) al suelo
        pose.translate(0, 1.5F, 0);
        pose.scale(-size, -size, size);
        pose.translate(-0.5F, 0, -0.5F);
        RandomSource random = RandomSource.create(42);
        for (int side = -1; side < Direction.values().length; side++) {
            Direction face = side < 0 ? null : Direction.values()[side];
            for (BakedQuad quad : model.getQuads(state, face, random, ModelData.EMPTY, null)) {
                int color = quad.isTinted() ? SuitModels.tint(data, 1, quad.getTintIndex()) : 0xFFFFFF;
                consumer.putBulkData(pose.last(), quad, (color >> 16 & 0xFF) / 255F, (color >> 8 & 0xFF) / 255F,
                        (color & 0xFF) / 255F, 1F, light, OverlayTexture.NO_OVERLAY);
            }
        }
        pose.popPose();
    }

    /** Repasa las luces del traje a pleno brillo, para que se vean en la oscuridad. */
    private void renderGlow(PoseStack pose, MultiBufferSource buffers, AbstractClientPlayer player) {
        if (!SuitSequence.lit(SuitUpAnimation.age(player))) {
            return;
        }
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof SuitPieceItem)) {
                continue;
            }
            HumanoidModel<LivingEntity> model = SuitModels.get(player, stack, slot);
            ClientHooks.copyModelProperties(getParentModel(), model);
            model.setAllVisible(true);
            int color = 0xFF000000 | SuitCaseItem.data(stack).color(SuitManager.pieceIndex(slot), 2);
            model.renderToBuffer(pose,
                    buffers.getBuffer(RenderType.armorCutoutNoCull(SuitModels.texture(slot, "lights"))),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, color);
        }
    }
}
