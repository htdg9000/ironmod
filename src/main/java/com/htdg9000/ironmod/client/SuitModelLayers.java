package com.htdg9000.ironmod.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** GENERADO por tools/gen_assets.py (tools/suit_art.py). No editar a mano. */
final class SuitModelLayers {
    static LayerDefinition helmet() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).mirror(false)
                .addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.5F, 0.5F, 0.5F))
                .texOffs(26, 16).mirror(false)
                .addBox(4.2F, -6.5F, -2F, 1F, 4F, 4F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(26, 16).mirror()
                .addBox(-5.2F, -6.5F, -2F, 1F, 4F, 4F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(0F, 0F, 0F));
        head.addOrReplaceChild("faceplate", CubeListBuilder.create()
                .texOffs(62, 16).mirror(false)
                .addBox(-3F, -5F, -4.95F, 6F, 5F, 1F, new CubeDeformation(0.4F, 0.5F, 0F))
                .texOffs(110, 25).mirror(false)
                .addBox(-3F, -7.5F, -4.85F, 6F, 2F, 1F, new CubeDeformation(0.4F, 0F, 0F)), PartPose.ZERO);
        root.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(),
                PartPose.offset(-5F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(),
                PartPose.offset(5F, 2F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition chest() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(32, 0).mirror(false)
                .addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.35F, 0.32F, 0.35F))
                .texOffs(0, 25).mirror(false)
                .addBox(-2F, 2F, -3.1F, 4F, 4F, 1F, new CubeDeformation(0.05F, 0.05F, 0.05F)),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(56, 0).mirror(false)
                .addBox(-3F, -2F, -2F, 4F, 12F, 4F, new CubeDeformation(0.3F, 0.3F, 0.3F))
                .texOffs(42, 16).mirror(false)
                .addBox(-3.75F, -2.5F, -2.5F, 5F, 2F, 5F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(102, 0).mirror(false)
                .addBox(-3.5F, 4F, -2.5F, 5F, 4F, 5F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(-5F, 2F, 0F));
        rightArm.addOrReplaceChild("blaster", CubeListBuilder.create()
                .texOffs(0, 30).mirror(false)
                .addBox(-2F, 9.6F, -1F, 2F, 1F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        rightArm.addOrReplaceChild("cannon", CubeListBuilder.create()
                .texOffs(0, 16).mirror(false)
                .addBox(-5.6F, 2F, -1.5F, 2F, 6F, 3F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(10, 25).mirror(false)
                .addBox(-6F, 3F, -2F, 3F, 1F, 4F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(24, 25).mirror(false)
                .addBox(-6F, 6F, -2F, 3F, 1F, 4F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(8, 30).mirror(false)
                .addBox(-6.3F, 4F, -0.5F, 1F, 2F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(38, 25).mirror(false)
                .addBox(-5.6F, 8F, -1F, 2F, 3F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        rightArm.addOrReplaceChild("heavy_cannon", CubeListBuilder.create()
                .texOffs(88, 0).mirror(false)
                .addBox(-6.6F, 1F, -2F, 3F, 7F, 4F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(76, 16).mirror(false)
                .addBox(-7F, 2F, -2.5F, 4F, 1F, 5F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(94, 16).mirror(false)
                .addBox(-7F, 6F, -2.5F, 4F, 1F, 5F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(52, 25).mirror(false)
                .addBox(-6.2F, -1F, -1F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(60, 25).mirror(false)
                .addBox(-6.2F, 8F, -2F, 2F, 3F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(66, 25).mirror(false)
                .addBox(-6.2F, 8F, 1F, 2F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        PartDefinition leftArm = root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(56, 0).mirror()
                .addBox(-1F, -2F, -2F, 4F, 12F, 4F, new CubeDeformation(0.3F, 0.3F, 0.3F))
                .texOffs(42, 16).mirror()
                .addBox(-1.25F, -2.5F, -2.5F, 5F, 2F, 5F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(102, 0).mirror()
                .addBox(-1.5F, 4F, -2.5F, 5F, 4F, 5F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(5F, 2F, 0F));
        leftArm.addOrReplaceChild("blaster", CubeListBuilder.create()
                .texOffs(0, 30).mirror()
                .addBox(0F, 9.6F, -1F, 2F, 1F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        leftArm.addOrReplaceChild("cannon", CubeListBuilder.create()
                .texOffs(0, 16).mirror()
                .addBox(3.6F, 2F, -1.5F, 2F, 6F, 3F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(10, 25).mirror()
                .addBox(3F, 3F, -2F, 3F, 1F, 4F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(24, 25).mirror()
                .addBox(3F, 6F, -2F, 3F, 1F, 4F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(8, 30).mirror()
                .addBox(5.3F, 4F, -0.5F, 1F, 2F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(38, 25).mirror()
                .addBox(3.6F, 8F, -1F, 2F, 3F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        leftArm.addOrReplaceChild("heavy_cannon", CubeListBuilder.create()
                .texOffs(88, 0).mirror()
                .addBox(3.6F, 1F, -2F, 3F, 7F, 4F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(76, 16).mirror()
                .addBox(3F, 2F, -2.5F, 4F, 1F, 5F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(94, 16).mirror()
                .addBox(3F, 6F, -2.5F, 4F, 1F, 5F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(52, 25).mirror()
                .addBox(4.2F, -1F, -1F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(60, 25).mirror()
                .addBox(4.2F, 8F, -2F, 2F, 3F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(66, 25).mirror()
                .addBox(4.2F, 8F, 1F, 2F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    static LayerDefinition legs() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(),
                PartPose.offset(-5F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(),
                PartPose.offset(5F, 2F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 0).mirror(false)
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.28F, 0.28F, 0.28F))
                .texOffs(16, 0).mirror(false)
                .addBox(-1.5F, 4F, -3F, 3F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 0).mirror()
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.28F, 0.28F, 0.28F))
                .texOffs(16, 0).mirror()
                .addBox(-1.5F, 4F, -3F, 3F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, 128, 32);
    }

    static LayerDefinition boots() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(),
                PartPose.offset(-5F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(),
                PartPose.offset(5F, 2F, 0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(72, 0).mirror(false)
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.45F, 0.45F, 0.45F)),
                PartPose.offset(-1.9F, 12F, 0F));
        rightLeg.addOrReplaceChild("thruster", CubeListBuilder.create()
                .texOffs(112, 16).mirror(false)
                .addBox(-1.5F, 5F, 2.3F, 3F, 4F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(72, 25).mirror(false)
                .addBox(-2F, 4.6F, 2.1F, 4F, 1F, 3F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(86, 25).mirror(false)
                .addBox(-1F, 9F, 2.5F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(46, 25).mirror(false)
                .addBox(-3.2F, 5.5F, 0.5F, 1F, 3F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        rightLeg.addOrReplaceChild("mega_thruster", CubeListBuilder.create()
                .texOffs(10, 16).mirror(false)
                .addBox(-1.9F, 2.5F, 2.4F, 2F, 7F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(18, 16).mirror(false)
                .addBox(0.1F, 2.5F, 2.4F, 2F, 7F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(12, 30).mirror(false)
                .addBox(-1.9F, 3.5F, 2.4F, 4F, 1F, 2F, new CubeDeformation(0.15F, 0F, 0.15F))
                .texOffs(24, 30).mirror(false)
                .addBox(-1.9F, 7.5F, 2.4F, 4F, 1F, 2F, new CubeDeformation(0.15F, 0F, 0.15F))
                .texOffs(36, 30).mirror(false)
                .addBox(-1.5F, 1.5F, 2.9F, 1F, 1F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(40, 30).mirror(false)
                .addBox(0.5F, 1.5F, 2.9F, 1F, 1F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(94, 25).mirror(false)
                .addBox(-1.9F, 9.5F, 2.4F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(102, 25).mirror(false)
                .addBox(0.1F, 9.5F, 2.4F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(36, 16).mirror(false)
                .addBox(-3F, 3F, 1F, 1F, 6F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(72, 0).mirror()
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.45F, 0.45F, 0.45F)),
                PartPose.offset(1.9F, 12F, 0F));
        leftLeg.addOrReplaceChild("thruster", CubeListBuilder.create()
                .texOffs(112, 16).mirror()
                .addBox(-1.5F, 5F, 2.3F, 3F, 4F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(72, 25).mirror()
                .addBox(-2F, 4.6F, 2.1F, 4F, 1F, 3F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(86, 25).mirror()
                .addBox(-1F, 9F, 2.5F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(46, 25).mirror()
                .addBox(2.2F, 5.5F, 0.5F, 1F, 3F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        leftLeg.addOrReplaceChild("mega_thruster", CubeListBuilder.create()
                .texOffs(10, 16).mirror()
                .addBox(-0.1F, 2.5F, 2.4F, 2F, 7F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(18, 16).mirror()
                .addBox(-2.1F, 2.5F, 2.4F, 2F, 7F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(12, 30).mirror()
                .addBox(-2.1F, 3.5F, 2.4F, 4F, 1F, 2F, new CubeDeformation(0.15F, 0F, 0.15F))
                .texOffs(24, 30).mirror()
                .addBox(-2.1F, 7.5F, 2.4F, 4F, 1F, 2F, new CubeDeformation(0.15F, 0F, 0.15F))
                .texOffs(36, 30).mirror()
                .addBox(0.5F, 1.5F, 2.9F, 1F, 1F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(40, 30).mirror()
                .addBox(-1.5F, 1.5F, 2.9F, 1F, 1F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(94, 25).mirror()
                .addBox(-0.1F, 9.5F, 2.4F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(102, 25).mirror()
                .addBox(-2.1F, 9.5F, 2.4F, 2F, 2F, 2F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(36, 16).mirror()
                .addBox(2F, 3F, 1F, 1F, 6F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    private SuitModelLayers() {
    }
}
