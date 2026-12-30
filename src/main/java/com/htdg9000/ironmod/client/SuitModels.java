package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitPieceItem;
import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.EnumMap;
import java.util.Map;

/** Modelos 3D del traje, uno por pieza. */
public final class SuitModels {
    private static final Map<EquipmentSlot, ModelLayerLocation> LAYERS = new EnumMap<>(Map.of(
            EquipmentSlot.HEAD, layer("helmet"),
            EquipmentSlot.CHEST, layer("chest"),
            EquipmentSlot.LEGS, layer("legs"),
            EquipmentSlot.FEET, layer("boots")));
    private static final Map<EquipmentSlot, HumanoidModel<LivingEntity>> MODELS = new EnumMap<>(EquipmentSlot.class);

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(IronMod.id("suit_" + name), "main");
    }

    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(LAYERS.get(EquipmentSlot.HEAD), SuitModelLayers::helmet);
        event.registerLayerDefinition(LAYERS.get(EquipmentSlot.CHEST), SuitModelLayers::chest);
        event.registerLayerDefinition(LAYERS.get(EquipmentSlot.LEGS), SuitModelLayers::legs);
        event.registerLayerDefinition(LAYERS.get(EquipmentSlot.FEET), SuitModelLayers::boots);
    }

    static void reload() {
        MODELS.clear();
    }

    static HumanoidModel<LivingEntity> get(LivingEntity entity, ItemStack stack, EquipmentSlot slot) {
        HumanoidModel<LivingEntity> model = MODELS.computeIfAbsent(slot, key ->
                new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(LAYERS.get(key))));
        if (slot == EquipmentSlot.CHEST) {
            // El emisor del antebrazo solo se ve con un blaster instalado o el guantelete sacado
            GearSyncPayload state = ClientGearState.get(entity.getId());
            model.rightArm.getChild("blaster").visible =
                    SuitCaseItem.data(stack).hasBlaster() || (state != null && state.gauntlet());
        }
        return model;
    }

    static ResourceLocation texture(EquipmentSlot slot, String zone) {
        int layer = slot == EquipmentSlot.LEGS ? 2 : 1;
        return IronMod.id("textures/models/armor/suit_layer_" + layer + "_" + zone + ".png");
    }

    private static int color(ItemStack stack, EquipmentSlot slot, int zone) {
        int piece = com.htdg9000.ironmod.suit.SuitManager.pieceIndex(slot);
        return 0xFF000000 | SuitCaseItem.data(stack).color(piece, zone);
    }

    /** El brazo del traje en primera persona. Devuelve false si no lleva la pechera. */
    static boolean renderArm(LivingEntity entity, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers,
                             int light) {
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof SuitPieceItem)) {
            return false;
        }
        HumanoidModel<LivingEntity> model = get(entity, stack, EquipmentSlot.CHEST);
        boolean right = arm == HumanoidArm.RIGHT;
        ModelPart part = right ? model.rightArm : model.leftArm;
        part.visible = true;
        part.setPos(right ? -5 : 5, 2, 0);
        part.setRotation(0, 0, right ? 0.1F : -0.1F);
        String[] zones = {"primary", "secondary", "lights", "base"};
        for (int zone = 0; zone < zones.length; zone++) {
            VertexConsumer consumer = buffers.getBuffer(
                    RenderType.armorCutoutNoCull(texture(EquipmentSlot.CHEST, zones[zone])));
            int tint = zone < 3 ? color(stack, EquipmentSlot.CHEST, zone) : 0xFFFFFFFF;
            part.render(pose, consumer, light, OverlayTexture.NO_OVERLAY, tint);
        }
        return true;
    }

    private SuitModels() {
    }
}
