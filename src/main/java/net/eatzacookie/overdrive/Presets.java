package net.eatzacookie.overdrive;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Factory defaults: the four built-in profiles plus built-in vibration / adaptive-trigger presets. */
public final class Presets {
    private Presets() {}

    public static final List<String> PROFILES = List.of("Casual Survival", "Competitive PvP", "Building", "Precision Aiming");
    public static final List<String> VIB = List.of("Default", "Subtle", "Heavy", "Combat only", "Off");
    public static final List<String> ADAPTIVE = List.of("Default", "Light", "Heavy", "Combat only");

    public static List<Profile> allProfiles() {
        List<Profile> l = new ArrayList<>();
        for (String n : PROFILES) l.add(profile(n));
        return l;
    }

    public static Profile profile(String name) {
        Profile p = new Profile();
        p.name = name;
        switch (name) {
            case "Competitive PvP" -> {
                p.look.normal = new Profile.Sens(260, 200); p.look.aim = new Profile.Sens(150, 115);
                p.right.curveX = new Profile.Curve(Profile.CurveType.DYNAMIC, 0.8f); p.right.curveY = new Profile.Curve(Profile.CurveType.DYNAMIC, 0.8f);
                p.left.innerX = p.right.innerX = 0.08f;
                p.look.slowStrength = 0.3f; p.look.multFine = 0.5f;
                p.autoSprint = true;
                p.ui.guide = Profile.GuideMode.OFF;
                p.vib = vib("Combat only");
                p.adaptive.get(Events.Situation.MINING).on = false;
                p.adaptive.get(Events.Situation.PLACE_BLOCK).on = false;
                p.adaptive.get(Events.Situation.USE_ITEM).on = false;
            }
            case "Building" -> {
                p.look.normal = new Profile.Sens(140, 105); p.look.aim = new Profile.Sens(100, 75);
                p.right.curveX = new Profile.Curve(Profile.CurveType.EXPONENTIAL, 0.4f); p.right.curveY = new Profile.Curve(Profile.CurveType.EXPONENTIAL, 0.4f);
                p.look.slowStrength = 0f; p.look.multSneak = 0.7f;
                p.fastPlace = true; p.fastPlaceTicks = 2;
                p.toggle.put(Action.SNEAK.name(), true);
                p.layouts.mode = Profile.LayoutMode.BASE; p.layouts.base = "Building";
            }
            case "Precision Aiming" -> {
                p.look.normal = new Profile.Sens(150, 110); p.look.aim = new Profile.Sens(60, 45);
                p.right.curveX = new Profile.Curve(Profile.CurveType.DYNAMIC, 1.5f); p.right.curveY = new Profile.Curve(Profile.CurveType.DYNAMIC, 1.5f);
                p.left.innerX = p.right.innerX = 0.06f;
                p.right.filter = Profile.Filter.JITTER_GATE; p.right.jitter = 0.02f;
                p.look.slowStrength = 0.5f; p.look.slowWhileAiming = true; p.look.multFine = 0.3f;
                // R3 = fine aim; the player list moves to LB + R3 in every layout
                for (Map<String, Profile.Bind> set : p.layouts.sets.values()) {
                    set.put(Action.FINE_AIM.name(), new Profile.Bind(Codes.R3, Codes.NONE));
                    set.put(Action.PLAYER_LIST.name(), new Profile.Bind(Codes.R3, Codes.LB));
                }
            }
            default -> { }
        }
        return p.sanitize();
    }

    public static Profile.Vib vib(String name) {
        Profile.Vib v = Profile.Vib.defaults();
        switch (name) {
            case "Subtle" -> { v.global = 0.5f; v.get(Events.Haptic.MINING).on = false; v.get(Events.Haptic.LOW_HEALTH).on = false; }
            case "Heavy" -> { v.global = 1.4f; for (Profile.Fx f : v.fx.values()) f.duration = 1.3f; }
            case "Combat only" -> { for (Events.Haptic e : Events.Haptic.values())
                v.get(e).on = e == Events.Haptic.DAMAGE || e == Events.Haptic.EXPLOSION || e == Events.Haptic.PROJECTILE_HIT || e == Events.Haptic.MELEE; }
            case "Off" -> v.enabled = false;
            default -> { }
        }
        return v;
    }

    public static Profile.Adaptive adaptive(String name) {
        Profile.Adaptive a = Profile.Adaptive.defaults();
        switch (name) {
            case "Light" -> a.master = 0.5f;
            case "Heavy" -> a.master = 1.3f;
            case "Combat only" -> { for (Events.Situation s : Events.Situation.values())
                a.get(s).on = s == Events.Situation.BOW || s == Events.Situation.CROSSBOW || s == Events.Situation.MELEE || s == Events.Situation.CHARGED_ATTACK; }
            default -> { }
        }
        return a;
    }
}
