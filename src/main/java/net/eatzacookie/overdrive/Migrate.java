package net.eatzacookie.overdrive;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;

/** One-time import of a Nimbus 1.x config (config/nimbus.json) into the new profile model. */
final class Migrate {
    private Migrate() {}

    static Config.Data fromNimbus(Path f) {
        try {
            if (!Files.exists(f)) return null;
            JsonObject o = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            Config.Data d = new Config.Data();
            Profile p = Presets.profile("Casual Survival");
            d.enabled = b(o, "enabled", true); d.menuNav = b(o, "menuNav", true);
            d.sdlPath = s(o, "sdlPath", "");
            float sx = n(o, "sensX", 8f) * 22.5f, sy = n(o, "sensY", 6f) * 22.5f;     // old units -> degrees per second
            p.look.normal = new Profile.Sens(sx, sy);
            p.look.aim = new Profile.Sens(sx * n(o, "aimSlowdown", 0.7f), sy * n(o, "aimSlowdown", 0.7f));
            p.look.aimOnUse = true; p.look.aimOnAttack = true; p.look.slowStrength = 0f;
            Profile.Curve c = new Profile.Curve(Profile.CurveType.EXPONENTIAL, n(o, "lookCurve", 1.6f) - 1f);
            p.right.curveX = c; p.right.curveY = c.copy();
            p.look.invertY = b(o, "invertY", false); p.autoSprint = b(o, "autoSprint", false);
            if (b(o, "toggleSneak", false)) p.toggle.put("SNEAK", true);
            if (b(o, "toggleSprint", false)) p.toggle.put("SPRINT", true);
            Profile.Shape sh = b(o, "circularDeadzone", true) ? Profile.Shape.CIRCULAR : Profile.Shape.SQUARE;
            p.left.shape = p.right.shape = sh;
            p.left.innerX = n(o, "leftInner", 0.12f); p.left.outerX = n(o, "leftOuter", 0.95f);
            p.right.innerX = n(o, "rightInner", 0.12f); p.right.outerX = n(o, "rightOuter", 0.95f);
            p.trigIn.left.press = p.trigIn.right.press = n(o, "triggerThreshold", 0.5f);
            p.trigIn.left.release = p.trigIn.right.release = Math.max(0.02f, n(o, "triggerThreshold", 0.5f) - 0.15f);
            p.vib.enabled = b(o, "hapticsEnabled", true); p.vib.global = n(o, "hapticsStrength", 1f);
            p.vib.get(Events.Haptic.DAMAGE).on = b(o, "hapHurt", true); p.vib.get(Events.Haptic.MINING).on = b(o, "hapMining", true);
            p.vib.get(Events.Haptic.MELEE).on = b(o, "hapAttack", true); p.vib.get(Events.Haptic.FALL).on = b(o, "hapLand", true);
            p.vib.get(Events.Haptic.LOW_HEALTH).on = b(o, "hapLowHealth", true); p.vib.get(Events.Haptic.BOW_DRAW).on = b(o, "hapBow", true);
            p.adaptive.enabled = b(o, "adaptiveEnabled", true); p.adaptive.lightbar = b(o, "lightbar", true);
            p.adaptive.master = n(o, "adaptiveStrength", 6f) / 6f;
            p.adaptive.get(Events.Situation.BOW).on = b(o, "adaptBow", true);
            p.adaptive.get(Events.Situation.MELEE).on = b(o, "adaptWeapon", true);
            p.adaptive.get(Events.Situation.MINING).on = b(o, "adaptMining", true);
            p.ui.guide = b(o, "showGuide", true) ? Profile.GuideMode.ACTIVITY : Profile.GuideMode.OFF;
            if (o.has("binds") && o.get("binds").isJsonObject()) {
                for (var e : o.getAsJsonObject("binds").entrySet()) {
                    try { Action a = Action.valueOf(e.getKey()); p.layouts.sets.get("Default").put(a.name(), new Profile.Bind(e.getValue().getAsInt(), Codes.NONE)); }
                    catch (RuntimeException ignored) { }   // actions that no longer exist
                }
            }
            d.profiles.add(p.sanitize());
            for (String name : Presets.PROFILES) if (!name.equals(p.name)) d.profiles.add(Presets.profile(name));
            d.active = p.name;
            Calib cal = new Calib(); cal.name = "Migrated from Nimbus";
            cal.lcx = n(o, "lcx", 0); cal.lcy = n(o, "lcy", 0); cal.rcx = n(o, "rcx", 0); cal.rcy = n(o, "rcy", 0);
            cal.lRange = n(o, "lRange", 1); cal.rRange = n(o, "rRange", 1); cal.ltRest = n(o, "ltRest", 0); cal.rtRest = n(o, "rtRest", 0);
            if (!cal.sanitize().isDefault()) d.calibs.put(cal.name, cal);
            return d;
        } catch (Exception e) {
            System.err.println("[Overdrive] Could not migrate nimbus.json: " + e);
            return null;
        }
    }

    private static JsonElement g(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k) : null; }
    private static boolean b(JsonObject o, String k, boolean def) { JsonElement e = g(o, k); return e == null ? def : e.getAsBoolean(); }
    private static float n(JsonObject o, String k, float def) { JsonElement e = g(o, k); return e == null ? def : e.getAsFloat(); }
    private static String s(JsonObject o, String k, String def) { JsonElement e = g(o, k); return e == null ? def : e.getAsString(); }
}
