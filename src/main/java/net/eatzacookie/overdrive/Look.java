package net.eatzacookie.overdrive;

/**
 * Turns a processed right-stick vector into camera movement.
 * Sensitivity is in degrees per second at full deflection, so it is independent of frame rate.
 * Context (normal / aim / vehicle), situational multipliers, aim slowdown, acceleration and deceleration are applied here.
 */
public final class Look {
    /** Minecraft's Entity.turn() scales its arguments by this factor internally. */
    public static final float TURN_SCALE = 0.15f;

    public static final class Ctx {
        public boolean aiming, vehicle, sneaking, sprinting, swimming, fine, onTarget, attacking, airborne, usingItem, alt;
        /** Multiplier for the held item type (bow, melee, block...), filled in by the caller. */
        public float itemMult = 1f;
    }

    private float accelT, slowT, vx, vy;

    public void reset() { accelT = slowT = vx = vy = 0f; }

    /** Which sensitivity pair applies (aim beats vehicle beats normal). */
    public static Profile.Sens pick(Profile.Look c, Ctx x) { return x.aiming ? c.aim : x.vehicle ? c.vehicle : c.normal; }

    /** out[0] = yaw argument, out[1] = pitch argument for Entity.turn(). */
    public void compute(float sx, float sy, float dt, Profile.Look c, Ctx x, float[] out) {
        Profile.Sens s = x.alt ? c.alt : pick(c, x);
        float baseX = s.x, baseY = c.linkY ? s.x * c.yRatio : s.y;

        float mult = c.master * x.itemMult;
        if (x.sneaking) mult *= c.multSneak;
        if (x.sprinting) mult *= c.multSprint;
        if (x.swimming) mult *= c.multSwim;
        if (x.airborne) mult *= c.multAir;
        if (x.usingItem && !x.aiming) mult *= c.multUse;
        if (x.attacking) mult *= c.multAttack;
        if (x.fine) mult *= c.multFine;

        // aim slowdown, eased in and out
        boolean slowOn = c.slowStrength > 0f && ((c.slowOnTarget && x.onTarget) || (c.slowWhileAiming && x.aiming) || (c.slowWhileAttacking && x.attacking));
        float step = c.slowRampMs <= 0 ? 1f : dt * 1000f / c.slowRampMs;
        slowT = slowOn ? Math.min(1f, slowT + step) : Math.max(0f, slowT - step);
        mult *= 1f - c.slowStrength * slowT;

        // shape the stick magnitude: aim-only curve, then the low-tilt floor
        float mag = (float) Math.hypot(sx, sy);
        if (mag > 1e-4f) {
            float shaped = mag;
            if (c.aimCurveOn && x.aiming) shaped = Curves.apply(c.aimCurve, shaped);
            if (c.minSpeed > 0f) shaped = c.minSpeed + (1f - c.minSpeed) * shaped;
            float k = shaped / mag;
            sx *= k; sy *= k;
        }

        if (c.accelOn && mag >= c.accelThreshold) accelT = Math.min(1f, accelT + dt * 1000f / c.accelMs);
        else accelT = Math.max(0f, accelT - dt * 4f);
        if (c.accelOn) mult *= 1f + (c.accelMax - 1f) * accelT;

        float tx = sx * baseX * mult * (c.invertX ? -1f : 1f);
        float ty = sy * baseY * mult * (c.invertY ? -1f : 1f);
        if (c.maxSpeed > 0f) { tx = Util.clamp(tx, -c.maxSpeed, c.maxSpeed); ty = Util.clamp(ty, -c.maxSpeed, c.maxSpeed); }

        if (c.decelOn) {
            float k = 1f - (float) Math.exp(-dt * 1000f / c.decelMs);
            vx = ease(vx, tx, k); vy = ease(vy, ty, k);
        } else { vx = tx; vy = ty; }

        out[0] = vx * dt / TURN_SCALE;
        out[1] = vy * dt / TURN_SCALE;
    }

    /** Speeding up or reversing is instant; only slowing down / stopping is eased. */
    private static float ease(float v, float t, float k) {
        boolean slowing = Math.abs(t) < Math.abs(v) && (t == 0f || Math.signum(t) == Math.signum(v));
        return slowing ? v + (t - v) * k : t;
    }
}
