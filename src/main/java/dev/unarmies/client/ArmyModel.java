package dev.unarmies.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;

/** Plain player-shaped body (64x64 skin layout), baked directly so no layer registration is needed. */
public class ArmyModel extends HumanoidModel<ArmyRenderState> {
    public ArmyModel() {
        this(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0f), 64, 64).bakeRoot());
    }

    public ArmyModel(ModelPart root) { super(root); }
}
