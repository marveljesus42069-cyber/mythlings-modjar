package net.eatzacookie.overdrive;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;

public class Overdrive implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        // Main input pass: every rendered frame while the in-game HUD draws.
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("overdrive", "controller_hud"), (graphics, tickCounter) -> {
            Handler.frame();
            Hud.render(graphics);
        });
        // Fallback for when the HUD isn't drawing (F1 hidden HUD, title screen): still per frame while any screen renders...
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) ->
                ScreenEvents.afterExtract(screen).register((s, graphics, mx, my, delta) -> {
                    if (System.currentTimeMillis() - Handler.lastFrameMs > 4) Handler.frame();
                    SlotNav.render(graphics, s);
                }));
        // ...and at tick rate when nothing else is rendering (e.g. HUD hidden in-world, so Hide HUD can always be undone).
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (System.currentTimeMillis() - Handler.lastFrameMs > 150) Handler.frame();
        });
        ClientTickEvents.START_CLIENT_TICK.register(Handler::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> { Config.save(); T.dump(); });
    }
}
