package dev.unarmies.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Player-shaped body for 64x64 skins. The second skin layer (jacket, sleeves, pants) is added as children of
 * the body/arms/legs so it moves with them; the hat layer comes from HumanoidModel itself.
 */
public class ArmyModel extends HumanoidModel<ArmyRenderState> {
    public ArmyModel() { this(bakeWithOverlay()); }

    public ArmyModel(ModelPart root) { super(root); }

    private static ModelPart bakeWithOverlay() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0f);
        PartDefinition root = mesh.getRoot();
        CubeDeformation d = new CubeDeformation(0.25f);
        root.getChild("body").addOrReplaceChild("jacket",
                CubeListBuilder.create().texOffs(16, 32).addBox(-4.0f, 0.0f, -2.0f, 8.0f, 12.0f, 4.0f, d), PartPose.ZERO);
        root.getChild("right_arm").addOrReplaceChild("right_sleeve",
                CubeListBuilder.create().texOffs(40, 32).addBox(-3.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, d), PartPose.ZERO);
        root.getChild("left_arm").addOrReplaceChild("left_sleeve",
                CubeListBuilder.create().texOffs(48, 48).addBox(-1.0f, -2.0f, -2.0f, 4.0f, 12.0f, 4.0f, d), PartPose.ZERO);
        root.getChild("right_leg").addOrReplaceChild("right_pants",
                CubeListBuilder.create().texOffs(0, 32).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, d), PartPose.ZERO);
        root.getChild("left_leg").addOrReplaceChild("left_pants",
                CubeListBuilder.create().texOffs(0, 48).addBox(-2.0f, 0.0f, -2.0f, 4.0f, 12.0f, 4.0f, d), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }
}
