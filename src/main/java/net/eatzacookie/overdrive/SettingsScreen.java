package net.eatzacookie.overdrive;

import net.minecraft.client.gui.screens.Screen;

/** Hub page. The Back / View button opens this in-game. */
public class SettingsScreen extends OptionScreen {
    public SettingsScreen(Screen parent) {
        super(parent, "Overdrive", "by eatzacookie", Pages::hub);
        withStatus(() -> Pad.connected ? Pad.name() + "  |  " + Config.p().name : "No controller detected  |  " + Config.p().name);
    }
}
