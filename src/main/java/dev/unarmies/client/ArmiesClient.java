package dev.unarmies.client;

import dev.unarmies.ArmiesMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class ArmiesClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        dev.unarmies.Control.OPEN_MENU = ArmiesClient::openMenu;
        for (var type : ArmiesMod.TYPES.values()) EntityRendererRegistry.register(type, ArmyRenderer::new);
    }

    /** Opens the control screen. Looks the method up by reflection because the "set screen" method has been renamed between versions. */
    static void openMenu() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        ArmyMenuScreen screen = new ArmyMenuScreen();
        for (java.lang.reflect.Method m : net.minecraft.client.Minecraft.class.getMethods()) {
            if (m.getParameterCount() == 1 && m.getParameterTypes()[0] == net.minecraft.client.gui.screens.Screen.class && m.getName().toLowerCase().contains("setscreen")) {
                try { m.invoke(mc, screen); return; } catch (ReflectiveOperationException e) { /* try the next one */ }
            }
        }
    }
}
