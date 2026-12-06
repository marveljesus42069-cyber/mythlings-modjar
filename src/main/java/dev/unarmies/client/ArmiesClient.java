package dev.unarmies.client;

import dev.unarmies.ArmiesMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class ArmiesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (var type : ArmiesMod.TYPES.values()) EntityRendererRegistry.register(type, ArmyRenderer::new);
    }
}
