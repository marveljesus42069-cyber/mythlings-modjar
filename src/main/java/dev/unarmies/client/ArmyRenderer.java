package dev.unarmies.client;

import dev.unarmies.ArmiesMod;
import dev.unarmies.ArmyEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class ArmyRenderer extends HumanoidMobRenderer<ArmyEntity, ArmyRenderState, ArmyModel> {
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    public ArmyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ArmyModel(), 0.5f);
        this.addLayer(new HumanoidArmorLayer<>(this,
                ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, ctx.getModelSet(), ArmyModel::new),
                ctx.getEquipmentRenderer()));
    }

    @Override
    public ArmyRenderState createRenderState() { return new ArmyRenderState(); }

    @Override
    public void extractRenderState(ArmyEntity entity, ArmyRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.texture = CACHE.computeIfAbsent(entity.skin(), s -> ArmiesMod.id(s + ".png"));
    }

    @Override
    public Identifier getTextureLocation(ArmyRenderState state) { return state.texture; }
}
