package net.eatzacookie.overdrive;

import static net.eatzacookie.overdrive.Util.clamp;

/**
 * Per-stick signal chain, in this order:
 * calibration -> anti-drift offset -> noise filter -> input gain -> dead zone -> response curve -> smoothing.
 * Holds the filter state; no game dependencies.
 */
public final class StickProc {
    private final float[] mx = new float[3], my = new float[3];
    private int mi, mfill;
    private float gx, gy, sx, sy, anchorX, anchorY, stableT;
    /** Slowly learned centre correction (only grows while anti-drift is enabled). */
    public float compX, compY;
    /** Last measured idle offset (calibrated, before anti-drift), or -1 if the stick hasn't rested yet. */
    public float driftEstimate = -1f;
    /** Calibrated but otherwise unprocessed position, for previews and diagnostics. */
    public float calX, calY;
    private final float[] dz = new float[2];

    public void reset() { mfill = 0; mi = 0; sx = sy = 0; gx = gy = 0; compX = compY = 0; stableT = 0; driftEstimate = -1f; }

    public void process(float rawX, float rawY, float cx, float cy, float range, Profile.Stick c, float dt, float[] out) {
        range = Math.max(0.5f, range);
        float x = clamp((rawX - cx) / range, -1f, 1f), y = clamp((rawY - cy) / range, -1f, 1f);
        calX = x; calY = y;
        trackIdle(x, y, dt, c);
        x -= compX; y -= compY;

        switch (c.filter) {
            case MEDIAN3 -> {
                mx[mi] = x; my[mi] = y; mi = (mi + 1) % 3; if (mfill < 3) mfill++;
                if (mfill == 3) { x = med(mx[0], mx[1], mx[2]); y = med(my[0], my[1], my[2]); }
            }
            case JITTER_GATE -> {
                if (Math.hypot(x - gx, y - gy) >= c.jitter) { gx = x; gy = y; }
                x = gx; y = gy;
            }
            default -> { }
        }

        x = clamp(x * c.gain, -1f, 1f); y = clamp(y * c.gain, -1f, 1f);
        Curves.deadzone(x, y, c.shape, c.innerX, c.inY(), c.outerX, c.outY(), dz);
        Curves.curve(c, dz);

        if (c.smoothMs > 0.5f) {
            float a = 1f - (float) Math.exp(-dt * 1000f / c.smoothMs);
            sx += (dz[0] - sx) * a; sy += (dz[1] - sy) * a;
            out[0] = sx; out[1] = sy;
        } else { sx = out[0] = dz[0]; sy = out[1] = dz[1]; }
    }

    /** Detects a stick that sits still near centre; reports its offset and (optionally) absorbs it. */
    private void trackIdle(float x, float y, float dt, Profile.Stick c) {
        if (Math.hypot(x - anchorX, y - anchorY) > 0.01f) { anchorX = x; anchorY = y; stableT = 0f; return; }
        stableT += dt;
        float mag = (float) Math.hypot(x, y);
        if (mag > 0.25f) return;
        if (stableT >= 1.0f) driftEstimate = mag;
        if (c.antiDrift && stableT >= 1.5f && mag < 0.2f) {
            float k = Math.min(1f, dt * 0.6f);
            compX = clamp(compX + (x - compX) * k, -0.2f, 0.2f);
            compY = clamp(compY + (y - compY) * k, -0.2f, 0.2f);
        }
    }

    private static float med(float a, float b, float c) { return Math.max(Math.min(a, b), Math.min(Math.max(a, b), c)); }
}
