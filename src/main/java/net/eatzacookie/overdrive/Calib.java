package net.eatzacookie.overdrive;

/** Hardware calibration for one physical controller (or a named, user-saved calibration profile). */
public final class Calib {
    public String name = "Default";
    public float lcx, lcy, rcx, rcy;            // resting centre offsets (drift)
    public float lRange = 1f, rRange = 1f;      // true maximum stick radius
    public float ltRest, rtRest;                // trigger values when released (0..1)
    public float ltMax = 1f, rtMax = 1f;        // trigger values when fully pulled (0..1)

    public Calib() {}
    public Calib copy() {
        Calib c = new Calib();
        c.name = name; c.lcx = lcx; c.lcy = lcy; c.rcx = rcx; c.rcy = rcy; c.lRange = lRange; c.rRange = rRange;
        c.ltRest = ltRest; c.rtRest = rtRest; c.ltMax = ltMax; c.rtMax = rtMax;
        return c;
    }
    public Calib sanitize() {
        if (name == null || name.isBlank()) name = "Default";
        lcx = Util.clamp(lcx, -0.5f, 0.5f); lcy = Util.clamp(lcy, -0.5f, 0.5f);
        rcx = Util.clamp(rcx, -0.5f, 0.5f); rcy = Util.clamp(rcy, -0.5f, 0.5f);
        lRange = Util.clamp(lRange, 0.6f, 1.3f); rRange = Util.clamp(rRange, 0.6f, 1.3f);
        ltRest = Util.clamp(ltRest, 0f, 0.4f); rtRest = Util.clamp(rtRest, 0f, 0.4f);
        ltMax = Util.clamp(ltMax, 0.6f, 1f); rtMax = Util.clamp(rtMax, 0.6f, 1f);
        return this;
    }
    public boolean isDefault() {
        return lcx == 0 && lcy == 0 && rcx == 0 && rcy == 0 && lRange == 1f && rRange == 1f && ltRest == 0 && rtRest == 0 && ltMax == 1f && rtMax == 1f;
    }
}
