package net.eatzacookie.overdrive;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Stick and trigger calibration.
 *  Automatic: hands off (centre + trigger rest), then roll both sticks and pull both triggers (true range).
 *  Manual: you capture each step yourself, at your own pace.
 * Calibrations are saved per controller and can be stored under names and switched between.
 */
public class CalibrationScreen extends Screen {
    private static final int INTRO = 0, A_CENTER = 1, A_RANGE = 2, M_CENTER = 3, M_LEFT = 4, M_RIGHT = 5, M_TRIG = 6, RESULTS = 9;
    private static final long CENTER_MS = 1500, RANGE_MS = 6000, CAPTURE_MS = 700;

    private final Screen parent;
    private int stage = INTRO;
    private long stageStart;
    private boolean capturing;
    private int samples;
    private double sLx, sLy, sRx, sRy, sLt, sRt;
    private float lcx, lcy, rcx, rcy, ltRest, rtRest, ltMax, rtMax, lMax, rMax;
    private String note = "";

    public CalibrationScreen(Screen parent) { super(Component.literal("Calibration")); this.parent = parent; }

    private void add(String label, int y, int w, Runnable r) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> r.run()).bounds(width / 2 - w / 2, y, w, 20).build());
    }

    @Override
    protected void init() {
        int y = height - 26;
        switch (stage) {
            case INTRO -> {
                int by = Math.max(96, height - 4 - 7 * 22);
                add("Automatic calibration", by, 200, () -> begin(A_CENTER));
                add("Manual calibration", by + 22, 200, () -> begin(M_CENTER));
                add("Calibration: " + Config.calib().name, by + 44, 200, () -> {
                    List<String> n = Config.calibNames();
                    if (n.size() > 1) Config.useCalib(n.get((n.indexOf(Config.calib().name) + 1) % n.size()));
                    rebuildWidgets();
                });
                add("Save current as new profile", by + 66, 200, () -> {
                    Calib c = Config.calib().copy(); int i = 1;
                    while (Config.d.calibs.containsKey("Calibration " + i)) i++;
                    c.name = "Calibration " + i; Config.storeCalib(c); rebuildWidgets();
                });
                add("Delete this profile", by + 88, 200, () -> { Config.deleteCalib(Config.calib().name); rebuildWidgets(); });
                add("Reset to no correction", by + 110, 200, () -> {
                    Calib c = new Calib(); c.name = Config.calib().name; Config.storeCalib(c); Handler.resetState(); rebuildWidgets();
                });
                add("Back", y, 100, this::onClose);
            }
            case M_CENTER -> { add("Capture centre", y, 120, () -> { capturing = true; stageStart = System.currentTimeMillis(); samples = 0; sLx = sLy = sRx = sRy = sLt = sRt = 0; }); }
            case M_LEFT, M_RIGHT, M_TRIG -> add("Next", y, 100, this::nextManual);
            case RESULTS -> {
                addRenderableWidget(Button.builder(Component.literal("Apply & save"), b -> apply()).bounds(width / 2 - 105, y, 100, 20).build());
                addRenderableWidget(Button.builder(Component.literal("Retry"), b -> { stage = INTRO; rebuildWidgets(); }).bounds(width / 2 + 5, y, 100, 20).build());
            }
            default -> add("Cancel", y, 100, () -> { stage = INTRO; capturing = false; rebuildWidgets(); });
        }
    }

    private void begin(int st) {
        stage = st; stageStart = System.currentTimeMillis(); samples = 0; capturing = false;
        sLx = sLy = sRx = sRy = sLt = sRt = 0;
        if (st == A_CENTER || st == M_CENTER) { lMax = rMax = 0; ltMax = rtMax = 0; }
        rebuildWidgets();
    }

    private void nextManual() {
        if (stage == M_LEFT) begin2(M_RIGHT);
        else if (stage == M_RIGHT) begin2(M_TRIG);
        else { stage = RESULTS; rebuildWidgets(); }
    }
    private void begin2(int st) { stage = st; stageStart = System.currentTimeMillis(); rebuildWidgets(); }

    private void accumulateCenter() {
        float[] l = Pad.rawStick(true), r = Pad.rawStick(false);
        sLx += l[0]; sLy += l[1]; sRx += r[0]; sRy += r[1]; sLt += Pad.rawTrigger(true); sRt += Pad.rawTrigger(false);
        samples++;
    }
    private void finishCenter() {
        lcx = (float) (sLx / samples); lcy = (float) (sLy / samples); rcx = (float) (sRx / samples); rcy = (float) (sRy / samples);
        ltRest = (float) (sLt / samples); rtRest = (float) (sRt / samples);
    }
    private void trackRange() {
        float[] l = Pad.rawStick(true), r = Pad.rawStick(false);
        lMax = Math.max(lMax, (float) Math.hypot(l[0] - lcx, l[1] - lcy));
        rMax = Math.max(rMax, (float) Math.hypot(r[0] - rcx, r[1] - rcy));
        ltMax = Math.max(ltMax, Pad.rawTrigger(true)); rtMax = Math.max(rtMax, Pad.rawTrigger(false));
    }

    private void step() {
        if (stage == INTRO || stage == RESULTS || !Pad.refresh()) return;
        long t = System.currentTimeMillis() - stageStart;
        switch (stage) {
            case A_CENTER -> {
                accumulateCenter();
                if (t >= CENTER_MS && samples > 0) { finishCenter(); begin(A_RANGE); }
            }
            case A_RANGE -> {
                trackRange();
                if (t >= RANGE_MS) { stage = RESULTS; rebuildWidgets(); }
            }
            case M_CENTER -> {
                if (capturing) {
                    accumulateCenter();
                    if (t >= CAPTURE_MS && samples > 0) { finishCenter(); lMax = rMax = 0; ltMax = rtMax = 0; begin2(M_LEFT); capturing = false; }
                }
            }
            case M_LEFT, M_RIGHT, M_TRIG -> trackRange();
            default -> { }
        }
    }

    private void apply() {
        Calib c = Config.calib().copy();
        c.lcx = lcx; c.lcy = lcy; c.rcx = rcx; c.rcy = rcy;
        if (lMax > 0.3f) c.lRange = Util.clamp(lMax, 0.7f, 1.2f);
        if (rMax > 0.3f) c.rRange = Util.clamp(rMax, 0.7f, 1.2f);
        c.ltRest = ltRest; c.rtRest = rtRest;
        if (ltMax > 0.6f) c.ltMax = ltMax;
        if (rtMax > 0.6f) c.rtMax = rtMax;
        Config.storeCalib(c);
        Handler.resetState();
        onClose();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        Pad.refresh();
        step();
        g.fill(0, 0, width, height, 0xF00A0D14);
        int cx = width / 2;
        g.fill(cx - 160, 30, cx + 160, 32, Hud.ACCENT);
        g.drawCenteredString(font, "Calibration", cx, 12, Hud.TEXT);
        g.drawCenteredString(font, Pad.connected ? Pad.name() : "No controller detected", cx, 36, Pad.connected ? Hud.MUTED : Hud.WARN);
        long t = System.currentTimeMillis() - stageStart;
        switch (stage) {
            case INTRO -> {
                g.drawCenteredString(font, "Fixes stick drift, finds each stick's true range and the trigger pull range.", cx, 50, Hud.TEXT);
                g.drawCenteredString(font, "Saved per controller. Drift readings update live while you hold still:", cx, 62, Hud.MUTED);
                g.drawCenteredString(font, drift(true) + "     " + drift(false), cx, 76, Hud.TEXT);
            }
            case A_CENTER -> { head(g, "Step 1: don't touch the controller", cx); bar(g, cx, 80, t / (float) CENTER_MS); }
            case A_RANGE -> {
                head(g, "Step 2: roll both sticks around the edge and pull both triggers fully", cx);
                bar(g, cx, 80, t / (float) RANGE_MS); dials(g, cx, 140);
            }
            case M_CENTER -> {
                head(g, "Manual 1/4: put the controller down, then press Capture centre", cx);
                if (capturing) bar(g, cx, 80, t / (float) CAPTURE_MS);
            }
            case M_LEFT -> { head(g, "Manual 2/4: roll the LEFT stick around its full edge, then Next", cx); dials(g, cx, 130); }
            case M_RIGHT -> { head(g, "Manual 3/4: roll the RIGHT stick around its full edge, then Next", cx); dials(g, cx, 130); }
            case M_TRIG -> {
                head(g, "Manual 4/4: pull both triggers fully, then Next", cx);
                g.drawCenteredString(font, String.format("LT max %.2f   RT max %.2f", ltMax, rtMax), cx, 84, Hud.MUTED);
            }
            case RESULTS -> {
                head(g, "Results", cx);
                g.drawCenteredString(font, String.format("Left stick: drift %.1f%%   range %.2f", Math.hypot(lcx, lcy) * 100, lMax), cx, 70, Hud.MUTED);
                g.drawCenteredString(font, String.format("Right stick: drift %.1f%%   range %.2f", Math.hypot(rcx, rcy) * 100, rMax), cx, 82, Hud.MUTED);
                g.drawCenteredString(font, String.format("Triggers: rest L %.2f R %.2f   max L %.2f R %.2f", ltRest, rtRest, ltMax, rtMax), cx, 94, Hud.MUTED);
                if (lMax < 0.8f || rMax < 0.8f) g.drawCenteredString(font, "A stick range looks low: Retry and roll the full edge.", cx, 112, Hud.WARN);
                else g.drawCenteredString(font, "Drift will be subtracted and ranges rescaled to 100%.", cx, 112, Hud.TEXT);
                if (ltMax < 0.6f || rtMax < 0.6f) g.drawCenteredString(font, "Trigger max not captured; the old value is kept.", cx, 124, Hud.MUTED);
            }
            default -> { }
        }
        super.render(g, mx, my, dt);
    }

    private String drift(boolean left) {
        float d = Pad.driftEstimate(left);
        return (left ? "Left: " : "Right: ") + (d < 0 ? "measuring..." : String.format("%.1f%% off centre", d * 100f));
    }
    private void head(GuiGraphics g, String s, int cx) { g.drawCenteredString(font, s, cx, 56, Hud.TEXT); }
    private void bar(GuiGraphics g, int cx, int y, float p) {
        p = Util.clamp01(p);
        g.fill(cx - 100, y, cx + 100, y + 6, 0xFF16213A);
        g.fill(cx - 100, y, cx - 100 + Math.round(200 * p), y + 6, Hud.ACCENT);
    }
    private void dials(GuiGraphics g, int cx, int cy) {
        float[] l = Pad.rawStick(true), r = Pad.rawStick(false);
        Profile.Stick a = new Profile.Stick(), b = new Profile.Stick();
        a.innerX = 0f; a.outerX = Util.clamp(lMax, 0.3f, 1f); b.innerX = 0f; b.outerX = Util.clamp(rMax, 0.3f, 1f);
        Hud.stickDial(g, cx - 60, cy, 36, a, l[0], l[1], l[0], l[1]);
        Hud.stickDial(g, cx + 60, cy, 36, b, r[0], r[1], r[0], r[1]);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
