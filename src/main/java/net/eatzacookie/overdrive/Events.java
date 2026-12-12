package net.eatzacookie.overdrive;

/** Event / situation catalogues shared by the vibration and adaptive-trigger systems. */
public final class Events {
    private Events() {}

    /** Gameplay events that can produce vibration. base = default {left motor, right motor, ms}. */
    public enum Haptic {
        DAMAGE("Taking damage", 0.45f, 0.35f, 220),
        FALL("Falling / landing", 0.8f, 0.3f, 140),
        EXPLOSION("Explosions", 1f, 1f, 420),
        PROJECTILE_HIT("Hit by a projectile", 0.3f, 0.7f, 160),
        PROJECTILE_FIRE("Releasing a bow / crossbow", 0.5f, 0.8f, 120),
        MELEE("Melee swing", 0f, 0.5f, 60),
        MINING("Mining", 0.15f, 0.35f, 100),
        LOW_HEALTH("Low-health heartbeat", 0.5f, 0f, 100),
        BOW_DRAW("Bow draw (impulse triggers only)", 0.6f, 0.6f, 80);

        public final String label;
        public final float low, high;
        public final int ms;
        Haptic(String label, float low, float high, int ms) { this.label = label; this.low = low; this.high = high; this.ms = ms; }
    }

    /** Gameplay situations that can drive an adaptive-trigger effect. */
    public enum Situation {
        BOW("Bow draw"),
        CROSSBOW("Crossbow charge"),
        MELEE("Weapon swing"),
        CHARGED_ATTACK("Attack recharging"),
        MINING("Mining / tools"),
        PLACE_BLOCK("Placing blocks"),
        USE_ITEM("Eating / shield / using items");

        public final String label;
        Situation(String label) { this.label = label; }
        /** ATTACK-side situations use the trigger bound to Attack, the rest use the trigger bound to Use. */
        public boolean attackSide() { return this == MELEE || this == CHARGED_ATTACK || this == MINING; }
    }
}
