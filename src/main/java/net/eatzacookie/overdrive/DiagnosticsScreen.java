package net.eatzacookie.overdrive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Live input diagnostics: what the controller reports, what Overdrive does with it, and how often it is read.
 * The handler cost shown is only Overdrive's own per-frame work; it says nothing about end-to-end latency.
 */
public class DiagnosticsScreen extends Screen {
    private final Screen parent;
    public DiagnosticsScreen(Screen parent) { super(Component.literal("Diagnostics")); this.parent = parent; }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 75, height - 26, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        Pad.refresh();
        g.fill(0, 0, width, height, 0xF00A0D14);
        g.fill(width / 2 - 170, 30, width / 2 + 170, 32, Hud.ACCENT);
        g.drawCenteredString(font, "Live Diagnostics", width / 2, 12, Hud.TEXT);
        int x = 14, y = 40;
        var caps = Haptics.caps();
        String[] info = {
                "Controller: " + Pad.name(),
                "Type: " + (caps.type().isEmpty() ? Pad.family().name().toLowerCase() : caps.type()) + (caps.connection().isEmpty() ? "" : "  (" + caps.connection() + ")"),
                "SDL3: " + Haptics.status(),
                "Rumble: " + yn(caps.rumble()) + "   Impulse triggers: " + yn(caps.triggerRumble()) + "   Lightbar: " + yn(caps.rgbLed()) + "   Adaptive: " + yn(caps.adaptiveTriggers()),
                "Reads per second: " + Pad.pollsPerSec + "   Overdrive per-frame work: " + String.format("%.0f us", Handler.frameCostUs),
                "Profile: " + Config.p().name + "   Layout: " + Config.layoutNow + "   Calibration: " + Config.calib().name,
        };
        for (String s : info) { g.drawString(font, s, x, y, Hud.MUTED, false); y += 11; }
        y += 6;
        if (!Pad.connected) { g.drawString(font, "No controller detected", x, y, Hud.WARN, false); }
        else {
            int r = 34, cy = y + r + 4;
            for (int i = 0; i < 2; i++) {
                boolean left = i == 0;
                Profile.Stick s = left ? Config.p().left : Config.p().right;
                int cx = x + r + i * (2 * r + 70);
                float[] raw = Pad.rawStick(left), cal = Pad.calibrated(left), out = Pad.processed(left);
                Hud.stickDial(g, cx, cy, r, s, cal[0], cal[1], out[0], out[1]);
                g.drawString(font, String.format("raw  %+.3f %+.3f", raw[0], raw[1]), cx + r + 4, cy - 14, Hud.MUTED, false);
                g.drawString(font, String.format("out  %+.3f %+.3f", out[0], out[1]), cx + r + 4, cy - 3, Hud.TEXT, false);
                float d = Pad.driftEstimate(left);
                g.drawString(font, d < 0 ? "drift  ..." : String.format("drift %.1f%%", d * 100), cx + r + 4, cy + 8, d > s.innerX ? Hud.WARN : Hud.MUTED, false);
            }
            int by = cy + r + 12;
            for (int i = 0; i < 2; i++) {
                boolean left = i == 0;
                Hud.triggerBar(g, x + i * 170, by, 120, 8, Pad.trigger(left), left ? Config.p().trigIn.left : Config.p().trigIn.right);
                g.drawString(font, (left ? "LT " : "RT ") + String.format("%.2f (raw %.2f)", Pad.trigger(left), Pad.rawTrigger(left)), x + i * 170, by + 12, Hud.MUTED, false);
            }
            StringBuilder b = new StringBuilder("Pressed: ");
            boolean any = false;
            for (int c : Codes.ALL) if (Pad.rawDown(c)) { b.append(Pad.label(c)).append(' '); any = true; }
            if (!any) b.append("-");
            g.drawString(font, b.toString(), x, by + 28, Hud.TEXT, false);
        }
        super.render(g, mx, my, dt);
    }

    private static String yn(boolean b) { return b ? "yes" : "no"; }
    @Override public void onClose() { minecraft.setScreen(parent); }
}
