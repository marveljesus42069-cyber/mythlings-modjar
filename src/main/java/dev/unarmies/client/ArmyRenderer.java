package dev.unstableunits.client;

import dev.unstableunits.ArmiesMod;
import dev.unstableunits.ArmyEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public class ArmyRenderer extends HumanoidMobRenderer<ArmyEntity, ArmyRenderState, ArmyModel> {
    private static final Map<String, Identifier> CACHE = new HashMap<>();

    public ArmyRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ArmyModel(), 0.5f);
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
