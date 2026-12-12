package net.eatzacookie.overdrive;

public final class Util {
    private Util() {}
    public static float clamp(float v, float lo, float hi) { if (Float.isNaN(v)) return lo; return v < lo ? lo : Math.min(v, hi); }
    public static int clamp(int v, int lo, int hi) { return v < lo ? lo : Math.min(v, hi); }
    public static float clamp01(float v) { return clamp(v, 0f, 1f); }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }
}
