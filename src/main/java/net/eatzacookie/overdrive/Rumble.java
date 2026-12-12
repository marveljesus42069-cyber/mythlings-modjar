package net.eatzacookie.overdrive;

import net.minecraft.client.Minecraft;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;

import java.util.EnumMap;
import java.util.Map;

/**
 * Event-driven vibration. Each gameplay event has its own enable switch, strength, left/right motor mix and duration
 * (Profile.Vib); a global intensity and left/right motor scale apply on top.
 * Continuous events (mining, heartbeat) refresh instead of stacking.
 */
public final class Rumble {
    private record Fx(float low, float high, long end) {}
    private static final Map<Events.Haptic, Fx> active = new EnumMap<>(Events.Haptic.class);
    private static float lastHealth = -1, lastVy;
    private static boolean wasGround, wasSwing, wasBow, sentZero = true;
    private static int bowTicks;
    private static long lastSend;

    private Rumble() {}

    /** Starts (or refreshes) an event. magnitude scales the event's base intensity (1 = normal). */
    public static void fire(Events.Haptic e, float magnitude, float durationScale) {
        Profile.Vib v = Config.p().vib;
        Profile.Fx f = v.get(e);
        if (!v.enabled || !f.on || !Haptics.hasPad()) return;
        float s = Math.max(0f, magnitude) * f.strength * v.global;
        float low = Util.clamp(e.low * s * f.left * v.left, 0f, 1f), high = Util.clamp(e.high * s * f.right * v.right, 0f, 1f);
        long end = System.currentTimeMillis() + Math.round(e.ms * durationScale * f.duration);
        active.put(e, new Fx(low, high, end));
    }

    /** Settings-screen test button: plays the event once at normal strength. */
    public static void test(Events.Haptic e) {
        if (e == Events.Haptic.BOW_DRAW) { impulse(1f); return; }
        float mag = e == Events.Haptic.LOW_HEALTH ? 1f : 1f;
        fire(e, mag, e == Events.Haptic.LOW_HEALTH ? 3f : 1f);
    }

    private static void impulse(float amount) {
        Profile.Vib v = Config.p().vib; Profile.Fx f = v.get(Events.Haptic.BOW_DRAW);
        if (!v.enabled || !f.on || !v.triggerMotors || !Haptics.caps().triggerRumble()) return;
        float r = Util.clamp(amount * Events.Haptic.BOW_DRAW.low * f.strength * v.global, 0f, 1f);
        Haptics.rumbleTriggers(r * f.left * v.left, r * f.right * v.right, 80);
    }

    /** Maps a damage source to one of our events. All DamageSource access is isolated here. */
    private static Events.Haptic classify(Player p) {
        try {
            DamageSource src = p.getLastDamageSource();
            if (src == null) return Events.Haptic.DAMAGE;
            String id = src.getMsgId();
            if (id.equals("fall") || id.equals("flyIntoWall") || id.equals("stalagmite")) return Events.Haptic.FALL;
            if (id.startsWith("explosion") || id.equals("badRespawnPoint")) return Events.Haptic.EXPLOSION;
            if (id.equals("arrow") || id.equals("trident") || id.equals("thrown") || id.equals("fireball") || id.equals("witherSkull")
                    || id.equals("mob_projectile") || id.equals("windCharge")) return Events.Haptic.PROJECTILE_HIT;
        } catch (RuntimeException ignored) { }
        return Events.Haptic.DAMAGE;
    }

    public static void frame(Minecraft mc, long now) {
        if (!Config.p().vib.enabled || !Haptics.hasPad()) { active.clear(); return; }
        Profile.Vib v = Config.p().vib;
        var p = mc.player;
        if (p != null) {
            float hp = p.getHealth();
            if (lastHealth >= 0 && hp < lastHealth - 0.01f) {
                float dmg = lastHealth - hp;
                Events.Haptic kind = classify(p);
                if (kind != Events.Haptic.FALL) fire(kind, Math.min(1.6f, 0.6f + dmg / 8f), 1f + dmg / 8f);
                else fire(Events.Haptic.FALL, Math.min(1.5f, 0.8f + dmg / 10f), 1f);
            }
            lastHealth = hp;

            boolean inGame = mc.gui.screen() == null;
            if (inGame && mc.gameMode != null && mc.gameMode.isDestroying()) fire(Events.Haptic.MINING, 1f, 1f);
            boolean sw = p.swinging;
            if (inGame && sw && !wasSwing) fire(Events.Haptic.MELEE, 1f, 1f);
            wasSwing = sw;

            boolean g = p.onGround();
            if (g && !wasGround && lastVy < -0.5f && v.get(Events.Haptic.FALL).on) fire(Events.Haptic.FALL, Math.min(1.2f, -lastVy), 1f);
            wasGround = g;
            if (!g) lastVy = (float) p.getDeltaMovement().y;

            if (p.isAlive() && hp <= 6f) {
                long ph = now % 1100;
                if (ph < 90 || (ph > 180 && ph < 270)) fire(Events.Haptic.LOW_HEALTH, 1f, 1f);
            }

            boolean bow = inGame && p.isUsingItem() && Triggers.kind(p.getUseItem()) == Triggers.Kind.BOW;
            if (bow) { bowTicks = p.getTicksUsingItem(); impulse(Math.min(1f, bowTicks / 20f)); }
            if (wasBow && !bow && bowTicks >= 3) fire(Events.Haptic.PROJECTILE_FIRE, Math.min(1.3f, 0.5f + bowTicks / 20f), 1f);
            wasBow = bow;
        } else { lastHealth = -1; wasBow = false; }

        float low = 0, high = 0;
        var it = active.values().iterator();
        while (it.hasNext()) {
            Fx f = it.next();
            if (f.end < now) { it.remove(); continue; }
            low = Math.max(low, f.low); high = Math.max(high, f.high);
        }
        if (low > 0 || high > 0) {
            if (now - lastSend > 60) { Haptics.rumble(low, high, 120); lastSend = now; sentZero = false; }
        } else if (!sentZero) { Haptics.rumble(0, 0, 0); sentZero = true; }
    }
}
