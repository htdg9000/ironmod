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
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).mirror(false)
                .addBox(-4F, -8F, -4F, 8F, 8F, 8F, new CubeDeformation(0.7F, 0.7F, 0.7F))
                .texOffs(40, 16).mirror(false)
                .addBox(-3F, -6F, -5.2F, 6F, 6F, 1F, new CubeDeformation(0.1F, 0.15F, 0F))
                .texOffs(106, 0).mirror(false)
                .addBox(-1F, -9.25F, -4F, 2F, 1F, 8F, new CubeDeformation(0F, 0F, 0.2F))
                .texOffs(62, 16).mirror(false)
                .addBox(4.4F, -5.5F, -1.5F, 1F, 3F, 3F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(62, 16).mirror()
                .addBox(-5.4F, -5.5F, -1.5F, 1F, 3F, 3F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(0F, 0F, 0F));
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
        return LayerDefinition.create(mesh, 128, 32);
    }

    static LayerDefinition chest() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(32, 0).mirror(false)
                .addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.6F, 0.55F, 0.6F))
                .texOffs(70, 16).mirror(false)
                .addBox(-4F, 0.75F, -3.2F, 8F, 5F, 1F, new CubeDeformation(0.2F, 0F, 0F))
                .texOffs(0, 25).mirror(false)
                .addBox(-2F, 1.75F, -3.8F, 4F, 3F, 1F, new CubeDeformation(0F, 0F, 0F))
                .texOffs(16, 25).mirror(false)
                .addBox(-3F, -1.1F, 1.7F, 6F, 2F, 1F, new CubeDeformation(0.3F, 0F, 0.2F))
                .texOffs(88, 0).mirror(false)
                .addBox(-3.5F, 1F, 2.5F, 7F, 8F, 2F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition rightArm = root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(56, 0).mirror(false)
                .addBox(-3F, -2F, -2F, 4F, 12F, 4F, new CubeDeformation(0.45F, 0.45F, 0.45F))
                .texOffs(0, 16).mirror(false)
                .addBox(-3.9F, -3.3F, -2.5F, 5F, 4F, 5F, new CubeDeformation(0.25F, 0.1F, 0.25F))
                .texOffs(88, 16).mirror(false)
                .addBox(-3.8F, 0.9F, -2.5F, 5F, 1F, 5F, new CubeDeformation(0.1F, 0F, 0.1F))
                .texOffs(20, 16).mirror(false)
                .addBox(-3.5F, 3F, -2.5F, 5F, 4F, 5F, new CubeDeformation(0.1F, 0F, 0.1F)),
                PartPose.offset(-5F, 2F, 0F));
        rightArm.addOrReplaceChild("blaster", CubeListBuilder.create()
                .texOffs(54, 16).mirror(false)
                .addBox(-4.8F, 4.5F, -1F, 2F, 5F, 2F, new CubeDeformation(0F, 0F, 0F)), PartPose.ZERO);
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(56, 0).mirror()
                .addBox(-1F, -2F, -2F, 4F, 12F, 4F, new CubeDeformation(0.45F, 0.45F, 0.45F))
                .texOffs(0, 16).mirror()
                .addBox(-1.1F, -3.3F, -2.5F, 5F, 4F, 5F, new CubeDeformation(0.25F, 0.1F, 0.25F))
                .texOffs(88, 16).mirror()
                .addBox(-1.2F, 0.9F, -2.5F, 5F, 1F, 5F, new CubeDeformation(0.1F, 0F, 0.1F))
                .texOffs(20, 16).mirror()
                .addBox(-1.5F, 3F, -2.5F, 5F, 4F, 5F, new CubeDeformation(0.1F, 0F, 0.1F)),
                PartPose.offset(5F, 2F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create(),
                PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create(),
                PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, 128, 32);
    }

    static LayerDefinition legs() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild("head", CubeListBuilder.create(),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).mirror(false)
                .addBox(-4F, 0F, -2F, 8F, 12F, 4F, new CubeDeformation(0.45F, 0.45F, 0.45F))
                .texOffs(50, 0).mirror(false)
                .addBox(-4F, 9.25F, -2F, 8F, 2F, 4F, new CubeDeformation(0.75F, 0F, 0.75F))
                .texOffs(82, 0).mirror(false)
                .addBox(-1.5F, 9.25F, -3.3F, 3F, 2F, 1F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(0F, 0F, 0F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create(),
                PartPose.offset(-5F, 2F, 0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create(),
                PartPose.offset(5F, 2F, 0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(24, 0).mirror(false)
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.42F, 0.42F, 0.42F))
                .texOffs(40, 0).mirror(false)
                .addBox(-3.1F, -0.5F, -2F, 1F, 5F, 4F, new CubeDeformation(0.1F, 0F, 0.3F))
                .texOffs(74, 0).mirror(false)
                .addBox(-1.5F, 3.75F, -3.1F, 3F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(24, 0).mirror()
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.42F, 0.42F, 0.42F))
                .texOffs(40, 0).mirror()
                .addBox(2.1F, -0.5F, -2F, 1F, 5F, 4F, new CubeDeformation(0.1F, 0F, 0.3F))
                .texOffs(74, 0).mirror()
                .addBox(-1.5F, 3.75F, -3.1F, 3F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)),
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
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(72, 0).mirror(false)
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.68F, 0.68F, 0.68F))
                .texOffs(30, 25).mirror(false)
                .addBox(-2F, 10.6F, -3.4F, 4F, 2F, 1F, new CubeDeformation(0.5F, 0F, 0F))
                .texOffs(108, 16).mirror(false)
                .addBox(-2F, 11.75F, -3F, 4F, 1F, 5F, new CubeDeformation(0.75F, 0.05F, 0.35F))
                .texOffs(10, 25).mirror(false)
                .addBox(-1F, 7.75F, 2.4F, 2F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(-1.9F, 12F, 0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(72, 0).mirror()
                .addBox(-2F, 0F, -2F, 4F, 12F, 4F, new CubeDeformation(0.68F, 0.68F, 0.68F))
                .texOffs(30, 25).mirror()
                .addBox(-2F, 10.6F, -3.4F, 4F, 2F, 1F, new CubeDeformation(0.5F, 0F, 0F))
                .texOffs(108, 16).mirror()
                .addBox(-2F, 11.75F, -3F, 4F, 1F, 5F, new CubeDeformation(0.75F, 0.05F, 0.35F))
                .texOffs(10, 25).mirror()
                .addBox(-1F, 7.75F, 2.4F, 2F, 3F, 1F, new CubeDeformation(0F, 0F, 0F)),
                PartPose.offset(1.9F, 12F, 0F));
        return LayerDefinition.create(mesh, 128, 32);
    }

    private SuitModelLayers() {
    }
}
