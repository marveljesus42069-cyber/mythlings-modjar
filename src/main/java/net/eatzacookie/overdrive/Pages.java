package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static net.eatzacookie.overdrive.OptionScreen.*;

/** The settings pages. Every control here is wired to a field that gameplay code reads. */
public final class Pages {
    private Pages() {}

    // page-local selections (which stick / trigger / event is being edited)
    private static boolean editRight = false, editRightTrig = false;
    private static Events.Situation selSit = Events.Situation.BOW;
    private static Events.Haptic selHap = Events.Haptic.DAMAGE;
    private static String vibPresetSel = "Default", adaptPresetSel = "Default";

    private static Profile p() { return Config.p(); }
    private static boolean adv() { return Config.d.advancedUi; }
    private static Minecraft mc() { return Minecraft.getInstance(); }

    /** Opens a child page whose "parent" is the screen currently showing. */
    static void open(Function<Screen, Screen> make) { Minecraft m = mc(); m.setScreen(make.apply(m.screen)); }

    // ------------------------------------------------------------------ hub
    static List<Opt> hub() {
        List<Opt> r = new ArrayList<>();
        r.add(section("Profile"));
        r.add(button("Active profile: " + p().name, () -> open(ProfilesScreen::new)));
        r.add(toggle("Controller support", () -> Config.d.enabled, v -> Config.d.enabled = v));
        r.add(section("Settings"));
        r.add(button("Look & Aiming...", () -> open(parent -> look(parent))));
        r.add(button("Sticks & Dead Zones...", () -> open(parent -> sticks(parent))));
        r.add(button("Calibration...", () -> open(CalibrationScreen::new)));
        r.add(button("Triggers...", () -> open(parent -> triggers(parent))));
        r.add(button("Adaptive Triggers...", () -> open(parent -> adaptive(parent))));
        r.add(button("Vibration...", () -> open(parent -> vibration(parent))));
        r.add(button("Buttons & Layouts...", () -> open(parent -> buttons(parent))));
        r.add(button("Radial Menu...", () -> open(parent -> radial(parent))));
        r.add(button("Interface & Navigation...", () -> open(parent -> interfacePage(parent))));
        r.add(button("Live Diagnostics...", () -> open(DiagnosticsScreen::new)));
        r.add(section("More"));
        r.add(toggle("Advanced options", () -> Config.d.advancedUi, v -> Config.d.advancedUi = v, true));
        if (adv()) r.add(button("Advanced...", () -> open(parent -> advanced(parent))));
        return r;
    }

    // ------------------------------------------------------------------ look & aiming
    /** The stick that currently controls the camera (the right stick unless sticks are swapped). */
    private static Profile.Stick lookStick() { return p().swapSticks ? p().left : p().right; }

    static OptionScreen look(Screen parent) {
        return new OptionScreen(parent, "Look & Aiming", "Degrees per second at full stick tilt", Pages::lookRows)
                .withPreview((g, rc) -> curvePreview(g, rc, lookStick()));
    }

    private static List<Opt> lookRows() {
        List<Opt> r = new ArrayList<>();
        var l = p().look; var st = lookStick();
        float max = Config.d.extendedSens ? 6000f : 1500f;
        r.add(section("Sensitivity"));
        r.add(slider("Master sensitivity", 0.05f, 5f, 0.01f, Fmt.PCT, () -> l.master, v -> l.master = v));
        r.add(logSlider("Look speed X", 20f, max, Fmt.DPS, () -> l.normal.x, v -> l.normal.x = v));
        if (l.linkY) r.add(slider("Vertical = horizontal x", 0.2f, 3f, 0.01f, Fmt.X, () -> l.yRatio, v -> l.yRatio = v));
        else r.add(logSlider("Look speed Y", 20f, max, Fmt.DPS, () -> l.normal.y, v -> l.normal.y = v));
        r.add(toggle("Link Y to X (one number)", () -> l.linkY, v -> l.linkY = v, true));
        r.add(toggle("Invert Y", () -> l.invertY, v -> l.invertY = v));
        r.add(section("Aiming sensitivity"));
        r.add(logSlider("Aim speed X", 10f, max, Fmt.DPS, () -> l.aim.x, v -> l.aim.x = v));
        if (!l.linkY) r.add(logSlider("Aim speed Y", 10f, max, Fmt.DPS, () -> l.aim.y, v -> l.aim.y = v));
        r.add(toggle("Use while using an item", () -> l.aimOnUse, v -> l.aimOnUse = v, true));
        if (l.aimOnUse) r.add(toggle("  ...only bows and crossbows", () -> l.aimBowOnly, v -> l.aimBowOnly = v));
        r.add(toggle("Use while attacking", () -> l.aimOnAttack, v -> l.aimOnAttack = v));
        r.add(section("Aim slowdown"));
        r.add(slider("Slowdown strength", 0f, 0.9f, 0.01f, Fmt.PCT, () -> l.slowStrength, v -> l.slowStrength = v));
        r.add(toggle("When a target is under the crosshair", () -> l.slowOnTarget, v -> l.slowOnTarget = v));
        r.add(toggle("While aiming", () -> l.slowWhileAiming, v -> l.slowWhileAiming = v));
        r.add(toggle("While attacking", () -> l.slowWhileAttacking, v -> l.slowWhileAttacking = v));
        r.add(section("Response curve"));
        if (!st.linkCurve) {
            r.add(note("Per-axis curves are on. Edit them in", Hud.MUTED));
            r.add(note("Sticks & Dead Zones (advanced).", Hud.MUTED));
        } else {
            r.add(cycleEnum("Curve", Profile.CurveType.values(), () -> st.curveX.type, v -> setCurveType(st.curveX, v)));
            if (st.curveX.type == Profile.CurveType.EXPONENTIAL)
                r.add(slider("Curve strength", -0.6f, 3f, 0.05f, Fmt.F2, () -> st.curveX.strength, v -> st.curveX.strength = v));
            if (st.curveX.type == Profile.CurveType.DYNAMIC)
                r.add(slider("Curve strength", 0f, 4f, 0.05f, Fmt.F2, () -> st.curveX.strength, v -> st.curveX.strength = v));
            if (st.curveX.type == Profile.CurveType.CUSTOM)
                r.add(button("Edit curve points...", () -> open(parent -> curveScreen(parent, st.curveX, "Look curve", true))));
        }
        if (adv()) {
            r.add(section("Advanced: more ways to tune"));
            r.add(toggle("Invert X", () -> l.invertX, v -> l.invertX = v));
            r.add(logSlider("Vehicle / elytra X", 20f, max, Fmt.DPS, () -> l.vehicle.x, v -> l.vehicle.x = v));
            if (!l.linkY) r.add(logSlider("Vehicle / elytra Y", 20f, max, Fmt.DPS, () -> l.vehicle.y, v -> l.vehicle.y = v));
            r.add(section("Alternate sensitivity"));
            r.add(logSlider("Alternate X", 5f, max, Fmt.DPS, () -> l.alt.x, v -> l.alt.x = v));
            if (!l.linkY) r.add(logSlider("Alternate Y", 5f, max, Fmt.DPS, () -> l.alt.y, v -> l.alt.y = v));
            r.add(note("Replaces all other speeds while its button is on.", Hud.MUTED));
            r.add(note("Bind 'Alternate Sensitivity' (and +/- 10%) in Buttons.", Hud.MUTED));
            r.add(section("Multipliers: held item"));
            r.add(slider("Bow", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multBow, v -> l.multBow = v));
            r.add(slider("Crossbow", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multCrossbow, v -> l.multCrossbow = v));
            r.add(slider("Melee weapon", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multMelee, v -> l.multMelee = v));
            r.add(slider("Pickaxe / shovel / hoe", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multTool, v -> l.multTool = v));
            r.add(slider("Blocks", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multBlock, v -> l.multBlock = v));
            r.add(section("Multipliers: situation"));
            r.add(slider("Sneaking", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multSneak, v -> l.multSneak = v));
            r.add(slider("Sprinting", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multSprint, v -> l.multSprint = v));
            r.add(slider("Swimming / underwater", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multSwim, v -> l.multSwim = v));
            r.add(slider("In the air", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multAir, v -> l.multAir = v));
            r.add(slider("Using an item (not aim mode)", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multUse, v -> l.multUse = v));
            r.add(slider("Attacking / mining", 0.1f, 3f, 0.01f, Fmt.X, () -> l.multAttack, v -> l.multAttack = v));
            r.add(slider("Fine Aim held", 0.05f, 1.5f, 0.01f, Fmt.X, () -> l.multFine, v -> l.multFine = v));
            r.add(section("Speed limits"));
            r.add(slider("Max turn speed (0 = off)", 0f, max, 10f, v -> v < 50f ? "Off" : Math.round(v) + " deg/s", () -> l.maxSpeed, v -> l.maxSpeed = v < 50f ? 0f : v));
            r.add(slider("Low-tilt floor", 0f, 0.5f, 0.01f, v -> v <= 0f ? "Off" : Math.round(v * 100f) + "%", () -> l.minSpeed, v -> l.minSpeed = v));
            r.add(note("Floor: smallest tilt past the dead zone moves faster.", Hud.MUTED));
            r.add(section("Aim-only curve"));
            r.add(toggle("Extra curve while aiming", () -> l.aimCurveOn, v -> l.aimCurveOn = v, true));
            if (l.aimCurveOn) r.add(button("Edit aim curve...", () -> open(parent -> curveScreen(parent, l.aimCurve, "Aim curve", true))));
            r.add(section("Smoothing & timing"));
            r.add(slider("Slowdown ease-in", 0f, 500f, 5f, Fmt.MS, () -> (float) l.slowRampMs, v -> l.slowRampMs = Math.round(v)));
            r.add(toggle("Acceleration", () -> l.accelOn, v -> l.accelOn = v, true));
            if (l.accelOn) {
                r.add(slider("  Max boost", 1f, 3f, 0.05f, Fmt.X, () -> l.accelMax, v -> l.accelMax = v));
                r.add(slider("  Time to max", 50f, 3000f, 10f, Fmt.MS, () -> (float) l.accelMs, v -> l.accelMs = Math.round(v)));
                r.add(slider("  Edge threshold", 0.5f, 1f, 0.01f, Fmt.PCT, () -> l.accelThreshold, v -> l.accelThreshold = v));
            }
            r.add(toggle("Deceleration (eased stop)", () -> l.decelOn, v -> l.decelOn = v, true));
            if (l.decelOn) r.add(slider("  Stop time", 10f, 1000f, 5f, Fmt.MS, () -> (float) l.decelMs, v -> l.decelMs = Math.round(v)));
            r.add(toggle("Extended range (up to 6000 deg/s)", () -> Config.d.extendedSens, v -> Config.d.extendedSens = v, true));
        }
        return r;
    }

    private static void setCurveType(Profile.Curve c, Profile.CurveType t) {
        c.type = t;
        if (t == Profile.CurveType.EXPONENTIAL) c.strength = Util.clamp(c.strength, -0.6f, 3f);
        if (t == Profile.CurveType.DYNAMIC && c.strength < 0.1f) c.strength = 1f;
    }

    /** Live {input, output} for a stick's response curve: dead-zoned deflection before and after the curve. */
    private static float[] liveCurve(Profile.Stick s, boolean physicalLeft) {
        float[] c = Pad.calibrated(physicalLeft), o = new float[2];
        Curves.deadzone(c[0], c[1], s.shape, s.innerX, s.inY(), s.outerX, s.outY(), o);
        float in = (float) Math.hypot(o[0], o[1]);
        return new float[]{in, Curves.apply(s.curveX, in)};
    }

    private static void curvePreview(GuiGraphics g, int[] rc, Profile.Stick st) {
        boolean physLeft = st == p().left;
        float[] live = liveCurve(st, physLeft);
        var f = mc().font;
        g.drawString(f, "Response curve", rc[0], rc[1], Hud.TEXT, false);
        int size = Math.min(rc[2], 110);
        Hud.curveGraph(g, rc[0], rc[1] + 14, size, size, st.curveX, live[0], live[1]);
        g.drawString(f, "stick tilt ->", rc[0], rc[1] + 18 + size, Hud.MUTED, false);
        g.drawString(f, String.format("in %.2f  out %.2f", live[0], live[1]), rc[0], rc[1] + 30 + size, Hud.MUTED, false);
        if (!Pad.connected) g.drawString(f, "Connect a controller for live preview", rc[0], rc[1] + 44 + size, Hud.MUTED, false);
    }

    // ------------------------------------------------------------------ curve editor
    static OptionScreen curveScreen(Screen parent, Profile.Curve c, String title, boolean lookStickCurve) {
        return new OptionScreen(parent, title, "Shape how stick tilt turns into speed", () -> {
            List<Opt> r = new ArrayList<>();
            r.add(cycleEnum("Curve", Profile.CurveType.values(), () -> c.type, v -> setCurveType(c, v)));
            if (c.type == Profile.CurveType.EXPONENTIAL) r.add(slider("Strength", -0.6f, 3f, 0.05f, Fmt.F2, () -> c.strength, v -> c.strength = v));
            if (c.type == Profile.CurveType.DYNAMIC) r.add(slider("Strength", 0f, 4f, 0.05f, Fmt.F2, () -> c.strength, v -> c.strength = v));
            if (c.type == Profile.CurveType.CUSTOM) {
                for (int i = 0; i < 5; i++) {
                    final int k = i;
                    r.add(slider("Output at " + ((i + 1) * 20) + "% tilt", 0f, 1f, 0.01f, Fmt.PCT, () -> c.pts[k], v -> c.pts[k] = v));
                }
            }
            r.add(button("Reset to linear", () -> { c.type = Profile.CurveType.LINEAR; c.pts = new float[]{0.2f, 0.4f, 0.6f, 0.8f, 1f}; }, true));
            return r;
        }).withPreview((g, rc) -> {
            Profile.Stick st = lookStickCurve ? lookStick() : (editRight ? p().right : p().left);
            float[] live = liveCurve(st, st == p().left);
            int size = Math.min(rc[2], 130);
            Hud.curveGraph(g, rc[0], rc[1], size, size, c, live[0], Curves.apply(c, live[0]));
        });
    }

    // ------------------------------------------------------------------ sticks
    static OptionScreen sticks(Screen parent) {
        return new OptionScreen(parent, "Sticks & Dead Zones", "Red = inner dead zone, blue = outer limit, grey = raw, white-blue = result", Pages::stickRows)
                .withPreview((g, rc) -> {
                    int r = Math.min(46, rc[2] / 2 - 4), y = rc[1] + r + 14;
                    for (int i = 0; i < 2; i++) {
                        boolean left = i == 0;
                        Profile.Stick s = left ? p().left : p().right;
                        int cx = rc[0] + r + 2 + i * (r * 2 + 8);
                        float[] raw = Pad.calibrated(left), out = Pad.processed(left);
                        Hud.stickDial(g, cx, y, r, s, raw[0], raw[1], out[0], out[1]);
                        g.drawCenteredString(mc().font, left ? "Left" : "Right", cx, y - r - 11, left != editRight ? Hud.ACCENT : Hud.MUTED);
                        g.drawCenteredString(mc().font, String.format("%.2f, %.2f", out[0], out[1]), cx, y + r + 4, Hud.MUTED);
                    }
                    if (!Pad.connected) g.drawString(mc().font, "No controller detected", rc[0], y + r + 20, Hud.MUTED, false);
                });
    }

    private static List<Opt> stickRows() {
        List<Opt> r = new ArrayList<>();
        Profile.Stick s = editRight ? p().right : p().left;
        boolean left = !editRight;
        r.add(cycle("Editing", () -> editRight ? "Right stick" : "Left stick", () -> editRight = !editRight));
        r.add(toggle("Swap sticks (left-handed)", () -> p().swapSticks, v -> p().swapSticks = v));
        r.add(section("Dead zone"));
        r.add(cycleEnum("Shape", Profile.Shape.values(), () -> s.shape, v -> s.shape = v));
        if (s.linkDz) {
            r.add(slider("Inner dead zone", 0f, 0.8f, 0.01f, Fmt.PCT, () -> s.innerX, v -> s.innerX = v));
            r.add(slider("Outer limit", 0.3f, 1f, 0.01f, Fmt.PCT, () -> s.outerX, v -> s.outerX = v));
        } else {
            r.add(slider("Inner X (horizontal)", 0f, 0.8f, 0.01f, Fmt.PCT, () -> s.innerX, v -> s.innerX = v));
            r.add(slider("Inner Y (vertical)", 0f, 0.8f, 0.01f, Fmt.PCT, () -> s.innerY, v -> s.innerY = v));
            r.add(slider("Outer X (horizontal)", 0.3f, 1f, 0.01f, Fmt.PCT, () -> s.outerX, v -> s.outerX = v));
            r.add(slider("Outer Y (vertical)", 0.3f, 1f, 0.01f, Fmt.PCT, () -> s.outerY, v -> s.outerY = v));
        }
        r.add(toggle("Separate horizontal / vertical", () -> !s.linkDz, v -> { s.linkDz = !v; if (v) { s.innerY = s.innerX; s.outerY = s.outerX; } }, true));
        r.add(toggle("Anti-drift compensation", () -> s.antiDrift, v -> { s.antiDrift = v; Pad.resetFilters(); }));
        r.add(note(() -> {
            float d = Pad.driftEstimate(left);
            if (!Pad.connected) return "Drift check: no controller";
            return d < 0 ? "Drift check: hold the stick still..." : String.format("Drift check: %.1f%% off centre", d * 100f);
        }, Hud.MUTED));
        r.add(button("Set inner dead zone above drift", () -> {
            float d = Pad.driftEstimate(left);
            if (d >= 0) { s.innerX = Util.clamp(Math.max(s.innerX, d * 1.3f + 0.01f), 0f, 0.8f); if (!s.linkDz) s.innerY = Util.clamp(Math.max(s.innerY, d * 1.3f + 0.01f), 0f, 0.8f); }
        }, true));
        if (adv()) {
            r.add(section("Advanced"));
            r.add(slider("Input gain", 0.5f, 3f, 0.01f, Fmt.X, () -> s.gain, v -> s.gain = v));
            r.add(note("Gain: reach full tilt with less travel.", Hud.MUTED));
            r.add(toggle("Separate X / Y curves", () -> !s.linkCurve, v -> { s.linkCurve = !v; if (v) s.curveY = s.curveX.copy(); }, true));
            if (s.linkCurve) r.add(button("Edit response curve...", () -> open(parent -> curveScreen(parent, s.curveX, (left ? "Left" : "Right") + " stick curve", false))));
            else {
                r.add(button("Edit horizontal curve...", () -> open(parent -> curveScreen(parent, s.curveX, "Horizontal curve", false))));
                r.add(button("Edit vertical curve...", () -> open(parent -> curveScreen(parent, s.curveY, "Vertical curve", false))));
            }
            r.add(slider("Smoothing", 0f, 250f, 1f, Fmt.MS, () -> s.smoothMs, v -> s.smoothMs = v));
            r.add(note("Smoothing trades responsiveness for steadiness.", Hud.MUTED));
            r.add(cycleEnum("Noise filter", Profile.Filter.values(), () -> s.filter, v -> { s.filter = v; Pad.resetFilters(); }));
            if (s.filter == Profile.Filter.JITTER_GATE) r.add(slider("Jitter gate", 0f, 0.1f, 0.005f, Fmt.F2, () -> s.jitter, v -> s.jitter = v));
        }
        return r;
    }

    // ------------------------------------------------------------------ triggers (input)
    static OptionScreen triggers(Screen parent) {
        return new OptionScreen(parent, "Triggers", "How far you pull before an action fires", Pages::triggerRows)
                .withPreview((g, rc) -> {
                    var f = mc().font;
                    for (int i = 0; i < 2; i++) {
                        boolean left = i == 0;
                        Profile.Trig1 t = left ? p().trigIn.left : p().trigIn.right;
                        int y = rc[1] + 16 + i * 40;
                        g.drawString(f, left ? "Left trigger" : "Right trigger", rc[0], y - 12, left != editRightTrig ? Hud.ACCENT : Hud.MUTED, false);
                        Hud.triggerBar(g, rc[0], y, 150, 10, Pad.trigger(left), t);
                        g.drawString(f, String.format("%.2f", Pad.trigger(left)), rc[0] + 156, y + 1, Hud.MUTED, false);
                    }
                    g.drawString(f, "white line = press, grey line = release", rc[0], rc[1] + 100, Hud.MUTED, false);
                });
    }

    private static List<Opt> triggerRows() {
        List<Opt> r = new ArrayList<>();
        Profile.Trig1 t = editRightTrig ? p().trigIn.right : p().trigIn.left;
        r.add(cycle("Editing", () -> editRightTrig ? "Right trigger" : "Left trigger", () -> editRightTrig = !editRightTrig));
        r.add(slider("Dead zone (start)", 0f, 0.6f, 0.01f, Fmt.PCT, () -> t.low, v -> t.low = v));
        r.add(slider("Max (full pull)", 0.4f, 1f, 0.01f, Fmt.PCT, () -> t.high, v -> t.high = v));
        r.add(slider("Press point", 0.05f, 0.95f, 0.01f, Fmt.PCT, () -> t.press, v -> { t.press = v; t.release = Math.min(t.release, v); }));
        r.add(slider("Release point", 0.02f, 0.95f, 0.01f, Fmt.PCT, () -> t.release, v -> t.release = Math.min(v, t.press)));
        if (adv()) r.add(slider("Response (sensitivity)", 0.3f, 3f, 0.01f, Fmt.F2, () -> t.expo, v -> t.expo = v));
        r.add(note("Release below press = no flicker near the edge.", Hud.MUTED));
        r.add(note("Calibrate pull range under Calibration.", Hud.MUTED));
        return r;
    }

    // ------------------------------------------------------------------ adaptive triggers
    static OptionScreen adaptive(Screen parent) {
        return new OptionScreen(parent, "Adaptive Triggers", "DualSense / DualSense Edge only", Pages::adaptiveRows)
                .withStatus(Haptics::status);
    }

    private static List<Opt> adaptiveRows() {
        List<Opt> r = new ArrayList<>();
        var c = Haptics.caps();
        if (Haptics.sdlLoaded() && Haptics.hasPad() && !c.adaptiveTriggers()) {
            notes(r, "Adaptive triggers are not available on the connected controller (" + c.name() + ", " + c.type() + "). They need a DualSense or DualSense Edge.", Hud.WARN, 40);
            r.add(note("Use the Vibration page for rumble instead.", Hud.MUTED));
            return r;
        }
        if (!Haptics.sdlLoaded()) notes(r, "SDL3 isn't loaded, so effects can't be sent. See the README to install it. Settings below are saved for later.", Hud.WARN, 40);
        else if (!Haptics.hasPad()) r.add(note("No DualSense detected; effects apply once one connects.", Hud.MUTED));
        else if (c.connection().equals("Wireless")) notes(r, "Connected over Bluetooth: SDL sends the effects wirelessly, but behaviour can differ from USB.", Hud.MUTED, 40);

        Profile.Adaptive a = p().adaptive;
        r.add(toggle("Adaptive triggers", () -> a.enabled, v -> a.enabled = v));
        r.add(slider("Overall intensity", 0f, 1.5f, 0.01f, Fmt.PCT, () -> a.master, v -> a.master = v));
        if (!Haptics.hasPad() || c.rgbLed()) r.add(toggle("Lightbar colour", () -> a.lightbar, v -> a.lightbar = v));
        r.add(section("Effect for"));
        r.add(cycleEnum("Situation", Events.Situation.values(), () -> selSit, v -> selSit = v));
        Profile.TFx fx = a.get(selSit);
        r.add(toggle("Enabled", () -> fx.on, v -> fx.on = v));
        r.add(cycleEnum("Effect", Profile.EffectMode.values(), () -> fx.mode, v -> { fx.mode = v; fx.sanitize(); }));
        int startMin = fx.mode == Profile.EffectMode.WEAPON ? 2 : 0, startMax = fx.mode == Profile.EffectMode.WEAPON ? 7 : fx.mode == Profile.EffectMode.BOW ? 7 : 9;
        r.add(slider("Starts at (activation)", startMin, startMax, 1f, Fmt.INT, () -> (float) fx.start, v -> { fx.start = Math.round(v); fx.sanitize(); }));
        if (fx.mode != Profile.EffectMode.FEEDBACK)
            r.add(slider("Ends at", 1f, 8f, 1f, Fmt.INT, () -> (float) fx.end, v -> { fx.end = Math.round(v); fx.sanitize(); }));
        r.add(slider("Resistance (1-8)", 1f, 8f, 1f, Fmt.INT, () -> (float) fx.strength, v -> fx.strength = Math.round(v)));
        if (fx.mode == Profile.EffectMode.BOW) r.add(slider("Release snap (1-8)", 1f, 8f, 1f, Fmt.INT, () -> (float) fx.snap, v -> fx.snap = Math.round(v)));
        r.add(slider("Custom intensity", 0f, 1.5f, 0.01f, Fmt.PCT, () -> fx.intensity, v -> fx.intensity = v));
        int bound = Config.bind(selSit.attackSide() ? Action.ATTACK : Action.USE).in;
        r.add(note(bound == Codes.LT || bound == Codes.RT ? "Felt on " + Pad.label(bound) + " (your " + (selSit.attackSide() ? "Attack" : "Use") + " button)"
                : (selSit.attackSide() ? "Attack" : "Use") + " isn't on a trigger: no effect", Hud.MUTED));
        r.add(button("Feel it (3 s)", () -> Triggers.test(selSit)));
        r.add(section("Presets"));
        r.add(cycleList("Preset", Config::adaptPresetNames, () -> adaptPresetSel, n -> { adaptPresetSel = n; p().adaptive = Config.adaptPreset(n); }));
        r.add(button("Save current as new preset", () -> {
            String n = "My triggers " + (Config.d.adaptPresets.size() + 1); Config.saveAdaptPreset(n); adaptPresetSel = n;
        }, true));
        if (Config.d.adaptPresets.containsKey(adaptPresetSel))
            r.add(button("Delete this preset", () -> { Config.deleteAdaptPreset(adaptPresetSel); adaptPresetSel = "Default"; }, true));
        return r;
    }

    // ------------------------------------------------------------------ vibration
    static OptionScreen vibration(Screen parent) {
        return new OptionScreen(parent, "Vibration", "Rumble from gameplay events", Pages::vibrationRows).withStatus(Haptics::status);
    }

    private static List<Opt> vibrationRows() {
        List<Opt> r = new ArrayList<>();
        var c = Haptics.caps();
        if (Haptics.sdlLoaded() && Haptics.hasPad() && !c.rumble()) {
            notes(r, "The connected controller (" + c.name() + ") reports no rumble support.", Hud.WARN, 40);
            return r;
        }
        if (!Haptics.sdlLoaded()) notes(r, "SDL3 isn't loaded, so vibration can't be sent. See the README to install it. Settings below are saved for later.", Hud.WARN, 40);
        else if (!Haptics.hasPad()) r.add(note("No controller detected via SDL3.", Hud.MUTED));
        Profile.Vib v = p().vib;
        r.add(toggle("Vibration", () -> v.enabled, x -> v.enabled = x));
        r.add(slider("Global intensity", 0f, 2f, 0.01f, Fmt.PCT, () -> v.global, x -> v.global = x));
        r.add(slider("Left (heavy) motor", 0f, 2f, 0.01f, Fmt.PCT, () -> v.left, x -> v.left = x));
        r.add(slider("Right (light) motor", 0f, 2f, 0.01f, Fmt.PCT, () -> v.right, x -> v.right = x));
        boolean impulse = c.triggerRumble();
        if (impulse) r.add(toggle("Impulse trigger motors", () -> v.triggerMotors, x -> v.triggerMotors = x));
        r.add(section("Per-event"));
        r.add(cycle("Event", () -> selHap.label, () -> {
            Events.Haptic[] all = Events.Haptic.values();
            do { selHap = all[(selHap.ordinal() + 1) % all.length]; } while (selHap == Events.Haptic.BOW_DRAW && Haptics.hasPad() && !impulse);
        }));
        Profile.Fx f = v.get(selHap);
        r.add(toggle("Enabled", () -> f.on, x -> f.on = x));
        r.add(slider("Strength", 0f, 2f, 0.01f, Fmt.PCT, () -> f.strength, x -> f.strength = x));
        r.add(slider("Left motor", 0f, 2f, 0.01f, Fmt.PCT, () -> f.left, x -> f.left = x));
        r.add(slider("Right motor", 0f, 2f, 0.01f, Fmt.PCT, () -> f.right, x -> f.right = x));
        r.add(slider("Duration", 0.2f, 4f, 0.05f, Fmt.X, () -> f.duration, x -> f.duration = x));
        r.add(button("Test this event", () -> Rumble.test(selHap)));
        if (selHap == Events.Haptic.BOW_DRAW) r.add(note("Impulse triggers (Xbox One / Series) only.", Hud.MUTED));
        r.add(section("Presets"));
        r.add(cycleList("Preset", Config::vibPresetNames, () -> vibPresetSel, n -> { vibPresetSel = n; p().vib = Config.vibPreset(n); }));
        r.add(button("Save current as new preset", () -> {
            String n = "My vibration " + (Config.d.vibPresets.size() + 1); Config.saveVibPreset(n); vibPresetSel = n;
        }, true));
        if (Config.d.vibPresets.containsKey(vibPresetSel))
            r.add(button("Delete this preset", () -> { Config.deleteVibPreset(vibPresetSel); vibPresetSel = "Default"; }, true));
        return r;
    }

    // ------------------------------------------------------------------ buttons & layouts
    static OptionScreen buttons(Screen parent) {
        return new OptionScreen(parent, "Buttons & Layouts", "Bindings, layouts, hold / toggle", Pages::buttonRows);
    }

    private static List<Opt> buttonRows() {
        List<Opt> r = new ArrayList<>();
        var l = p().layouts;
        List<String> names = new ArrayList<>(l.sets.keySet());
        r.add(button("Rebind buttons...", () -> open(BindScreen::new)));
        r.add(button("Mod & other keybinds...", () -> open(ModKeysScreen::new)));
        r.add(section("Layouts"));
        r.add(cycleEnum("Layout switching", Profile.LayoutMode.values(), () -> l.mode, v -> l.mode = v));
        r.add(note("Auto: combat layout with weapons / bows,", Hud.MUTED));
        r.add(note("building layout with blocks.", Hud.MUTED));
        r.add(cycleList("Normal layout", () -> names, () -> l.base, n -> l.base = n));
        r.add(cycleList("Combat layout", () -> names, () -> l.combat, n -> l.combat = n));
        r.add(cycleList("Building layout", () -> names, () -> l.build, n -> l.build = n));
        r.add(section("Hold or toggle"));
        for (Action a : Action.values()) {
            if (!a.togglable) continue;
            r.add(cycle(a.label.replace(" (hold)", ""), () -> p().isToggle(a) ? "Toggle" : "Hold", () -> p().toggle.put(a.name(), !p().isToggle(a))));
        }
        r.add(section("Movement"));
        r.add(toggle("Auto-sprint (push stick fully)", () -> p().autoSprint, v -> p().autoSprint = v, true));
        if (p().autoSprint && adv()) r.add(slider("Auto-sprint threshold", 0.5f, 1f, 0.01f, Fmt.PCT, () -> p().autoSprintAt, v -> p().autoSprintAt = v));
        r.add(toggle("Keep Use held when switching items", () -> p().keepHold, v -> p().keepHold = v));
        r.add(toggle("Fast block placing", () -> p().fastPlace, v -> p().fastPlace = v, true));
        if (p().fastPlace) {
            r.add(slider("  Delay between blocks", 0f, 3f, 1f, v -> Math.round(v) + (Math.round(v) == 1 ? " tick" : " ticks"), () -> (float) p().fastPlaceTicks, v -> p().fastPlaceTicks = Math.round(v)));
            r.add(note("Vanilla = 4 ticks. Many servers don't allow this.", Hud.MUTED));
        }
        r.add(section("Stick clicks (L3 / R3)"));
        var c = p().click;
        r.add(cycleEnum("L3 behaviour", Profile.ClickMode.values(), () -> c.left, v -> { c.left = v; Pad.resetFilters(); }));
        r.add(cycleEnum("R3 behaviour", Profile.ClickMode.values(), () -> c.right, v -> { c.right = v; Pad.resetFilters(); }));
        if (c.left == Profile.ClickMode.LONG_PRESS || c.right == Profile.ClickMode.LONG_PRESS)
            r.add(slider("Long-press time", 100f, 1500f, 10f, Fmt.MS, () -> (float) c.holdMs, v -> c.holdMs = Math.round(v)));
        if (c.left == Profile.ClickMode.DOUBLE_CLICK || c.right == Profile.ClickMode.DOUBLE_CLICK)
            r.add(slider("Double-click window", 100f, 800f, 10f, Fmt.MS, () -> (float) c.doubleMs, v -> c.doubleMs = Math.round(v)));
        return r;
    }

    // ------------------------------------------------------------------ radial
    static OptionScreen radial(Screen parent) {
        return new OptionScreen(parent, "Radial Menu", "Hold the Radial button and flick the right stick", Pages::radialRows)
                .withPreview((g, rc) -> {
                    Profile.Radial rd = p().radial;
                    float[] lk = Pad.look();
                    int hover = Math.hypot(lk[0], lk[1]) > rd.sens ? Handler.sectorAt(lk[0], lk[1], rd) : -1;
                    int cx = rc[0] + rc[2] / 2, cy = rc[1] + rc[3] / 2;
                    Hud.radial(g, mc(), cx, cy, rd, hover);
                });
    }

    private static List<Opt> radialRows() {
        List<Opt> r = new ArrayList<>();
        var rd = p().radial;
        r.add(toggle("Radial hotbar", () -> rd.enabled, v -> rd.enabled = v));
        r.add(slider("Size", 30f, 120f, 1f, Fmt.PX, () -> (float) rd.size, v -> rd.size = Math.round(v)));
        r.add(slider("Opacity", 0.1f, 1f, 0.01f, Fmt.PCT, () -> rd.opacity, v -> rd.opacity = v));
        r.add(slider("Stick sensitivity", 0.15f, 0.95f, 0.01f, Fmt.PCT, () -> rd.sens, v -> rd.sens = v));
        r.add(note("How far to push before a slot highlights.", Hud.MUTED));
        r.add(slider("Rotation", -180f, 180f, 1f, Fmt.DEG, () -> rd.rotate, v -> rd.rotate = v));
        r.add(toggle("Reverse slot order", () -> rd.reverse, v -> rd.reverse = v));
        r.add(toggle("Show item name", () -> rd.names, v -> rd.names = v));
        r.add(cycleEnum("Select slot", Profile.ConfirmMode.values(), () -> rd.confirm, v -> rd.confirm = v));
        r.add(note("Release = pick on letting go. Button = press Jump.", Hud.MUTED));
        return r;
    }

    // ------------------------------------------------------------------ interface & navigation
    static OptionScreen interfacePage(Screen parent) {
        return new OptionScreen(parent, "Interface & Navigation", "Prompts, button guide, menu control", Pages::interfaceRows)
                .withPreview((g, rc) -> {
                    Profile.Stick tmp = new Profile.Stick();
                    tmp.innerX = p().ui.navDead; tmp.outerX = 1f;
                    float[] c = Pad.calibrated(true);
                    int r = Math.min(46, rc[2] / 2 - 4);
                    g.drawString(mc().font, "Menu stick threshold", rc[0], rc[1], Hud.TEXT, false);
                    Hud.stickDial(g, rc[0] + r + 2, rc[1] + r + 14, r, tmp, c[0], c[1], c[0], c[1]);
                    g.drawString(mc().font, "Prompt example: " + Pad.label(Codes.A) + " / " + Pad.label(Codes.B) + " / " + Pad.label(Codes.LB) + " / " + Pad.label(Codes.RT), rc[0], rc[1] + 2 * r + 24, Hud.MUTED, false);
                });
    }

    private static List<Opt> interfaceRows() {
        List<Opt> r = new ArrayList<>();
        var u = p().ui;
        r.add(section("Button prompts"));
        r.add(cycleEnum("Prompt style", Profile.Glyphs.values(), () -> u.glyphs, v -> u.glyphs = v));
        r.add(cycleEnum("Button guide", Profile.GuideMode.values(), () -> u.guide, v -> u.guide = v));
        if (u.guide == Profile.GuideMode.ACTIVITY) r.add(slider("Hide after", 1f, 30f, 0.5f, v -> String.format("%.1f s", v), () -> u.guideFadeMs / 1000f, v -> u.guideFadeMs = Math.round(v * 1000f)));
        if (u.guide != Profile.GuideMode.OFF) {
            r.add(toggle("Guide at top of screen", () -> u.guideTop, v -> u.guideTop = v));
            r.add(toggle("Animated guide", () -> u.animate, v -> u.animate = v));
            r.add(section("Actions in the guide"));
            for (Action a : Action.values()) {
                r.add(toggle(a.label.replace(" (hold)", ""), () -> u.guideActions.contains(a.name()), v -> {
                    if (v && !u.guideActions.contains(a.name())) u.guideActions.add(a.name()); else if (!v) u.guideActions.remove(a.name());
                }));
            }
        }
        r.add(section("Menu navigation"));
        r.add(toggle("Controller menu navigation", () -> Config.d.menuNav, v -> Config.d.menuNav = v));
        r.add(slider("Stick threshold", 0.3f, 0.9f, 0.01f, Fmt.PCT, () -> u.navDead, v -> u.navDead = v));
        r.add(slider("First repeat delay", 100f, 1500f, 10f, Fmt.MS, () -> (float) u.navDelay, v -> u.navDelay = Math.round(v)));
        r.add(slider("Repeat interval", 25f, 500f, 5f, Fmt.MS, () -> (float) u.navRepeat, v -> u.navRepeat = Math.round(v)));
        r.add(toggle("Speed up while held", () -> u.navAccel, v -> u.navAccel = v));
        r.add(slider("List scroll speed", 0.2f, 4f, 0.05f, Fmt.X, () -> u.scroll, v -> u.scroll = v));
        r.add(toggle("Inventory slot navigation", () -> u.slotNav, v -> u.slotNav = v));
        r.add(toggle("Profile / layout pop-ups", () -> u.toast, v -> u.toast = v));
        return r;
    }

    // ------------------------------------------------------------------ advanced
    private static final int[] POLL = {0, 60, 125, 250, 500, 1000};
    static OptionScreen advanced(Screen parent) {
        return new OptionScreen(parent, "Advanced", "For players who want everything", Pages::advancedRows);
    }
    private static List<Opt> advancedRows() {
        List<Opt> r = new ArrayList<>();
        r.add(section("Input polling"));
        r.add(cycle("Poll rate cap", () -> Config.d.pollHz == 0 ? "Every frame" : Config.d.pollHz + " Hz", () -> {
            int i = 0; for (int k = 0; k < POLL.length; k++) if (POLL[k] == Config.d.pollHz) i = k;
            Config.d.pollHz = POLL[(i + 1) % POLL.length];
        }));
        r.add(note(() -> "Measured: " + Pad.pollsPerSec + " polls / second", Hud.MUTED));
        notes(r, "The controller is read once per rendered frame. A cap only reduces CPU work and is not a latency feature.", Hud.MUTED, 40);
        r.add(section("Diagnostics"));
        r.add(toggle("In-game diagnostics overlay", () -> p().ui.diagHud, v -> p().ui.diagHud = v));
        r.add(button("Open live diagnostics...", () -> open(DiagnosticsScreen::new)));
        r.add(section("Maintenance"));
        r.add(toggle("Extended sensitivity range", () -> Config.d.extendedSens, v -> Config.d.extendedSens = v));
        r.add(button("Reset built-in profiles", Config::resetBuiltins));
        return r;
    }
}
