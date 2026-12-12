package net.eatzacookie.overdrive;

import static net.eatzacookie.overdrive.Util.clamp01;

/** Pure math: response curves, dead zones, trigger shaping. No game or GLFW dependencies. */
public final class Curves {
    private Curves() {}

    /** Maps a normalised magnitude 0..1 through a response curve. */
    public static float apply(Profile.Curve c, float m) {
        m = clamp01(m);
        switch (c.type) {
            case EXPONENTIAL: return (float) Math.pow(m, Math.max(0.25f, 1f + c.strength));
            case DYNAMIC: {
                float e = 1f + Math.max(0f, c.strength);
                return m < 0.5f ? 0.5f * (float) Math.pow(2f * m, e) : 1f - 0.5f * (float) Math.pow(2f * (1f - m), e);
            }
            case CUSTOM: return custom(c.pts, m);
            default: return m;
        }
    }

    private static float custom(float[] pts, float m) {
        if (pts == null || pts.length < 5) return m;
        float x0 = 0f, y0 = 0f;
        for (int i = 0; i < 5; i++) {
            float x1 = (i + 1) * 0.2f, y1 = clamp01(pts[i]);
            if (m <= x1) return y0 + (y1 - y0) * ((m - x0) / (x1 - x0));
            x0 = x1; y0 = y1;
        }
        return y0;
    }

    /** Dead zone with independent X/Y inner and outer limits, circular (elliptical when X != Y) or square. */
    public static void deadzone(float x, float y, Profile.Shape shape, float inX, float inY, float outX, float outY, float[] out) {
        inX = Math.max(0f, inX); inY = Math.max(0f, inY);
        outX = Math.max(outX, inX + 0.02f); outY = Math.max(outY, inY + 0.02f);
        if (shape == Profile.Shape.SQUARE) {
            out[0] = axial(x, inX, outX); out[1] = axial(y, inY, outY);
            return;
        }
        float mag = (float) Math.hypot(x, y);
        if (mag < 1e-6f) { out[0] = 0f; out[1] = 0f; return; }
        float ux = x / mag, uy = y / mag;
        float rin = ellipse(ux, uy, inX, inY), rout = Math.max(ellipse(ux, uy, outX, outY), rin + 1e-3f);
        if (mag <= rin) { out[0] = 0f; out[1] = 0f; return; }
        float m = clamp01((mag - rin) / (rout - rin));
        out[0] = ux * m; out[1] = uy * m;
    }

    private static float ellipse(float ux, float uy, float a, float b) {
        a = Math.max(a, 1e-4f); b = Math.max(b, 1e-4f);
        return 1f / (float) Math.sqrt((ux / a) * (ux / a) + (uy / b) * (uy / b));
    }

    private static float axial(float v, float in, float out) {
        float a = Math.abs(v);
        if (a <= in) return 0f;
        return Math.signum(v) * clamp01((a - in) / (out - in));
    }

    /** Applies a stick's response curve(s) in place to a dead-zone-processed vector. */
    public static void curve(Profile.Stick s, float[] v) {
        if (s.linkCurve) {
            float mag = (float) Math.hypot(v[0], v[1]);
            if (mag < 1e-6f) return;
            float k = apply(s.curveX, mag) / mag;
            v[0] *= k; v[1] *= k;
        } else {
            v[0] = Math.signum(v[0]) * apply(s.curveX, Math.abs(v[0]));
            v[1] = Math.signum(v[1]) * apply(s.curveY, Math.abs(v[1]));
        }
    }

    /** Trigger 0..1 from the raw 0..1 reading, with calibration, dead zones and a response exponent. */
    public static float trigger(float raw01, float rest, float max, float low, float high, float expo) {
        float span = Math.max(0.2f, max - rest);
        float v = clamp01((raw01 - rest) / span);
        high = Math.max(high, low + 0.05f);
        v = clamp01((v - low) / (high - low));
        return expo == 1f ? v : (float) Math.pow(v, Math.max(0.1f, expo));
    }
}
