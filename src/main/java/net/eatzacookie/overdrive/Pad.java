package net.eatzacookie.overdrive;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWGamepadState;

/**
 * Gamepad access through GLFW. refresh() polls (at most once per frame, optionally capped to a poll rate) and runs
 * every stick / trigger / button through the signal chain, so the rest of the mod reads finished values.
 * Works with any controller GLFW has a gamepad mapping for (Xbox, PlayStation, Switch Pro, generic XInput/DInput pads...).
 */
public final class Pad {
    public static final int LT = Codes.LT, RT = Codes.RT;
    private static final GLFWGamepadState S = GLFWGamepadState.create();

    static {   // Codes mirrors GLFW's ids; fail loudly rather than mis-map buttons if that ever changes.
        boolean ok = GLFW.GLFW_GAMEPAD_BUTTON_A == Codes.A && GLFW.GLFW_GAMEPAD_BUTTON_B == Codes.B && GLFW.GLFW_GAMEPAD_BUTTON_X == Codes.X
                && GLFW.GLFW_GAMEPAD_BUTTON_Y == Codes.Y && GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER == Codes.LB && GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER == Codes.RB
                && GLFW.GLFW_GAMEPAD_BUTTON_BACK == Codes.BACK && GLFW.GLFW_GAMEPAD_BUTTON_START == Codes.START && GLFW.GLFW_GAMEPAD_BUTTON_GUIDE == Codes.GUIDE
                && GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB == Codes.L3 && GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB == Codes.R3
                && GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP == Codes.D_UP && GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT == Codes.D_RIGHT
                && GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN == Codes.D_DOWN && GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT == Codes.D_LEFT;
        if (!ok) throw new IllegalStateException("Overdrive: GLFW gamepad button ids differ from Codes");
    }

    public static boolean connected;
    /** Increments on every real poll; lets callers avoid acting twice on the same sample. */
    public static long serial;
    /** Seconds between the last two real polls (capped at 0.1). */
    public static float dt = 0.016f;
    /** Measured polls per second over the last full second (diagnostics). */
    public static int pollsPerSec;

    private static int id = -1;
    private static String name = "", guid = "", key = "none";
    private static long lastPollNs, lastScanNs, windowStartNs;
    private static int windowCount;

    private static StickProc lp = new StickProc(), rp = new StickProc();
    private static ClickFilter clickL = new ClickFilter(), clickR = new ClickFilter();
    private static final float[] outL = new float[2], outR = new float[2], moveV = new float[2], lookV = new float[2];
    private static final float[] trig = new float[2];
    private static final boolean[] trigDown = new boolean[2], btn = new boolean[Codes.BUTTON_COUNT], rawBtn = new boolean[Codes.BUTTON_COUNT];

    private Pad() {}

    // ------------------------------------------------------------------ polling
    /** Polls and processes the controller. Cheap to call repeatedly in one frame. Returns true if a controller is present. */
    public static boolean refresh() {
        long now = System.nanoTime();
        int hz = Config.d.pollHz;
        long minGap = Math.max(500_000L, hz > 0 ? 1_000_000_000L / hz : 0L);
        if (connected && now - lastPollNs < minGap) return true;
        if (!connected && now - lastScanNs < 500_000_000L) return false;
        lastScanNs = now;
        if (!read()) {
            if (connected) Hud.toast(T.tr("Controller disconnected"));
            connected = false; id = -1; return false;
        }
        dt = Util.clamp((now - lastPollNs) / 1e9f, 0.0001f, 0.1f);
        lastPollNs = now;
        connected = true;
        serial++;
        windowCount++;
        if (now - windowStartNs >= 1_000_000_000L) { pollsPerSec = windowCount; windowCount = 0; windowStartNs = now; }
        process(now / 1_000_000L);
        return true;
    }

    private static boolean read() {
        if (id >= 0 && GLFW.glfwJoystickIsGamepad(id) && GLFW.glfwGetGamepadState(id, S)) return true;
        for (int i = GLFW.GLFW_JOYSTICK_1; i <= GLFW.GLFW_JOYSTICK_LAST; i++) {
            if (GLFW.glfwJoystickIsGamepad(i) && GLFW.glfwGetGamepadState(i, S)) { select(i); return true; }
        }
        return false;
    }

    private static void select(int i) {
        id = i;
        String n = GLFW.glfwGetGamepadName(i);
        name = n == null ? "Controller" : n;
        String g = GLFW.glfwGetJoystickGUID(i);
        guid = g == null ? "" : g;
        String old = key;
        key = name;
        resetFilters();
        if (!key.equals(old)) Config.controllerChanged(key);
        Hud.toast(T.tr("Controller connected") + ": " + name);
        if (!Config.d.welcomed) { Config.d.welcomed = true; Config.save(); Hud.toast(T.tr("Press") + " " + Glyph.name(Codes.BACK, Config.p().ui.glyphs, family()) + " " + T.tr("to open Overdrive settings")); }
    }

    private static void process(long nowMs) {
        Profile p = Config.p();
        Calib c = Config.calib();
        lp.process(S.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X), S.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y), c.lcx, c.lcy, c.lRange, p.left, dt, outL);
        rp.process(S.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X), S.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y), c.rcx, c.rcy, c.rRange, p.right, dt, outR);
        float[] mv = p.swapSticks ? outR : outL, lk = p.swapSticks ? outL : outR;
        moveV[0] = mv[0]; moveV[1] = mv[1]; lookV[0] = lk[0]; lookV[1] = lk[1];

        trigger(0, (S.axes(GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER) + 1f) / 2f, c.ltRest, c.ltMax, p.trigIn.left);
        trigger(1, (S.axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER) + 1f) / 2f, c.rtRest, c.rtMax, p.trigIn.right);

        for (int i = 0; i < Codes.BUTTON_COUNT; i++) btn[i] = rawBtn[i] = S.buttons(i) == GLFW.GLFW_PRESS;
        btn[Codes.L3] = clickL.update(rawBtn[Codes.L3], p.click.left, p.click.holdMs, p.click.doubleMs, nowMs);
        btn[Codes.R3] = clickR.update(rawBtn[Codes.R3], p.click.right, p.click.holdMs, p.click.doubleMs, nowMs);
    }

    private static void trigger(int i, float raw, float rest, float max, Profile.Trig1 t) {
        trig[i] = Curves.trigger(raw, rest, max, t.low, t.high, t.expo);
        if (!trigDown[i] && trig[i] >= t.press) trigDown[i] = true;
        else if (trigDown[i] && trig[i] <= t.release) trigDown[i] = false;
    }

    /** Clears filter state (call when the profile, calibration or controller changes). */
    public static void resetFilters() { lp.reset(); rp.reset(); clickL = new ClickFilter(); clickR = new ClickFilter(); }

    // ------------------------------------------------------------------ processed values
    /** Movement stick after calibration, filtering, dead zone, curve and smoothing (accounts for swapped sticks). */
    public static float[] move() { return moveV; }
    /** Look stick, same processing. */
    public static float[] look() { return lookV; }
    /** Processed output of the PHYSICAL left / right stick (settings belong to the physical stick). */
    public static float[] processed(boolean left) { return left ? outL : outR; }
    /** Trigger value 0..1 after calibration, dead zones and response exponent. */
    public static float trigger(boolean left) { return trig[left ? 0 : 1]; }
    public static float rawTrigger(boolean left) { return (S.axes(left ? GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER : GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER) + 1f) / 2f; }

    /** Raw hardware axis values (no calibration). */
    public static float[] rawStick(boolean left) {
        int ax = left ? GLFW.GLFW_GAMEPAD_AXIS_LEFT_X : GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X;
        return new float[]{S.axes(ax), S.axes(ax + 1)};
    }
    public static float rawAxis(int glfwAxis) { return S.axes(glfwAxis); }
    /** Calibrated but unprocessed position (what the dead zone sees, before anti-drift). */
    public static float[] calibrated(boolean left) { StickProc s = left ? lp : rp; return new float[]{s.calX, s.calY}; }
    public static float driftEstimate(boolean left) { return (left ? lp : rp).driftEstimate; }
    public static float[] antiDriftOffset(boolean left) { StickProc s = left ? lp : rp; return new float[]{s.compX, s.compY}; }

    // ------------------------------------------------------------------ buttons
    /** Button / trigger state as seen by gameplay (stick-click filter applied). */
    public static boolean down(int code) {
        if (code == LT) return trigDown[0];
        if (code == RT) return trigDown[1];
        return code >= 0 && code < Codes.BUTTON_COUNT && btn[code];
    }
    /** Physical state, ignoring the stick-click filter. Used when capturing bindings and by diagnostics. */
    public static boolean rawDown(int code) {
        if (code == LT) return trigDown[0];
        if (code == RT) return trigDown[1];
        return code >= 0 && code < Codes.BUTTON_COUNT && rawBtn[code];
    }
    public static int anyDown() {
        for (int c : Codes.ALL) if (rawDown(c)) return c;
        return -1;
    }

    // ------------------------------------------------------------------ identity
    public static String name() { return connected ? name : "No controller"; }
    public static String guid() { return guid; }
    /** Stable key used for per-controller calibration and profile assignment. */
    public static String key() { return connected ? key : "none"; }
    public static Glyph.Family family() {
        Glyph.Family f = Haptics.family();
        if (f != Glyph.Family.UNKNOWN) return f;
        String n = name.toLowerCase();
        if (n.contains("xbox") || n.contains("xinput")) return Glyph.Family.XBOX;
        if (n.contains("dualsense") || n.contains("dualshock") || n.contains("playstation") || n.contains("ps4") || n.contains("ps5") || n.contains("wireless controller")) return Glyph.Family.PLAYSTATION;
        if (n.contains("nintendo") || n.contains("switch") || n.contains("pro controller") || n.contains("joy-con")) return Glyph.Family.NINTENDO;
        return connected ? Glyph.Family.GENERIC : Glyph.Family.UNKNOWN;
    }

    /** Label for a button under the active profile's prompt style. */
    public static String label(int code) { return Glyph.name(code, Config.p().ui.glyphs, family()); }
    public static String label(Profile.Bind b) { return Glyph.name(b, Config.p().ui.glyphs, family()); }
}
