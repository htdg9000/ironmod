package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitModule;
import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitPieceItem;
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
    private static final Map<EquipmentSlot, SuitModel> MODELS = new EnumMap<>(EquipmentSlot.class);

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

    /** Lo que se esta dibujando ahora: lo necesitan los aparatos para teñirse. */
    private static SuitData drawing = SuitData.createDefault();
    private static int layer;

    static void drawingLayer(ItemStack stack, int index) {
        drawing = SuitCaseItem.data(stack);
        layer = index;
    }

    static int deviceTint(int piece) {
        return tint(drawing, piece, layer);
    }

    static HumanoidModel<LivingEntity> get(LivingEntity entity, ItemStack stack, EquipmentSlot slot) {
        SuitModel model = MODELS.computeIfAbsent(slot, key -> new SuitModel(
                Minecraft.getInstance().getEntityModels().bakeLayer(LAYERS.get(key)), key));
        model.animate(SuitUpAnimation.age(entity));
        if (slot == EquipmentSlot.CHEST) {
            SuitData data = SuitCaseItem.data(stack);
            // Los repulsores de las palmas vienen de serie
            model.rightArm.getChild("blaster").visible = true;
            model.leftArm.getChild("blaster").visible = true;
            model.body.getChild("drone").visible = data.has(SuitModule.SPY_DRONE) && !data.droneAway();
            for (boolean left : new boolean[]{false, true}) {
                ModelPart arm = left ? model.leftArm : model.rightArm;
                float out = DeviceFold.out(entity, data, SuitData.Device.CANNONS, left,
                        AimArm.inUse(entity.getId(), left));
                DeviceFold.cannon(arm.getChild("cannon"), data.has(SuitModule.BLASTER), out);
                DeviceFold.cannon(arm.getChild("heavy_cannon"), data.has(SuitModule.HEAVY_BLASTER), out);
            }
        }
        if (slot == EquipmentSlot.FEET) {
            SuitData data = SuitCaseItem.data(stack);
            for (boolean left : new boolean[]{false, true}) {
                ModelPart leg = left ? model.leftLeg : model.rightLeg;
                // Los propulsores se usan volando
                float out = DeviceFold.out(entity, data, SuitData.Device.THRUSTERS, left,
                        SuitFlight.flying(entity.getId()));
                DeviceFold.thruster(leg.getChild("thruster"), data.has(SuitModule.THRUSTER), out);
                DeviceFold.thruster(leg.getChild("mega_thruster"), data.has(SuitModule.MEGA_THRUSTER), out);
            }
        }
        return model;
    }

    static ResourceLocation texture(EquipmentSlot slot, String zone) {
        int layer = slot == EquipmentSlot.LEGS ? 2 : 1;
        return IronMod.id("textures/models/armor/suit_layer_" + layer + "_" + zone + ".png");
    }

    /** Capas de textura del traje, en el mismo orden que las del material. */
    private static final String[] TEXTURE_LAYERS = {"primary", "secondary", "lights", "base", "shine", "shade"};

    /**
     * Color de cada capa. El brillo y la sombra salen del color principal, para que
     * cualquier color elegido parezca metal.
     */
    static int tint(ItemStack stack, EquipmentSlot slot, int layer) {
        int piece = com.htdg9000.ironmod.suit.SuitManager.pieceIndex(slot);
        return tint(SuitCaseItem.data(stack), piece, layer);
    }

    /** Lo mismo para cualquier cosa pintada con los colores de una pieza, como el maletin. */
    static int tint(SuitData data, int piece, int layer) {
        return 0xFF000000 | switch (layer) {
            case 0, 1, 2 -> data.color(piece, layer);
            case 4 -> shine(data.color(piece, 0));
            case 5 -> shade(data.color(piece, 0));
            default -> 0xFFFFFF;
        };
    }

    /** Mezcla con un blanco calido. */
    private static int shine(int color) {
        int red = (int) ((color >> 16 & 0xFF) * 0.45F + 255 * 0.55F);
        int green = (int) ((color >> 8 & 0xFF) * 0.45F + 250 * 0.55F);
        int blue = (int) ((color & 0xFF) * 0.45F + 214 * 0.55F);
        return red << 16 | green << 8 | blue;
    }

    /** Oscurece tirando a cobrizo, como las sombras del laton de Create. */
    private static int shade(int color) {
        int red = (int) ((color >> 16 & 0xFF) * 0.80F);
        int green = (int) ((color >> 8 & 0xFF) * 0.64F);
        int blue = (int) ((color & 0xFF) * 0.52F);
        return red << 16 | green << 8 | blue;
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
        draw(part, stack, pose, buffers, light);
        return true;
    }

    /** El brazo suelto, con el hombro en el origen: lo coloca quien lo llama. */
    static boolean renderAimArm(LivingEntity entity, HumanoidArm arm, PoseStack pose, MultiBufferSource buffers,
                                int light) {
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof SuitPieceItem)) {
            return false;
        }
        HumanoidModel<LivingEntity> model = get(entity, stack, EquipmentSlot.CHEST);
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        part.visible = true;
        part.setPos(0, 0, 0);
        part.setRotation(0, 0, 0);
        draw(part, stack, pose, buffers, light);
        return true;
    }

    private static void draw(ModelPart part, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        SuitData data = SuitCaseItem.data(stack);
        ModelPart[] cannons = {part.getChild("cannon"), part.getChild("heavy_cannon")};
        boolean[] shown = {cannons[0].visible, cannons[1].visible};
        for (int index = 0; index < TEXTURE_LAYERS.length; index++) {
            VertexConsumer consumer = buffers.getBuffer(
                    RenderType.armorCutoutNoCull(texture(EquipmentSlot.CHEST, TEXTURE_LAYERS[index])));
            cannons[0].visible = cannons[1].visible = false;
            part.render(pose, consumer, light, OverlayTexture.NO_OVERLAY,
                    tint(stack, EquipmentSlot.CHEST, index));
            for (int i = 0; i < cannons.length; i++) {
                cannons[i].visible = shown[i];
                if (shown[i]) {
                    pose.pushPose();
                    part.translateAndRotate(pose);
                    cannons[i].render(pose, consumer, light, OverlayTexture.NO_OVERLAY,
                            tint(data, SuitData.CANNON_PIECE, index));
                    pose.popPose();
                }
            }
        }
    }

    private SuitModels() {
    }
}
