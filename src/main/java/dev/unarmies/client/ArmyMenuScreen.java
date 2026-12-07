package dev.unarmies.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The army control screen opened by the Command Baton. Each button sends the matching /army command. */
public class ArmyMenuScreen extends Screen {
    private static final String[] LEGIONS = {"null", "mafia", "toxic", "director", "end", "d13", "sleepy", "farl", "egg", "soul",
        "law", "clown", "spider", "mist", "zam", "pirate", "parrot", "warrior", "bat", "cinder"};

    public ArmyMenuScreen() { super(Component.literal("Army Control")); }

    private void cmd(String c) { Minecraft mc = Minecraft.getInstance(); if (mc.player != null) mc.player.connection.sendCommand(c); }

    private void add(String label, String command, int x, int y, int w, boolean close) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> { cmd(command); if (close) onClose(); }).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        int cx = this.width / 2, y = Math.max(10, this.height / 2 - 120);
        StringWidget title = new StringWidget(Component.literal("Army Control"), this.font);
        title.setPosition(cx - title.getWidth() / 2, y);
        addRenderableOnly(title);
        y += 18;
        int w = 100, g = 4, left = cx - (3 * w + 2 * g) / 2;
        String[][] rows = {
            {"Follow me", "army follow", "Stay here", "army stay", "Come to me", "army come"},
            {"Attack nearest", "army attack", "Stop fighting", "army stop", "Heal all", "army heal"},
            {"Aggressive", "army aggressive", "Passive", "army passive", "Dismiss", "army dismiss"},
        };
        for (String[] r : rows) {
            for (int i = 0; i < 3; i++) add(r[i * 2], r[i * 2 + 1], left + i * (w + g), y, w, false);
            y += 24;
        }
        y += 6;
        StringWidget sel = new StringWidget(Component.literal("Control which army?"), this.font);
        sel.setPosition(cx - sel.getWidth() / 2, y);
        addRenderableOnly(sel);
        y += 14;
        add("ALL ARMIES", "army select all", cx - 50, y, 100, false);
        y += 24;
        int bw = 60, per = 5, l2 = cx - (per * bw + (per - 1) * g) / 2;
        for (int i = 0; i < LEGIONS.length; i++) {
            add(LEGIONS[i], "army select " + LEGIONS[i], l2 + (i % per) * (bw + g), y + (i / per) * 22, bw, false);
        }
        y += ((LEGIONS.length + per - 1) / per) * 22 + 6;
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose()).bounds(cx - 50, y, 100, 20).build());
    }

    @Override public boolean isPauseScreen() { return false; }
}
