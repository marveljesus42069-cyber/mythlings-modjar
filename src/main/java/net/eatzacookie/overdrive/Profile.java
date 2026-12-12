package net.eatzacookie.overdrive;

import java.util.*;

/**
 * One complete play-style configuration. Everything a player may want to switch at runtime
 * lives here (Competitive PvP, Casual, Building, Precision...). Hardware calibration is NOT in
 * here: it belongs to the physical controller, see {@link Calib}.
 * Plain data + sanitize(); no Minecraft or GLFW dependencies so it can be unit-tested.
 */
public final class Profile {
    public enum CurveType { LINEAR, EXPONENTIAL, DYNAMIC, CUSTOM }
    public enum Shape { CIRCULAR, SQUARE }
    public enum Filter { OFF, MEDIAN3, JITTER_GATE }
    public enum ClickMode { NORMAL, LONG_PRESS, DOUBLE_CLICK }
    public enum EffectMode { FEEDBACK, WEAPON, BOW }
    public enum Glyphs { AUTO, XBOX, PLAYSTATION, NINTENDO, GENERIC }
    public enum GuideMode { ACTIVITY, ALWAYS, OFF }
    public enum ConfirmMode { RELEASE, BUTTON }
    public enum LayoutMode { AUTO, BASE, COMBAT, BUILD }
    public enum ModMode { HOLD, TAP, TOGGLE }

    public String name = "Custom";
    public boolean swapSticks = false, autoSprint = false;
    /** Faster block placing while holding Use with a block: ticks between placements (vanilla waits 4). */
    public boolean fastPlace = false;
    /** Keep a held Use button working across a hotbar switch: the new item starts being used immediately. */
    public boolean keepHold = true;
    public int fastPlaceTicks = 1;
    public float autoSprintAt = 0.9f;
    public Look look = new Look();
    public Stick left = Stick.defaults(false), right = Stick.defaults(true);
    public TrigIn trigIn = new TrigIn();
    public Click click = new Click();
    /** Action name -> true if it toggles instead of holding. */
    public Map<String, Boolean> toggle = new HashMap<>();
    public Vib vib = Vib.defaults();
    public Adaptive adaptive = Adaptive.defaults();
    public Layouts layouts = Layouts.defaults();
    public Radial radial = new Radial();
    public Ui ui = new Ui();
    /** Controller bindings for ANY game keybind (including other mods'), keyed by the keybind's internal name. */
    public Map<String, ModKey> modKeys = new LinkedHashMap<>();

    public static final class ModKey {
        public Bind bind = new Bind();
        public ModMode mode = ModMode.HOLD;
        public ModKey() {}
        public ModKey copy() { ModKey k = new ModKey(); k.bind = bind.copy(); k.mode = mode; return k; }
    }

    // ------------------------------------------------------------------ curves
    public static final class Curve {
        public CurveType type = CurveType.LINEAR;
        public float strength = 0.6f;
        /** CUSTOM curve: output at input 0.2, 0.4, 0.6, 0.8, 1.0 (linear in between, 0 -> 0). */
        public float[] pts = {0.2f, 0.4f, 0.6f, 0.8f, 1f};
        public Curve() {}
        public Curve(CurveType t, float s) { type = t; strength = s; }
        public Curve copy() { Curve c = new Curve(type, strength); c.pts = pts.clone(); return c; }
        public void sanitize() {
            if (type == null) type = CurveType.LINEAR;
            strength = Util.clamp(strength, -0.6f, 4f);
            if (pts == null || pts.length != 5) pts = new float[]{0.2f, 0.4f, 0.6f, 0.8f, 1f};
            for (int i = 0; i < 5; i++) pts[i] = Util.clamp(pts[i], 0f, 1f);
        }
    }

    // ------------------------------------------------------------------ sticks
    public static final class Stick {
        public Shape shape = Shape.CIRCULAR;
        /** When linked, the X values are used for both axes. */
        public boolean linkDz = true, linkCurve = true, antiDrift = false;
        public float innerX = 0.12f, innerY = 0.12f, outerX = 0.95f, outerY = 0.95f;
        /** Input gain applied before the dead zone: >1 reaches full tilt with less physical travel. */
        public float gain = 1f;
        public float smoothMs = 0f, jitter = 0.02f;
        public Filter filter = Filter.OFF;
        public Curve curveX = new Curve(), curveY = new Curve();

        static Stick defaults(boolean right) {
            Stick s = new Stick();
            if (right) { s.curveX = new Curve(CurveType.EXPONENTIAL, 0.6f); s.curveY = new Curve(CurveType.EXPONENTIAL, 0.6f); }
            return s;
        }
        public float inY() { return linkDz ? innerX : innerY; }
        public float outY() { return linkDz ? outerX : outerY; }
        public Curve cy() { return linkCurve ? curveX : curveY; }
        public void sanitize() {
            if (shape == null) shape = Shape.CIRCULAR;
            if (filter == null) filter = Filter.OFF;
            if (curveX == null) curveX = new Curve();
            if (curveY == null) curveY = new Curve();
            curveX.sanitize(); curveY.sanitize();
            innerX = Util.clamp(innerX, 0f, 0.8f); innerY = Util.clamp(innerY, 0f, 0.8f);
            outerX = Util.clamp(outerX, 0.3f, 1f); outerY = Util.clamp(outerY, 0.3f, 1f);
            gain = Util.clamp(gain, 0.5f, 3f);
            smoothMs = Util.clamp(smoothMs, 0f, 250f);
            jitter = Util.clamp(jitter, 0f, 0.1f);
        }
    }

    // ------------------------------------------------------------------ look
    public static final class Sens {
        public float x, y;
        public Sens() {}
        public Sens(float x, float y) { this.x = x; this.y = y; }
    }

    public static final class Look {
        /** Degrees per second at full stick deflection (after the response curve). */
        public Sens normal = new Sens(180, 135), aim = new Sens(110, 85), vehicle = new Sens(140, 105);
        public boolean invertX = false, invertY = false;
        /** One slider that scales every sensitivity at once. */
        public float master = 1f;
        /** When on, vertical speed is always horizontal speed x yRatio (in every context), so you only tune one number. */
        public boolean linkY = false;
        public float yRatio = 0.75f;
        /** Alternate sensitivity, used while the "Alternate Sensitivity" button is active. */
        public Sens alt = new Sens(60, 45);
        /** Hard cap on turn speed per axis in deg/s (0 = no cap) and a floor so tiny tilts still move (0 = off). */
        public float maxSpeed = 0f, minSpeed = 0f;
        /** Extra response curve applied only while in the aim context. */
        public boolean aimCurveOn = false;
        public Curve aimCurve = new Curve(CurveType.EXPONENTIAL, 0.8f);
        // multipliers by held item type
        public float multBow = 1f, multCrossbow = 1f, multMelee = 1f, multTool = 1f, multBlock = 1f;
        // more situational multipliers
        public float multAir = 1f, multUse = 1f, multAttack = 1f;
        // when the "aim" sensitivity is used
        public boolean aimOnUse = true, aimBowOnly = false, aimOnAttack = false;
        // aim slowdown (sticky-aim style), multiplies whichever sensitivity is active
        public float slowStrength = 0.35f;
        public boolean slowOnTarget = true, slowWhileAiming = false, slowWhileAttacking = false;
        public int slowRampMs = 80;
        // situational multipliers
        public float multSneak = 1f, multSprint = 1f, multSwim = 1f, multFine = 0.4f;
        // acceleration / deceleration
        public boolean accelOn = false, decelOn = false;
        public float accelMax = 1.5f, accelThreshold = 0.92f;
        public int accelMs = 450, decelMs = 120;

        public void sanitize() {
            if (normal == null) normal = new Sens(180, 135);
            if (aim == null) aim = new Sens(110, 85);
            if (vehicle == null) vehicle = new Sens(140, 105);
            for (Sens s : new Sens[]{normal, aim, vehicle}) { s.x = Util.clamp(s.x, 5f, 6000f); s.y = Util.clamp(s.y, 5f, 6000f); }
            master = Util.clamp(master, 0.05f, 5f); yRatio = Util.clamp(yRatio, 0.2f, 3f);
            if (alt == null) alt = new Sens(60, 45);
            alt.x = Util.clamp(alt.x, 5f, 6000f); alt.y = Util.clamp(alt.y, 5f, 6000f);
            maxSpeed = maxSpeed <= 0f ? 0f : Util.clamp(maxSpeed, 50f, 6000f);
            minSpeed = Util.clamp(minSpeed, 0f, 0.5f);
            if (aimCurve == null) aimCurve = new Curve(CurveType.EXPONENTIAL, 0.8f);
            aimCurve.sanitize();
            multBow = Util.clamp(multBow, 0.1f, 3f); multCrossbow = Util.clamp(multCrossbow, 0.1f, 3f); multMelee = Util.clamp(multMelee, 0.1f, 3f);
            multTool = Util.clamp(multTool, 0.1f, 3f); multBlock = Util.clamp(multBlock, 0.1f, 3f);
            multAir = Util.clamp(multAir, 0.1f, 3f); multUse = Util.clamp(multUse, 0.1f, 3f); multAttack = Util.clamp(multAttack, 0.1f, 3f);
            slowStrength = Util.clamp(slowStrength, 0f, 0.9f);
            slowRampMs = Util.clamp(slowRampMs, 0, 1000);
            multSneak = Util.clamp(multSneak, 0.1f, 3f); multSprint = Util.clamp(multSprint, 0.1f, 3f);
            multSwim = Util.clamp(multSwim, 0.1f, 3f); multFine = Util.clamp(multFine, 0.05f, 1.5f);
            accelMax = Util.clamp(accelMax, 1f, 3f); accelThreshold = Util.clamp(accelThreshold, 0.5f, 1f);
            accelMs = Util.clamp(accelMs, 50, 3000); decelMs = Util.clamp(decelMs, 10, 1000);
        }
    }

    // ------------------------------------------------------------------ triggers (input side)
    public static final class Trig1 {
        public float low = 0.04f, high = 0.98f, expo = 1f, press = 0.5f, release = 0.35f;
        public void sanitize() {
            low = Util.clamp(low, 0f, 0.6f); high = Util.clamp(high, low + 0.1f, 1f);
            expo = Util.clamp(expo, 0.3f, 3f); press = Util.clamp(press, 0.05f, 0.95f);
            release = Util.clamp(release, 0.02f, press);
        }
    }
    public static final class TrigIn {
        public Trig1 left = new Trig1(), right = new Trig1();
        public void sanitize() { if (left == null) left = new Trig1(); if (right == null) right = new Trig1(); left.sanitize(); right.sanitize(); }
    }

    /** Stick-click (L3 / R3) behaviour, to prevent accidental clicks while aiming. */
    public static final class Click {
        public ClickMode left = ClickMode.NORMAL, right = ClickMode.NORMAL;
        public int holdMs = 350, doubleMs = 300;
        public void sanitize() {
            if (left == null) left = ClickMode.NORMAL; if (right == null) right = ClickMode.NORMAL;
            holdMs = Util.clamp(holdMs, 100, 1500); doubleMs = Util.clamp(doubleMs, 100, 800);
        }
    }

    // ------------------------------------------------------------------ vibration
    public static final class Fx {
        public boolean on = true;
        /** Per-event multipliers. */
        public float strength = 1f, left = 1f, right = 1f, duration = 1f;
        public Fx copy() { Fx f = new Fx(); f.on = on; f.strength = strength; f.left = left; f.right = right; f.duration = duration; return f; }
        public void sanitize() {
            strength = Util.clamp(strength, 0f, 2f); left = Util.clamp(left, 0f, 2f); right = Util.clamp(right, 0f, 2f);
            duration = Util.clamp(duration, 0.2f, 4f);
        }
    }

    public static final class Vib {
        public boolean enabled = true, triggerMotors = true;
        public float global = 1f, left = 1f, right = 1f;
        public Map<String, Fx> fx = new LinkedHashMap<>();
        public Fx get(Events.Haptic e) { return fx.computeIfAbsent(e.name(), k -> new Fx()); }
        public Vib copy() {
            Vib v = new Vib(); v.enabled = enabled; v.triggerMotors = triggerMotors; v.global = global; v.left = left; v.right = right;
            fx.forEach((k, f) -> v.fx.put(k, f.copy()));
            return v;
        }
        public static Vib defaults() { Vib v = new Vib(); for (Events.Haptic e : Events.Haptic.values()) v.fx.put(e.name(), new Fx()); return v; }
        public void sanitize() {
            if (fx == null) fx = new LinkedHashMap<>();
            for (Events.Haptic e : Events.Haptic.values()) fx.computeIfAbsent(e.name(), k -> new Fx());
            fx.values().removeIf(Objects::isNull);
            for (Fx f : fx.values()) f.sanitize();
            global = Util.clamp(global, 0f, 2f); left = Util.clamp(left, 0f, 2f); right = Util.clamp(right, 0f, 2f);
        }
    }

    // ------------------------------------------------------------------ adaptive triggers
    public static final class TFx {
        public boolean on = true;
        public EffectMode mode = EffectMode.FEEDBACK;
        /** Trigger travel zones are 0 (released) to 9 (fully pulled). start = where resistance begins. */
        public int start = 2, end = 6, strength = 4, snap = 4;
        public float intensity = 1f;
        public TFx() {}
        public TFx(EffectMode m, int start, int end, int strength, int snap) { mode = m; this.start = start; this.end = end; this.strength = strength; this.snap = snap; }
        public TFx copy() { TFx t = new TFx(mode, start, end, strength, snap); t.on = on; t.intensity = intensity; return t; }
        public void sanitize() {
            if (mode == null) mode = EffectMode.FEEDBACK;
            strength = Util.clamp(strength, 1, 8); snap = Util.clamp(snap, 1, 8);
            switch (mode) {
                case FEEDBACK -> { start = Util.clamp(start, 0, 9); end = Util.clamp(end, start, 9); }
                case WEAPON -> { start = Util.clamp(start, 2, 7); end = Util.clamp(end, start + 1, 8); }
                case BOW -> { start = Util.clamp(start, 0, 7); end = Util.clamp(end, start + 1, 8); }
            }
            intensity = Util.clamp(intensity, 0f, 1.5f);
        }
    }

    public static final class Adaptive {
        public boolean enabled = true, lightbar = true;
        public float master = 1f;
        public Map<String, TFx> fx = new LinkedHashMap<>();
        public TFx get(Events.Situation s) { return fx.computeIfAbsent(s.name(), k -> defaultFx(s)); }
        public Adaptive copy() {
            Adaptive a = new Adaptive(); a.enabled = enabled; a.lightbar = lightbar; a.master = master;
            fx.forEach((k, f) -> a.fx.put(k, f.copy()));
            return a;
        }
        public static TFx defaultFx(Events.Situation s) {
            return switch (s) {
                case BOW -> new TFx(EffectMode.BOW, 2, 7, 5, 4);
                case CROSSBOW -> new TFx(EffectMode.FEEDBACK, 3, 9, 6, 4);
                case MELEE -> new TFx(EffectMode.WEAPON, 3, 5, 5, 4);
                case CHARGED_ATTACK -> new TFx(EffectMode.FEEDBACK, 1, 9, 3, 4);
                case MINING -> new TFx(EffectMode.FEEDBACK, 1, 9, 3, 4);
                case PLACE_BLOCK -> new TFx(EffectMode.WEAPON, 4, 6, 2, 4);
                case USE_ITEM -> new TFx(EffectMode.FEEDBACK, 2, 9, 2, 4);
            };
        }
        public static Adaptive defaults() { Adaptive a = new Adaptive(); for (Events.Situation s : Events.Situation.values()) a.fx.put(s.name(), defaultFx(s)); return a; }
        public void sanitize() {
            if (fx == null) fx = new LinkedHashMap<>();
            for (Events.Situation s : Events.Situation.values()) fx.computeIfAbsent(s.name(), k -> defaultFx(s));
            fx.values().removeIf(Objects::isNull);
            for (TFx t : fx.values()) t.sanitize();
            master = Util.clamp(master, 0f, 1.5f);
        }
    }

    // ------------------------------------------------------------------ layouts / bindings
    public static final class Bind {
        /** in = the input; mod = optional modifier that must be held with it (-1 = none). */
        public int in = Codes.NONE, mod = Codes.NONE;
        public Bind() {}
        public Bind(int in, int mod) { this.in = in; this.mod = mod; }
        public Bind copy() { return new Bind(in, mod); }
        @Override public boolean equals(Object o) { return o instanceof Bind b && b.in == in && b.mod == mod; }
        @Override public int hashCode() { return in * 131 + mod; }
    }

    public static final class Layouts {
        public String base = "Default", combat = "Combat", build = "Building";
        public LayoutMode mode = LayoutMode.AUTO;
        /** layout name -> (action name -> binding). Actions missing from a layout use the Action default. */
        public Map<String, Map<String, Bind>> sets = new LinkedHashMap<>();

        public static Layouts defaults() {
            Layouts l = new Layouts();
            Map<String, Bind> def = new LinkedHashMap<>();
            for (Action a : Action.values()) def.put(a.name(), new Bind(a.defaultInput, a.defaultMod));
            l.sets.put("Default", def);
            Map<String, Bind> combat = copyOf(def);
            combat.put(Action.SWAP_OFFHAND.name(), new Bind(Codes.X, Codes.NONE));
            combat.put(Action.INVENTORY.name(), new Bind(Codes.Y, Codes.NONE));
            l.sets.put("Combat", combat);
            Map<String, Bind> build = copyOf(def);
            build.put(Action.PICK_BLOCK.name(), new Bind(Codes.Y, Codes.NONE));
            build.put(Action.SWAP_OFFHAND.name(), new Bind(Codes.Y, Codes.LB));
            l.sets.put("Building", build);
            Map<String, Bind> bj = copyOf(def);
            bj.put(Action.JUMP.name(), new Bind(Codes.LB, Codes.NONE));
            bj.put(Action.HOTBAR_PREV.name(), new Bind(Codes.A, Codes.NONE));
            l.sets.put("Bumper Jumper", bj);
            return l;
        }
        static Map<String, Bind> copyOf(Map<String, Bind> m) {
            Map<String, Bind> o = new LinkedHashMap<>();
            m.forEach((k, v) -> o.put(k, v.copy()));
            return o;
        }
        public Bind get(String layout, Action a) {
            Map<String, Bind> m = sets.get(layout);
            Bind b = m == null ? null : m.get(a.name());
            return b != null ? b : new Bind(a.defaultInput, a.defaultMod);
        }
        public void sanitize() {
            if (sets == null) sets = new LinkedHashMap<>();
            Layouts d = defaults();
            for (var e : d.sets.entrySet()) sets.putIfAbsent(e.getKey(), e.getValue());
            sets.values().removeIf(Objects::isNull);
            for (Map<String, Bind> m : sets.values()) {
                m.values().removeIf(Objects::isNull);
                for (Bind b : m.values()) {
                    if (!Codes.valid(b.in)) b.in = Codes.NONE;
                    if (!Codes.valid(b.mod) || b.in == Codes.NONE || b.mod == b.in) b.mod = Codes.NONE;
                }
            }
            if (base == null || !sets.containsKey(base)) base = "Default";
            if (combat == null || !sets.containsKey(combat)) combat = "Combat";
            if (build == null || !sets.containsKey(build)) build = "Building";
            if (mode == null) mode = LayoutMode.AUTO;
        }
    }

    // ------------------------------------------------------------------ radial + interface
    public static final class Radial {
        public boolean enabled = true, reverse = false, names = true;
        public int size = 52;
        public float opacity = 0.8f, sens = 0.5f, rotate = 0f;
        public ConfirmMode confirm = ConfirmMode.RELEASE;
        public void sanitize() {
            size = Util.clamp(size, 30, 120); opacity = Util.clamp(opacity, 0.1f, 1f);
            sens = Util.clamp(sens, 0.15f, 0.95f); rotate = Util.clamp(rotate, -180f, 180f);
            if (confirm == null) confirm = ConfirmMode.RELEASE;
        }
    }

    public static final class Ui {
        public Glyphs glyphs = Glyphs.AUTO;
        public GuideMode guide = GuideMode.ACTIVITY;
        public List<String> guideActions = new ArrayList<>(List.of("JUMP", "SNEAK", "INVENTORY", "ATTACK", "USE"));
        public boolean guideTop = false, animate = true, navAccel = true, slotNav = true, toast = true, diagHud = false;
        public int guideFadeMs = 5500, navDelay = 350, navRepeat = 90;
        public float navDead = 0.6f, scroll = 1f;
        public void sanitize() {
            if (glyphs == null) glyphs = Glyphs.AUTO;
            if (guide == null) guide = GuideMode.ACTIVITY;
            if (guideActions == null) guideActions = new ArrayList<>();
            guideActions.removeIf(s -> s == null || !isAction(s));
            guideFadeMs = Util.clamp(guideFadeMs, 1000, 30000);
            navDelay = Util.clamp(navDelay, 100, 1500); navRepeat = Util.clamp(navRepeat, 25, 500);
            navDead = Util.clamp(navDead, 0.3f, 0.9f); scroll = Util.clamp(scroll, 0.2f, 4f);
        }
        private static boolean isAction(String s) { for (Action a : Action.values()) if (a.name().equals(s)) return true; return false; }
    }

    // ------------------------------------------------------------------ whole-profile helpers
    /** Repairs anything out of range or missing (hand-edited / imported / older files). */
    public Profile sanitize() {
        if (name == null || name.isBlank()) name = "Custom";
        if (name.length() > 40) name = name.substring(0, 40);
        if (look == null) look = new Look();
        if (left == null) left = Stick.defaults(false);
        if (right == null) right = Stick.defaults(true);
        if (trigIn == null) trigIn = new TrigIn();
        if (click == null) click = new Click();
        if (toggle == null) toggle = new HashMap<>();
        if (vib == null) vib = Vib.defaults();
        if (adaptive == null) adaptive = Adaptive.defaults();
        if (layouts == null) layouts = Layouts.defaults();
        if (radial == null) radial = new Radial();
        if (ui == null) ui = new Ui();
        autoSprintAt = Util.clamp(autoSprintAt, 0.5f, 1f);
        fastPlaceTicks = Util.clamp(fastPlaceTicks, 0, 3);
        look.sanitize(); left.sanitize(); right.sanitize(); trigIn.sanitize(); click.sanitize();
        vib.sanitize(); adaptive.sanitize(); layouts.sanitize(); radial.sanitize(); ui.sanitize();
        if (modKeys == null) modKeys = new LinkedHashMap<>();
        modKeys.values().removeIf(Objects::isNull);
        modKeys.entrySet().removeIf(e -> e.getKey() == null || e.getKey().length() > 200);
        for (ModKey k : modKeys.values()) {
            if (k.bind == null) k.bind = new Bind();
            if (!Codes.valid(k.bind.in)) k.bind.in = Codes.NONE;
            if (!Codes.valid(k.bind.mod) || k.bind.in == Codes.NONE || k.bind.mod == k.bind.in) k.bind.mod = Codes.NONE;
            if (k.mode == null) k.mode = ModMode.HOLD;
        }
        toggle.keySet().removeIf(k -> { for (Action a : Action.values()) if (a.name().equals(k) && a.togglable) return false; return true; });
        return this;
    }

    public boolean isToggle(Action a) { return a.togglable && Boolean.TRUE.equals(toggle.get(a.name())); }
}
