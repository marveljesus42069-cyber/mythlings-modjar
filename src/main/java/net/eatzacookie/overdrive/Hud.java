package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/** In-game overlays (button guide, radial hotbar, toasts, diagnostics) and the preview widgets used by the settings screens. */
public final class Hud {
    public static final int ACCENT = 0xFF3B82F6, PANEL = 0x0A0D14, PILL = 0x16213A, TEXT = 0xFFE6EEFF, MUTED = 0xFF7C8BA8, WARN = 0xFFE5484D, OK = 0xFF3DD68C;

    private static String toast = "";
    private static long toastAt;
    private static final java.util.ArrayDeque<String> queued = new java.util.ArrayDeque<>();
    private static long guideAppear;
    private static boolean guideWasVisible;

    private Hud() {}

    /** Shows a pop-up; if one is already showing the new one waits its turn. */
    public static void toast(String s) {
        if (!Config.p().ui.toast) return;
        if (toast.isEmpty() || System.currentTimeMillis() - toastAt >= 2200) { toast = s; toastAt = System.currentTimeMillis(); }
        else if (queued.size() < 4) queued.add(s);
    }

    static int argb(float alpha, int rgb) { return ((int) (Util.clamp01(alpha) * 255) << 24) | (rgb & 0xFFFFFF); }
    private static int mix(int a, int b, float t) {
        int r = (int) Util.lerp((a >> 16) & 255, (b >> 16) & 255, t), g = (int) Util.lerp((a >> 8) & 255, (b >> 8) & 255, t), bl = (int) Util.lerp(a & 255, b & 255, t);
        return (r << 16) | (g << 8) | bl;
    }

    public static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.d.enabled || mc.player == null) return;
        long now = System.currentTimeMillis();
        if (now - toastAt >= 2200 && !queued.isEmpty()) { toast = queued.poll(); toastAt = now; }
        if (now - toastAt < 2200 && !toast.isEmpty()) {
            float a = now - toastAt > 1700 ? 1f - (now - toastAt - 1700) / 500f : 1f;
            int w = mc.font.width(toast) + 16, x = (g.guiWidth() - w) / 2;
            g.fill(x, 8, x + w, 26, argb(0.8f * a, PANEL)); g.fill(x, 26, x + w, 27, argb(a, ACCENT));
            g.text(mc.font, toast, x + 8, 13, argb(a, TEXT), false);
        }
        if (!Pad.connected || mc.screen != null) { guideWasVisible = false; return; }
        Profile p = Config.p();
        if (Handler.radialOpen) radial(g, mc, g.guiWidth() / 2, g.guiHeight() / 2, p.radial, Handler.radialHover);
        guide(g, mc, p.ui, now);
        if (p.ui.diagHud) diagHud(g, mc);
    }

    // ------------------------------------------------------------------ button guide
    private static void guide(GuiGraphicsExtractor g, Minecraft mc, Profile.Ui ui, long now) {
        if (ui.guide == Profile.GuideMode.OFF || ui.guideActions.isEmpty()) return;
        long idle = now - Handler.lastActivityMs;
        float a = 1f;
        if (ui.guide == Profile.GuideMode.ACTIVITY) {
            if (idle > ui.guideFadeMs) { guideWasVisible = false; return; }
            long fadeStart = ui.guideFadeMs - 1000;
            if (idle > fadeStart) a = 1f - (idle - fadeStart) / 1000f;
        }
        if (!guideWasVisible) { guideWasVisible = true; guideAppear = now; }
        float slide = 1f;
        if (ui.animate) { float t = Util.clamp01((now - guideAppear) / 250f); slide = 1f - (1f - t) * (1f - t); }
        a *= slide;
        int yOff = ui.animate ? Math.round((1f - slide) * 10f) : 0;

        Font f = mc.font;
        java.util.List<Action> acts = new java.util.ArrayList<>();
        for (String n : ui.guideActions) { try { acts.add(Action.valueOf(n)); } catch (IllegalArgumentException ignored) { } }
        int total = -6;
        for (Action ac : acts) total += pillWidth(f, ac) + 6;
        int x = (g.guiWidth() - total) / 2, y = (ui.guideTop ? 34 : g.guiHeight() - 56) + yOff;
        for (Action ac : acts) x += pill(g, f, ac, x, y, a, ui.animate) + 6;
    }

    private static int pillWidth(Font f, Action a) { return 3 + Icons.width(f, Config.bind(a), Config.p().ui.glyphs, Pad.family()) + 8 + 5 + f.width(T.tr(a.label)) + 8; }

    private static int pill(GuiGraphicsExtractor g, Font f, Action a, int x, int y, float alpha, boolean animate) {
        Profile.Bind bd = Config.bind(a);
        var st = Config.p().ui.glyphs;
        var fam = Pad.family();
        int kw = Icons.width(f, bd, st, fam) + 8, w = pillWidth(f, a);
        float lit = animate ? Util.clamp01(Handler.pressAnim[a.ordinal()]) : 0f;
        g.fill(x, y, x + w, y + 16, argb(0.8f * alpha, PANEL));
        g.fill(x + 3, y + 2, x + 3 + kw, y + 14, argb(alpha, mix(0x3B82F6, 0xBFD8FF, lit)));
        Icons.draw(g, f, bd, x + 7, y + 4, st, fam, alpha);
        g.text(f, T.tr(a.label), x + 3 + kw + 5, y + 4, argb(alpha, 0xE6EEFF), false);
        return w;
    }

    // ------------------------------------------------------------------ radial hotbar
    /** Draws the radial menu. hover is a hotbar slot index or -1. Used in-game and as the settings preview. */
    public static void radial(GuiGraphicsExtractor g, Minecraft mc, int cx, int cy, Profile.Radial r, int hover) {
        int rad = r.size, pad = 26;
        float op = r.opacity;
        g.fill(cx - rad - pad, cy - rad - pad, cx + rad + pad, cy + rad + pad, argb(0.8f * op, PANEL));
        double sector = Math.PI * 2 / 9, off = Math.toRadians(r.rotate);
        for (int i = 0; i < 9; i++) {
            int slot = r.reverse ? (9 - i) % 9 : i;
            double a = i * sector + off;
            int x = cx + (int) Math.round(Math.sin(a) * rad) - 11, y = cy - (int) Math.round(Math.cos(a) * rad) - 11;
            boolean hov = slot == hover, cur = mc.player != null && slot == mc.player.getInventory().getSelectedSlot();
            g.fill(x - 1, y - 1, x + 23, y + 23, argb(op, hov ? 0x3B82F6 : (cur ? 0x2A4C8F : PILL)));
            if (mc.player != null) {
                ItemStack s = mc.player.getInventory().getItem(slot);
                if (!s.isEmpty()) g.renderItem(s, x + 3, y + 3);
            } else g.centeredText(mc.font, String.valueOf(slot + 1), x + 11, y + 7, TEXT);
        }
        if (r.names) {
            String name = "Flick right stick";
            if (hover >= 0) {
                name = mc.player != null ? mc.player.getInventory().getItem(hover).getHoverName().getString() : "Slot " + (hover + 1);
                if (name.isEmpty()) name = "Empty";
            }
            g.centeredText(mc.font, name, cx, cy - 4, TEXT);
        }
    }

    // ------------------------------------------------------------------ preview widgets
    /**
     * Stick tester: the dead zone shape (red inner, blue outer), the calibrated raw position (grey) and the processed output (blue).
     * Positions are in -1..1.
     */
    public static void stickDial(GuiGraphicsExtractor g, int cx, int cy, int r, Profile.Stick s, float rx, float ry, float px, float py) {
        g.fill(cx - r, cy - r, cx + r, cy + r, 0xFF0D1422);
        float iy = s.inY(), oy = s.outY();
        if (s.shape == Profile.Shape.SQUARE) {
            box(g, cx, cy, Math.round(r * s.outerX), Math.round(r * oy), 0xFF2A4C8F);
            box(g, cx, cy, Math.round(r * s.innerX), Math.round(r * iy), WARN);
        } else {
            for (int i = 0; i < 72; i++) {
                double a = i * Math.PI * 2 / 72, sn = Math.sin(a), cs = Math.cos(a);
                dot(g, cx + (int) Math.round(sn * r * s.outerX), cy - (int) Math.round(cs * r * oy), 0xFF2A4C8F);
                dot(g, cx + (int) Math.round(sn * r * s.innerX), cy - (int) Math.round(cs * r * iy), WARN);
            }
        }
        marker(g, cx + Math.round(rx * r), cy + Math.round(ry * r), 2, MUTED);
        marker(g, cx + Math.round(px * r), cy + Math.round(py * r), 3, ACCENT);
    }
    private static void dot(GuiGraphicsExtractor g, int x, int y, int c) { g.fill(x, y, x + 1, y + 1, c); }
    private static void marker(GuiGraphicsExtractor g, int x, int y, int h, int c) { g.fill(x - h, y - h, x + h, y + h, c); }
    private static void box(GuiGraphicsExtractor g, int cx, int cy, int hx, int hy, int c) {
        g.fill(cx - hx, cy - hy, cx + hx + 1, cy - hy + 1, c); g.fill(cx - hx, cy + hy, cx + hx + 1, cy + hy + 1, c);
        g.fill(cx - hx, cy - hy, cx - hx + 1, cy + hy + 1, c); g.fill(cx + hx, cy - hy, cx + hx + 1, cy + hy + 1, c);
    }

    /** Response curve plot: input magnitude (x) against output (y), with a live marker at the current stick deflection. */
    public static void curveGraph(GuiGraphicsExtractor g, int x, int y, int w, int h, Profile.Curve c, float liveIn, float liveOut) {
        g.fill(x, y, x + w, y + h, 0xFF0D1422);
        box(g, x + w / 2, y + h / 2, w / 2, h / 2, 0xFF2A4C8F);
        for (int i = 0; i <= w; i++) {
            float v = Curves.apply(c, i / (float) w);
            dot(g, x + i, y + h - Math.round(v * h), TEXT);
        }
        if (liveIn > 0f) marker(g, x + Math.round(liveIn * w), y + h - Math.round(liveOut * h), 2, ACCENT);
    }

    /** Trigger bar with press (accent) and release (muted) thresholds. */
    public static void triggerBar(GuiGraphicsExtractor g, int x, int y, int w, int h, float value, Profile.Trig1 t) {
        g.fill(x, y, x + w, y + h, 0xFF0D1422);
        g.fill(x, y, x + Math.round(value * w), y + h, value >= t.press ? ACCENT : 0xFF2A4C8F);
        g.fill(x + Math.round(t.press * w), y - 2, x + Math.round(t.press * w) + 1, y + h + 2, TEXT);
        g.fill(x + Math.round(t.release * w), y - 2, x + Math.round(t.release * w) + 1, y + h + 2, MUTED);
    }

    private static void diagHud(GuiGraphicsExtractor g, Minecraft mc) {
        float[] l = Pad.processed(true), r = Pad.processed(false);
        int y = 4;
        String[] lines = {
                String.format("Overdrive  %s  [%s]", Config.p().name, Config.layoutNow),
                String.format("L %.2f %.2f   R %.2f %.2f   LT %.2f RT %.2f", l[0], l[1], r[0], r[1], Pad.trigger(true), Pad.trigger(false)),
                String.format("polls/s %d   handler %.0f us", Pad.pollsPerSec, Handler.frameCostUs)
        };
        for (String s : lines) { g.text(mc.font, s, 4, y, TEXT, true); y += 10; }
    }
}
