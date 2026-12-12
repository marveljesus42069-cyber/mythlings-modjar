import net.eatzacookie.overdrive.*;
import java.util.*;

public class CoreTest {
    static int fails = 0, checks = 0;
    static void ok(boolean c, String m) { checks++; if (!c) { fails++; System.out.println("FAIL: " + m); } }
    static boolean near(float a, float b, float e) { return Math.abs(a - b) <= e; }

    public static void main(String[] a) {
        // ---- curves
        Profile.Curve lin = new Profile.Curve(Profile.CurveType.LINEAR, 0);
        Profile.Curve exp = new Profile.Curve(Profile.CurveType.EXPONENTIAL, 1f);
        Profile.Curve dyn = new Profile.Curve(Profile.CurveType.DYNAMIC, 1f);
        Profile.Curve cus = new Profile.Curve(Profile.CurveType.CUSTOM, 0); cus.pts = new float[]{0.5f, 0.5f, 0.5f, 0.5f, 1f};
        for (Profile.Curve c : List.of(lin, exp, dyn, cus)) {
            ok(near(Curves.apply(c, 0f), 0f, 1e-6f), c.type + " f(0)=0");
            ok(near(Curves.apply(c, 1f), 1f, 1e-5f), c.type + " f(1)=1");
            float prev = -1; boolean mono = true;
            for (int i = 0; i <= 100; i++) { float v = Curves.apply(c, i / 100f); if (v < prev - 1e-6f) mono = false; prev = v; }
            ok(mono, c.type + " monotonic");
        }
        ok(near(Curves.apply(exp, 0.5f), 0.25f, 1e-5f), "expo strength 1 -> m^2");
        ok(near(Curves.apply(dyn, 0.5f), 0.5f, 1e-5f), "dynamic symmetric at 0.5");
        ok(Curves.apply(dyn, 0.2f) < 0.2f && Curves.apply(dyn, 0.8f) > 0.8f, "dynamic S-shape");
        ok(near(Curves.apply(cus, 0.2f), 0.5f, 1e-5f), "custom point");
        ok(near(Curves.apply(cus, 0.1f), 0.25f, 1e-5f), "custom interpolates from origin");

        // ---- dead zones
        float[] o = new float[2];
        Curves.deadzone(0.1f, 0f, Profile.Shape.CIRCULAR, 0.12f, 0.12f, 0.95f, 0.95f, o);
        ok(o[0] == 0 && o[1] == 0, "inside circular inner = 0");
        Curves.deadzone(0.95f, 0f, Profile.Shape.CIRCULAR, 0.12f, 0.12f, 0.95f, 0.95f, o);
        ok(near(o[0], 1f, 1e-4f), "at outer limit = 1");
        Curves.deadzone(0.2f, 0.2f, Profile.Shape.SQUARE, 0.3f, 0.1f, 0.95f, 0.95f, o);
        ok(o[0] == 0 && o[1] > 0, "square: separate X/Y inner (X dead, Y live)");
        Curves.deadzone(0.2f, 0f, Profile.Shape.CIRCULAR, 0.3f, 0.05f, 0.95f, 0.95f, o);
        ok(o[0] == 0, "elliptical: wide X inner swallows 0.2 on X");
        Curves.deadzone(0f, 0.2f, Profile.Shape.CIRCULAR, 0.3f, 0.05f, 0.95f, 0.95f, o);
        ok(o[1] > 0, "elliptical: narrow Y inner lets 0.2 through on Y");
        Curves.deadzone(0.7f, 0.7f, Profile.Shape.CIRCULAR, 0.9f, 0.9f, 0.5f, 0.5f, o);
        ok(!Float.isNaN(o[0]) && !Float.isNaN(o[1]), "inverted inner/outer stays finite");

        // ---- triggers
        ok(near(Curves.trigger(0.02f, 0.02f, 1f, 0.04f, 0.98f, 1f), 0f, 1e-6f), "trigger rest -> 0");
        ok(near(Curves.trigger(1f, 0f, 1f, 0.04f, 0.98f, 1f), 1f, 1e-6f), "trigger full -> 1");
        ok(near(Curves.trigger(0.8f, 0.1f, 0.9f, 0f, 1f, 1f), 0.875f, 1e-4f), "trigger rest/max rescale");

        // ---- stick chain
        Profile pr = new Profile().sanitize();
        StickProc sp = new StickProc();
        sp.process(0.05f, 0.04f, 0.05f, 0.04f, 1f, pr.right, 0.016f, o);
        ok(o[0] == 0 && o[1] == 0, "calibrated centre offset removed");
        sp.process(1f, 0f, 0f, 0f, 1f, pr.right, 0.016f, o);
        ok(near(o[0], 1f, 1e-4f), "full tilt -> 1");
        pr.right.filter = Profile.Filter.MEDIAN3; sp.reset();
        float[] seq = {0.5f, 0.5f, 0.99f, 0.5f, 0.5f}; float lastO = 0; float peak = 0;
        for (float v : seq) { sp.process(v, 0, 0, 0, 1f, pr.right, 0.016f, o); peak = Math.max(peak, o[0]); }
        ok(peak < 0.6f, "median3 removes single-sample spike, peak=" + peak);
        pr.right.filter = Profile.Filter.OFF; pr.right.smoothMs = 100; sp.reset();
        sp.process(0, 0, 0, 0, 1, pr.right, 0.016f, o);
        sp.process(1, 0, 0, 0, 1, pr.right, 0.016f, o);
        ok(o[0] > 0f && o[0] < 0.5f, "smoothing lags a step: " + o[0]);
        pr.right.smoothMs = 0;
        // anti-drift
        pr.right.antiDrift = true; sp.reset();
        for (int i = 0; i < 600; i++) sp.process(0.15f, 0.1f, 0, 0, 1, pr.right, 0.01f, o);
        ok(sp.compX > 0.1f, "anti-drift learned offset " + sp.compX);
        ok(sp.driftEstimate > 0.1f, "drift detected " + sp.driftEstimate);
        sp.process(0.15f, 0.1f, 0, 0, 1, pr.right, 0.01f, o);
        ok(o[0] == 0 && o[1] == 0, "drifting stick now reads 0 even with tiny deadzone? " + o[0] + "," + o[1]);
        pr.right.antiDrift = false; sp.reset();
        for (int i = 0; i < 600; i++) sp.process(0.15f, 0.1f, 0, 0, 1, pr.right, 0.01f, o);
        ok(sp.compX == 0f, "anti-drift off never changes centre");
        // user holding a steady 0.3 tilt must NOT be absorbed
        pr.right.antiDrift = true; sp.reset();
        for (int i = 0; i < 600; i++) sp.process(0.3f, 0f, 0, 0, 1, pr.right, 0.01f, o);
        ok(sp.compX == 0f, "deliberate 0.3 tilt not absorbed");
        // per-axis curve
        Profile.Stick st = new Profile.Stick(); st.linkCurve = false; st.curveX = new Profile.Curve(Profile.CurveType.EXPONENTIAL, 1f);
        st.curveY = new Profile.Curve(Profile.CurveType.LINEAR, 0f);
        float[] v = {0.5f, 0.5f}; Curves.curve(st, v);
        ok(near(v[0], 0.25f, 1e-5f) && near(v[1], 0.5f, 1e-5f), "per-axis curves independent");
        st.linkCurve = true; v = new float[]{0.6f, 0.8f}; Curves.curve(st, v);
        ok(near((float) Math.atan2(v[1], v[0]), (float) Math.atan2(0.8f, 0.6f), 1e-4f), "linked curve preserves direction");

        // ---- look
        Look lk = new Look(); Look.Ctx cx = new Look.Ctx(); Profile.Look lc = new Profile.Look(); float[] yp = new float[2];
        lk.compute(1f, 0f, 1f, lc, cx, yp);
        ok(near(yp[0], 180f / Look.TURN_SCALE, 0.01f), "180 deg/s at full tilt, dt=1 -> " + yp[0]);
        lk.compute(1f, 0f, 0.5f, lc, cx, yp); float half = yp[0];
        lk.compute(1f, 0f, 0.25f, lc, cx, yp);
        ok(near(half, 2 * yp[0], 0.01f), "frame-rate independent (dt scaling)");
        cx.aiming = true; lk.compute(1f, 0f, 1f, lc, cx, yp); ok(near(yp[0], 110f / Look.TURN_SCALE, 0.01f), "aim context uses aim sens");
        cx.aiming = false; cx.vehicle = true; lk.compute(1f, 0f, 1f, lc, cx, yp); ok(near(yp[0], 140f / Look.TURN_SCALE, 0.01f), "vehicle context");
        cx.aiming = true; lk.compute(1f, 0f, 1f, lc, cx, yp); ok(near(yp[0], 110f / Look.TURN_SCALE, 0.01f), "aim beats vehicle");
        cx = new Look.Ctx(); cx.fine = true; lk.compute(1f, 0f, 1f, lc, cx, yp); ok(near(yp[0], 180f * 0.4f / Look.TURN_SCALE, 0.01f), "fine multiplier");
        cx = new Look.Ctx(); cx.onTarget = true; for (int i = 0; i < 20; i++) lk.compute(1f, 0f, 0.05f, lc, cx, yp);
        ok(near(yp[0], 180f * 0.65f * 0.05f / Look.TURN_SCALE, 0.01f), "aim slowdown ramps to 35% reduction: " + yp[0]);
        lc.invertY = true; cx = new Look.Ctx(); lk.compute(0f, 1f, 1f, lc, cx, yp); ok(yp[1] < 0, "invert Y");
        lc.invertY = false; lc.accelOn = true; lk.reset(); float first = 0, last = 0;
        for (int i = 0; i < 60; i++) { lk.compute(1f, 0f, 0.016f, lc, cx, yp); if (i == 0) first = yp[0]; last = yp[0]; }
        ok(last > first * 1.4f, "acceleration ramps up: " + first + " -> " + last);
        lc.accelOn = false; lc.decelOn = true; lk.reset(); lk.compute(1f, 0f, 0.016f, lc, cx, yp);
        lk.compute(0f, 0f, 0.016f, lc, cx, yp);
        ok(yp[0] > 0f, "deceleration eases to a stop instead of cutting off");
        lk.compute(-1f, 0f, 0.016f, lc, cx, yp); ok(yp[0] < 0f, "reversal is immediate");

        // ---- expanded sensitivity
        { Look k2 = new Look(); Look.Ctx c2 = new Look.Ctx(); Profile.Look q = new Profile.Look(); float[] o2 = new float[2];
          q.master = 2f; k2.compute(1f, 0f, 1f, q, c2, o2); ok(near(o2[0], 360f / Look.TURN_SCALE, 0.05f), "master x2");
          q.master = 1f; q.linkY = true; q.yRatio = 0.5f; k2.compute(0f, 1f, 1f, q, c2, o2); ok(near(o2[1], 90f / Look.TURN_SCALE, 0.05f), "linked Y = X * ratio");
          q.linkY = false; q.maxSpeed = 100f; k2.compute(1f, 1f, 1f, q, c2, o2); ok(near(o2[0], 100f / Look.TURN_SCALE, 0.05f) && near(o2[1], 100f / Look.TURN_SCALE, 0.05f), "max speed caps both axes");
          q.maxSpeed = 0f; q.minSpeed = 0.2f; k2.compute(0.1f, 0f, 1f, q, c2, o2); ok(near(o2[0], 180f * (0.2f + 0.8f * 0.1f) / Look.TURN_SCALE, 0.05f), "low-tilt floor");
          k2.compute(0f, 0f, 1f, q, c2, o2); ok(o2[0] == 0f, "floor never moves a centred stick");
          q.minSpeed = 0f; c2.alt = true; k2.compute(1f, 0f, 1f, q, c2, o2); ok(near(o2[0], 60f / Look.TURN_SCALE, 0.05f), "alternate sensitivity replaces all");
          c2.alt = false; c2.itemMult = 0.5f; k2.compute(1f, 0f, 1f, q, c2, o2); ok(near(o2[0], 90f / Look.TURN_SCALE, 0.05f), "held-item multiplier");
          c2.itemMult = 1f; c2.airborne = true; q.multAir = 0.5f; k2.compute(1f, 0f, 1f, q, c2, o2); ok(near(o2[0], 90f / Look.TURN_SCALE, 0.05f), "airborne multiplier");
          c2.airborne = false; c2.aiming = true; q.aimCurveOn = true; q.aimCurve = new Profile.Curve(Profile.CurveType.EXPONENTIAL, 1f);
          k2.compute(0.5f, 0f, 1f, q, c2, o2); ok(near(o2[0], 110f * 0.25f / Look.TURN_SCALE, 0.05f), "aim-only curve");
          c2.aiming = false; k2.compute(0.5f, 0f, 1f, q, c2, o2); ok(near(o2[0], 180f * 0.5f / Look.TURN_SCALE, 0.05f), "aim curve ignored outside aim");
          q.multUse = 0.5f; c2.usingItem = true; k2.compute(1f, 0f, 1f, q, c2, o2); ok(near(o2[0], 90f / Look.TURN_SCALE, 0.05f), "using-item multiplier");
          c2.aiming = true; k2.compute(1f, 0f, 1f, q, c2, o2); ok(near(o2[0], 110f / Look.TURN_SCALE, 0.05f), "aim context ignores the using-item multiplier");
        }
        // ---- chords
        Chords ch = new Chords(); boolean[] dn = new boolean[128];
        Profile.Bind lbPlain = new Profile.Bind(Codes.LB, -1), aPlain = new Profile.Bind(Codes.A, -1), combo = new Profile.Bind(Codes.A, Codes.LB);
        Profile.Bind[] bs = {lbPlain, aPlain, combo};
        Chords.Source src = c -> dn[c];
        long t = 1000;
        dn[Codes.LB] = true; ch.update(src, bs, t); t += 50;
        dn[Codes.A] = true; ch.update(src, bs, t);
        ok(ch.held(combo), "combo held with modifier");
        ok(!ch.held(aPlain), "plain A suppressed while combo active");
        dn[Codes.A] = false; dn[Codes.LB] = false; t += 50; ch.update(src, bs, t);
        ok(!ch.tapped(lbPlain), "LB not 'tapped' after being used as modifier");
        t += 500; dn[Codes.LB] = true; ch.update(src, bs, t); t += 80; dn[Codes.LB] = false; ch.update(src, bs, t);
        ok(ch.tapOnly(lbPlain) && ch.tapped(lbPlain), "quick LB tap fires plain action on release");
        t += 500; dn[Codes.A] = true; ch.update(src, bs, t);
        ok(ch.held(aPlain) && !ch.held(combo), "plain A works alone");
        dn[Codes.A] = false; t += 100; ch.update(src, bs, t);
        t += 100; dn[Codes.LB] = true; ch.update(src, bs, t); t += 600; dn[Codes.LB] = false; ch.update(src, bs, t);
        ok(!ch.tapped(lbPlain), "long LB hold is not a tap");

        // ---- click filter
        ClickFilter cf = new ClickFilter(); long n = 0;
        boolean r1 = cf.update(true, Profile.ClickMode.LONG_PRESS, 300, 300, n += 10);
        boolean r2 = cf.update(true, Profile.ClickMode.LONG_PRESS, 300, 300, n += 400);
        ok(!r1 && r2, "long press only registers after hold time");
        cf = new ClickFilter(); n = 0; cf.update(true, Profile.ClickMode.DOUBLE_CLICK, 300, 300, n += 10);
        ok(!cf.update(false, Profile.ClickMode.DOUBLE_CLICK, 300, 300, n += 50), "double click: first release no");
        ok(cf.update(true, Profile.ClickMode.DOUBLE_CLICK, 300, 300, n += 100), "double click: second press within window registers");
        cf.update(false, Profile.ClickMode.DOUBLE_CLICK, 300, 300, n += 50);
        ok(!cf.update(true, Profile.ClickMode.DOUBLE_CLICK, 300, 300, n += 1000), "double click: slow second press does not");

        // ---- profile sanitize / layouts
        Profile bad = new Profile(); bad.look.normal.x = 99999; bad.look.slowStrength = 5; bad.left.innerX = -3; bad.right.curveX.pts = new float[]{1, 2};
        bad.layouts.sets.get("Default").put("JUMP", new Profile.Bind(77, 3)); bad.toggle.put("JUMP", true); bad.toggle.put("SNEAK", true);
        bad.sanitize();
        ok(bad.look.normal.x == 6000f && bad.look.slowStrength == 0.9f && bad.left.innerX == 0f, "numeric ranges clamped");
        ok(bad.right.curveX.pts.length == 5, "bad custom curve repaired");
        ok(bad.layouts.get("Default", Action.JUMP).in == -1, "invalid bind cleared");
        ok(!bad.isToggle(Action.JUMP) && bad.isToggle(Action.SNEAK), "toggle only for togglable actions");
        Profile d = new Profile().sanitize();
        ok(d.layouts.get("Building", Action.PICK_BLOCK).in == Codes.Y, "building layout has pick block on Y");
        ok(d.layouts.get("Building", Action.SWAP_OFFHAND).mod == Codes.LB, "building layout offhand is LB+Y combo");
        ok(d.layouts.get("Default", Action.PROFILE_NEXT).mod == Codes.BACK, "profile switch default combo");
        ok(d.adaptive.get(Events.Situation.BOW).mode == Profile.EffectMode.BOW, "adaptive defaults exist");
        TFxCheck();
        System.out.println(checks + " checks, " + fails + " failures");
        System.exit(fails == 0 ? 0 : 1);
    }

    static void TFxCheck() {
        Profile.TFx t = new Profile.TFx(Profile.EffectMode.WEAPON, 0, 99, 20, 0); t.sanitize();
        ok(t.start == 2 && t.end == 8 && t.strength == 8 && t.snap == 1, "weapon effect limits: " + t.start + "," + t.end);
        t = new Profile.TFx(Profile.EffectMode.BOW, 7, 3, 5, 4); t.sanitize();
        ok(t.end == 8 && t.start == 7, "bow effect end > start");
    }
}
